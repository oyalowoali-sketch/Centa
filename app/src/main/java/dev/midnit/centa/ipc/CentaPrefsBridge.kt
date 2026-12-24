package dev.midnit.centa.ipc

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import dev.midnit.centa.model.CentaConfig
import dev.midnit.centa.model.DiagnosticsReport

object CentaPrefsBridge {
    const val PREFS_NAME = "centa_prefs"
    const val KEY_CONFIG_JSON = "config_json"
    const val KEY_DIAGNOSTICS_JSON = "diagnostics_json"

    const val ACTION_CONFIG_UPDATED = "dev.midnit.centa.ACTION_CONFIG_UPDATED"
    const val ACTION_REQUEST_STATUS = "dev.midnit.centa.ACTION_REQUEST_STATUS"
    const val ACTION_STATUS_REPORT = "dev.midnit.centa.ACTION_STATUS_REPORT"
    const val EXTRA_PAYLOAD = "payload"

    @SuppressLint("WorldReadableFiles")
    fun saveConfig(context: Context, config: CentaConfig) {
        val json = config.toJson()
        @Suppress("DEPRECATION")
        val mode = try {
            Context.MODE_WORLD_READABLE
        } catch (_: SecurityException) {
            Context.MODE_PRIVATE
        }
        context.getSharedPreferences(PREFS_NAME, mode)
            .edit()
            .putString(KEY_CONFIG_JSON, json)
            .apply()

        val intent = Intent(ACTION_CONFIG_UPDATED).apply {
            setPackage("com.android.systemui")
            putExtra(EXTRA_PAYLOAD, json)
        }
        context.sendBroadcast(intent)
    }

    fun loadConfig(context: Context): CentaConfig {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CONFIG_JSON, null)
        return CentaConfig.fromJson(raw)
    }

    fun saveDiagnostics(context: Context, report: DiagnosticsReport) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DIAGNOSTICS_JSON, report.toJson())
            .apply()
    }

    fun loadDiagnostics(context: Context): DiagnosticsReport {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_DIAGNOSTICS_JSON, null)
        return DiagnosticsReport.fromJson(raw)
    }

    fun requestSystemUiStatus(context: Context) {
        val intent = Intent(ACTION_REQUEST_STATUS).apply {
            setPackage("com.android.systemui")
        }
        context.sendBroadcast(intent)
    }
}