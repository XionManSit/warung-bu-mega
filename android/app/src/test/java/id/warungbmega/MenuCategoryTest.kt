package id.warungbmega

import org.junit.Assert.assertEquals
import org.junit.Test

class MenuCategoryTest {
    @Test
    fun legacyMenusAreGroupedFromTheirNames() {
        assertEquals(MenuCategory.DRINK, MenuCategory.resolve(null, "  ES  TEH "))
        assertEquals(MenuCategory.DRINK, MenuCategory.resolve(null, "Jeruk Anget"))
        assertEquals(MenuCategory.EXTRA, MenuCategory.resolve(null, "Kerupuk Udang"))
        assertEquals(MenuCategory.FOOD, MenuCategory.resolve(null, "Nasi Kare Bu Mega"))
    }

    @Test
    fun explicitCategoryTakesPriorityAndFollowsTheMenuWhenRenamed() {
        val original = Menu("1", "Es Teh", 4_000L, category = MenuCategory.EXTRA.code)
        assertEquals(MenuCategory.EXTRA, original.displayCategory)
        assertEquals(MenuCategory.EXTRA, original.copy(name = "Porsi kecil").displayCategory)
    }
}
