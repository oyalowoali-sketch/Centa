package dev.midnit.centa.xposed.adapters

import android.view.ViewGroup
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import dev.midnit.centa.xposed.HookVerifier

open class OneUi80Adapter : SystemUiAdapter {
    override val name: String = "OneUi80Adapter"

    protected open val shadeWindowCandidates = listOf(
        "com.android.systemui.shade.NotificationShadeWindowView",
        "com.android.systemui.statusbar.phone.NotificationShadeWindowView"
    )

    protected open val splitHelperCandidates = listOf(
        "com.android.systemui.shade.SecPanelSplitHelper",
        "com.android.systemui.shade.SamsungPanelSplitHelper"
    )

    override fun installHooks(
        classLoader: ClassLoader,
        verifier: HookVerifier,
        onShadeWindowAttached: (ViewGroup) -> Unit
    ): AdapterHookResult {
        val windowClass = verifier.findFirstMatchingClass(shadeWindowCandidates, "ShadeWindowView")
            ?: return AdapterHookResult(false, name, verifier.notes)

        if (!verifier.hasMethod(windowClass, "onAttachedToWindow")) {
            return AdapterHookResult(false, name, verifier.notes)
        }

        verifier.findFirstMatchingClass(splitHelperCandidates, "SecPanelSplitHelper")

        XposedHelpers.findAndHookMethod(
            windowClass,
            "onAttachedToWindow",
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val root = param.thisObject as? ViewGroup ?: return
                    onShadeWindowAttached(root)
                }
            }
        )

        XposedBridge.log("[Centa][$name] Hooked ${windowClass.name}.onAttachedToWindow successfully.")
        return AdapterHookResult(true, name, verifier.notes)
    }
}