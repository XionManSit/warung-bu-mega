package id.warungbmega

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream

private const val PHOTO_EDGE = 640
private const val MAX_PHOTO_BYTES = 180_000

internal fun readMenuPhoto(resolver: ContentResolver, uri: Uri): String {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    requireNotNull(resolver.openInputStream(uri)).use { BitmapFactory.decodeStream(it, null, options) }
    val edge = maxOf(options.outWidth, options.outHeight)
    require(edge in 1..32_768 && minOf(options.outWidth, options.outHeight) > 0)
    options.inJustDecodeBounds = false
    options.inSampleSize = generateSequence(1) { it * 2 }.first { edge / it <= PHOTO_EDGE }
    val bitmap = requireNotNull(requireNotNull(resolver.openInputStream(uri)).use {
        BitmapFactory.decodeStream(it, null, options)
    })
    val orientation = try {
        requireNotNull(resolver.openInputStream(uri)).use {
            ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }
    } catch (_: java.io.IOException) { ExifInterface.ORIENTATION_NORMAL }
    val transform = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> transform.setScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> transform.setScale(1f, -1f)
        ExifInterface.ORIENTATION_ROTATE_90 -> transform.setRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> transform.setRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> transform.setRotate(270f)
        ExifInterface.ORIENTATION_TRANSPOSE -> { transform.setRotate(90f); transform.postScale(-1f, 1f) }
        ExifInterface.ORIENTATION_TRANSVERSE -> { transform.setRotate(270f); transform.postScale(-1f, 1f) }
    }
    val oriented = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, transform, true)
    val output = ByteArrayOutputStream()
    require(oriented.compress(Bitmap.CompressFormat.JPEG, 76, output))
    require(output.size() <= MAX_PHOTO_BYTES)
    return Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
}

internal fun decodeMenuPhoto(encoded: String?): Bitmap? {
    if (encoded == null) return null
    val bytes = Base64.decode(encoded, Base64.DEFAULT)
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
}

internal fun publicCatalog(menus: List<Menu>): String {
    val visible = menus.filter { it.active }
    require(visible.size <= 100) { "Maksimal 100 menu aktif untuk katalog website." }
    val catalog = JSONArray()
    visible.forEach { item ->
        require(item.name.isNotBlank() && item.name.length <= 100) { "Periksa nama menu ${item.id}." }
        catalog.put(JSONObject()
            .put("id", item.id)
            .put("name", item.name)
            .put("price", item.priceRupiah)
            .put("active", item.stock != 0)
            .apply { item.photoJpeg?.let { put("photo", "data:image/jpeg;base64,$it") } })
    }
    return catalog.toString()
}
