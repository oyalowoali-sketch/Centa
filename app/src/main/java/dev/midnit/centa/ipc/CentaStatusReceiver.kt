package dev.midnit.centa.ipc

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dev.midnit.centa.model.DiagnosticsReport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class CentaStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == CentaPrefsBridge.ACTION_STATUS_REPORT) {
            val payload = intent.getStringExtra(CentaPrefsBridge.EXTRA_PAYLOAD) ?: return
            val report = DiagnosticsReport.fromJson(payload)
            CentaPrefsBridge.saveDiagnostics(context, report)
            _latestReport.value = report
        }
    }

    companion object {
        private val _latestReport = MutableStateFlow<DiagnosticsReport?>(null)
        val latestReport: StateFlow<DiagnosticsReport?> = _latestReport.asStateFlow()
    }
}