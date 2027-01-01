package id.warungbmega

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogRecoveryTest {
    private val remote = Menu("seed-4", "Es Teh", 4000L, active = true)

    @Test
    fun onlyUneditedSeedCanBeFilledAutomatically() {
        val seed = remote.copy(priceRupiah = null, active = false)
        assertTrue(seed.isUnconfiguredSeedFor(remote))
        assertFalse(seed.copy(category = "drink").isUnconfiguredSeedFor(remote))
        assertFalse(seed.copy(name = "Es Teh Besar").isUnconfiguredSeedFor(remote))
    }

    @Test
    fun localStockAndCategoryArePreservedWhenPublicFieldsMatch() {
        assertTrue(remote.copy(stock = 10, category = "drink").matchesPublishedMenu(remote))
        assertFalse(remote.copy(stock = 0).matchesPublishedMenu(remote))
        assertFalse(remote.copy(priceRupiah = 5000L).matchesPublishedMenu(remote))
        assertFalse(remote.copy(active = false).matchesPublishedMenu(remote))
    }
}
