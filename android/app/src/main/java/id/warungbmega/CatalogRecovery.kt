package id.warungbmega

import androidx.room.withTransaction

internal data class CatalogRecovery(val recovered: Int, val conflicts: Int)

internal fun Menu.isUnconfiguredSeedFor(remote: Menu): Boolean =
    id.startsWith("seed-") && name == remote.name && !active &&
        priceRupiah == null && stock == null && photoJpeg == null && category == null

internal fun Menu.matchesPublishedMenu(remote: Menu): Boolean =
    active && name == remote.name && priceRupiah == remote.priceRupiah &&
        photoJpeg == remote.photoJpeg && (stock == 0) == (remote.stock == 0)

internal suspend fun LocalDatabase.restorePublishedCatalog(items: List<Menu>): CatalogRecovery =
    withTransaction {
        var recovered = 0
        var conflicts = 0
        for (remote in items) {
            val local = menu().get(remote.id)
            when {
                local == null || local.isUnconfiguredSeedFor(remote) -> {
                    menu().save(remote)
                    recovered++
                }
                !local.matchesPublishedMenu(remote) -> conflicts++
            }
        }
        CatalogRecovery(recovered, conflicts)
    }
