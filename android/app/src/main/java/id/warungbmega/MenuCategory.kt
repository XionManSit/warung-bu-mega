package id.warungbmega

internal enum class MenuCategory(val code: String, val label: String) {
    FOOD("food", "Makanan"),
    DRINK("drink", "Minuman"),
    EXTRA("extra", "Tambahan");

    companion object {
        private val drinks = listOf(
            "es teh", "teh", "es jeruk", "jeruk anget", "jeruk hangat",
            "air mineral", "kopi", "es kopi"
        )
        private val extras = listOf("kerupuk", "sambal", "nasi putih", "lontong polos", "tambahan")

        fun resolve(code: String?, name: String): MenuCategory {
            entries.firstOrNull { it.code == code }?.let { return it }
            val normalized = name.trim().lowercase().replace(Regex("""\s+"""), " ")
            return when {
                drinks.any { normalized == it || normalized.startsWith("$it ") } -> DRINK
                extras.any { normalized == it || normalized.startsWith("$it ") } -> EXTRA
                else -> FOOD
            }
        }
    }
}

internal val Menu.displayCategory: MenuCategory
    get() = MenuCategory.resolve(category, name)
