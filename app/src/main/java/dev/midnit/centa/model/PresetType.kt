package dev.midnit.centa.model

enum class PresetType(val id: String, val displayName: String) {
    GLASS("glass", "Glass"),
    MONO("mono", "Mono"),
    COLOR("color", "Color"),
    CUSTOM("custom", "Custom");

    companion object {
        fun fromId(id: String?): PresetType =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: GLASS
    }
}