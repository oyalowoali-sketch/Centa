package dev.midnit.centa.xposed.adapters

import android.view.ViewGroup
import dev.midnit.centa.xposed.HookVerifier

data class AdapterHookResult(
    val success: Boolean,
    val adapterName: String,
    val verificationNotes: List<String>
)

interface SystemUiAdapter {
    val name: String
    fun installHooks(
        classLoader: ClassLoader,
        verifier: HookVerifier,
        onShadeWindowAttached: (ViewGroup) -> Unit
    ): AdapterHookResult
}