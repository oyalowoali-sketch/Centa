package dev.midnit.centa.xposed.adapters

import android.view.ViewGroup
import dev.midnit.centa.xposed.HookVerifier

class SafeFallbackAdapter : SystemUiAdapter {
    override val name: String = "SafeFallbackAdapter"

    override fun installHooks(
        classLoader: ClassLoader,
        verifier: HookVerifier,
        onShadeWindowAttached: (ViewGroup) -> Unit
    ): AdapterHookResult {
        verifier.record("Unknown/newer One UI build detected. Running strict safety verification.")
        val candidate = verifier.findFirstMatchingClass(
            listOf(
                "com.android.systemui.shade.NotificationShadeWindowView",
                "com.android.systemui.scene.ui.view.WindowRootView"
            ),
            "ShadeWindowProbe"
        )
        if (candidate == null || !verifier.hasMethod(candidate, "onAttachedToWindow")) {
            verifier.record("Safety abort: stock Samsung Quick Panel preserved.")
            return AdapterHookResult(false, name, verifier.notes)
        }
        return OneUi85Adapter().installHooks(classLoader, verifier, onShadeWindowAttached)
            .copy(adapterName = "$name->OneUi85Adapter")
    }
}