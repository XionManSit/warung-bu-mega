package id.warungbmega

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

internal object RupiahInput : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val originalOffsets = IntArray(text.length + 1)
        val formatted = buildString {
            text.forEachIndexed { index, digit ->
                if (index > 0 && (text.length - index) % 3 == 0) append('.')
                originalOffsets[index] = length
                append(digit)
            }
            originalOffsets[text.length] = length
        }
        return TransformedText(AnnotatedString(formatted), object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = originalOffsets[offset]
            override fun transformedToOriginal(offset: Int): Int =
                formatted.take(offset).count { it != '.' }
        })
    }
}
