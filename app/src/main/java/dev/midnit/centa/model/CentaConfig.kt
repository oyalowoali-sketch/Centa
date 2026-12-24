package dev.midnit.centa.model

import org.json.JSONObject

data class CentaConfig(
    val enabled: Boolean = true,
    val preset: PresetType = PresetType.GLASS,
    val themeName: String = "Centa Frosted",
    val backgroundOpacity: Float = 0.84f,
    val blurStrength: Float = 0.72f,
    val liquidGlassEnabled: Boolean = false,
    val customAccentHex: String = "#9482F7",
    val customBgHex: String = "#121418",
    val customTileHex: String = "#26FFFFFF",
    val customTextHex: String = "#FFFFFF"
) {
    fun toJson(): String = JSONObject().apply {
        put("enabled", enabled)
        put("preset", preset.id)
        put("themeName", themeName)
        put("backgroundOpacity", backgroundOpacity.toDouble())
        put("blurStrength", blurStrength.toDouble())
        put("liquidGlassEnabled", liquidGlassEnabled)
        put("customAccentHex", customAccentHex)
        put("customBgHex", customBgHex)
        put("customTileHex", customTileHex)
        put("customTextHex", customTextHex)
    }.toString()

    companion object {
        fun fromJson(raw: String?): CentaConfig {
            if (raw.isNullOrBlank()) return CentaConfig()
            return try {
                val obj = JSONObject(raw)
                CentaConfig(
                    enabled = obj.optBoolean("enabled", true),
                    preset = PresetType.fromId(obj.optString("preset", "glass")),
                    themeName = obj.optString("themeName", "Centa Frosted"),
                    backgroundOpacity = obj.optDouble("backgroundOpacity", 0.84).toFloat().coerceIn(0.1f, 1f),
                    blurStrength = obj.optDouble("blurStrength", 0.72).toFloat().coerceIn(0f, 1f),
                    liquidGlassEnabled = obj.optBoolean("liquidGlassEnabled", false),
                    customAccentHex = obj.optString("customAccentHex", "#9482F7"),
                    customBgHex = obj.optString("customBgHex", "#121418"),
                    customTileHex = obj.optString("customTileHex", "#26FFFFFF"),
                    customTextHex = obj.optString("customTextHex", "#FFFFFF")
                )
            } catch (_: Throwable) {
                CentaConfig()
            }
        }
    }
}