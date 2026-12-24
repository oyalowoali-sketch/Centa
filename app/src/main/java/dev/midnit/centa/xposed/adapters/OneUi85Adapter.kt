package dev.midnit.centa.xposed.adapters

class OneUi85Adapter : OneUi80Adapter() {
    override val name: String = "OneUi85Adapter"

    override val shadeWindowCandidates = listOf(
        "com.android.systemui.shade.NotificationShadeWindowView",
        "com.android.systemui.scene.ui.view.WindowRootView",
        "com.android.systemui.statusbar.phone.NotificationShadeWindowView"
    )

    override val splitHelperCandidates = listOf(
        "com.android.systemui.shade.SecPanelSplitHelper",
        "com.android.systemui.shade.domain.interactor.SecPanelSplitInteractor"
    )
}