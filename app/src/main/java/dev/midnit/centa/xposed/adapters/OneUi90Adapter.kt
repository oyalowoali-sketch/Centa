package dev.midnit.centa.xposed.adapters

class OneUi90Adapter : OneUi85Adapter() {
    override val name: String = "OneUi90Adapter"

    override val shadeWindowCandidates = listOf(
        "com.android.systemui.scene.ui.view.WindowRootView",
        "com.android.systemui.shade.NotificationShadeWindowView"
    )
}