package dev.midnit.centa.model

import android.os.Build
import org.json.JSONArray
import org.json.JSONObject

data class DiagnosticsReport(
    val moduleHooked: Boolean = false,
    val safeModeTripped: Boolean = false,
    val crashCount: Int = 0,
    val deviceModel: String = Build.MODEL,
    val androidVersion: String = "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
    val buildIncremental: String = Build.VERSION.INCREMENTAL,
    val oneUiVersionName: String = "Detecting...",
    val oneUiVersionCode: Int = 0,
    val systemUiVersion: String = "Unknown",
    val activeAdapter: String = "None",
    val verificationNotes: List<String> = emptyList(),
    val recentLogs: List<String> = emptyList()
) {
    fun toJson(): String = JSONObject().apply {
        put("moduleHooked", moduleHooked)
        put("safeModeTripped", safeModeTripped)
        put("crashCount", crashCount)
        put("deviceModel", deviceModel)
        put("androidVersion", androidVersion)
        put("buildIncremental", buildIncremental)
        put("oneUiVersionName", oneUiVersionName)
        put("oneUiVersionCode", oneUiVersionCode)
        put("systemUiVersion", systemUiVersion)
        put("activeAdapter", activeAdapter)
        put("verificationNotes", JSONArray(verificationNotes))
        put("recentLogs", JSONArray(recentLogs))
    }.toString()

    fun formatForExport(): String = buildString {
        appendLine("=== CENTA DIAGNOSTICS REPORT ===")
        appendLine("Model: $deviceModel")
        appendLine("Android: $androidVersion")
        appendLine("Build: $buildIncremental")
        appendLine("One UI: $oneUiVersionName ($oneUiVersionCode)")
        appendLine("SystemUI: $systemUiVersion")
        appendLine("Module Hooked: $moduleHooked")
        appendLine("Active Adapter: $activeAdapter")
        appendLine("Safe Mode Tripped: $safeModeTripped (crashes=$crashCount)")
        appendLine("\n--- Hook Verification ---")
        if (verificationNotes.isEmpty()) appendLine("No SystemUI handshake received yet.")
        verificationNotes.forEach { appendLine("• $it") }
        appendLine("\n--- Recent Logs ---")
        recentLogs.forEach { appendLine(it) }
    }

    companion object {
        fun fromJson(raw: String?): DiagnosticsReport {
            if (raw.isNullOrBlank()) return DiagnosticsReport()
            return try {
                val o = JSONObject(raw)
                val notes = mutableListOf<String>()
                o.optJSONArray("verificationNotes")?.let { arr ->
                    for (i in 0 until arr.length()) notes.add(arr.optString(i))
                }
                val logs = mutableListOf<String>()
                o.optJSONArray("recentLogs")?.let { arr ->
                    for (i in 0 until arr.length()) logs.add(arr.optString(i))
                }
                DiagnosticsReport(
                    moduleHooked = o.optBoolean("moduleHooked", false),
                    safeModeTripped = o.optBoolean("safeModeTripped", false),
                    crashCount = o.optInt("crashCount", 0),
                    deviceModel = o.optString("deviceModel", Build.MODEL),
                    androidVersion = o.optString("androidVersion", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"),
                    buildIncremental = o.optString("buildIncremental", Build.VERSION.INCREMENTAL),
                    oneUiVersionName = o.optString("oneUiVersionName", "Unknown"),
                    oneUiVersionCode = o.optInt("oneUiVersionCode", 0),
                    systemUiVersion = o.optString("systemUiVersion", "Unknown"),
                    activeAdapter = o.optString("activeAdapter", "None"),
                    verificationNotes = notes,
                    recentLogs = logs
                )
            } catch (_: Throwable) {
                DiagnosticsReport()
            }
        }
    }
}