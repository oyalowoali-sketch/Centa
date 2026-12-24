package dev.midnit.centa.xposed

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.os.Build
import android.view.MotionEvent
import android.view.ViewGroup
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_LoadPackage
import de.robv.android.xposed.XSharedPreferences
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import dev.midnit.centa.ipc.CentaPrefsBridge
import dev.midnit.centa.model.CentaConfig
import dev.midnit.centa.model.DiagnosticsReport
import dev.midnit.centa.xposed.adapters.OneUi80Adapter
import dev.midnit.centa.xposed.adapters.OneUi85Adapter
import dev.midnit.centa.xposed.adapters.OneUi90Adapter
import dev.midnit.centa.xposed.adapters.SafeFallbackAdapter
import dev.midnit.centa.xposed.ui.CentaControlCenterView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CentaXposedInit : IXposedHookLoadPackage {

    private var currentConfig = CentaConfig()
    private var controlCenterView: CentaControlCenterView? = null
    private var isPanelOpen = false
    private var trackingTopRightSwipe = false
    private var swipeStartY = 0f

    private val ringLogs = ArrayDeque<String>(60)
    private var latestReport = DiagnosticsReport()

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        if (lpparam.packageName != "com.android.systemui") return

        log("Initializing Centa Stage 1 inside com.android.systemui...")
        loadInitialConfig()

        XposedHelpers.findAndHookMethod(
            "android.app.Application",
            lpparam.classLoader,
            "onCreate",
            object : de.robv.android.xposed.XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val appContext = param.thisObject as? Context ?: return
                    if (appContext.packageName != "com.android.systemui") return
                    onSystemUiContextReady(appContext, lpparam.classLoader)
                }
            }
        )
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    private fun onSystemUiContextReady(context: Context, classLoader: ClassLoader) {
        val buildInfo = OneUiDetector.detect(context)
        log("Detected ${buildInfo.deviceModel} | ${buildInfo.oneUiDisplayName} (${buildInfo.oneUiCode}) | SystemUI ${buildInfo.systemUiVersion}")

        val safeToHook = CrashGuard.evaluateAndArm(context)
        if (!safeToHook) {
            latestReport = DiagnosticsReport(
                moduleHooked = false,
                safeModeTripped = true,
                crashCount = CrashGuard.crashCount,
                deviceModel = buildInfo.deviceModel,
                androidVersion = buildInfo.androidVersion,
                buildIncremental = buildInfo.buildIncremental,
                oneUiVersionName = buildInfo.oneUiDisplayName,
                oneUiVersionCode = buildInfo.oneUiCode,
                systemUiVersion = buildInfo.systemUiVersion,
                activeAdapter = "SafeModeBypass",
                verificationNotes = listOf("Bootloop CrashGuard tripped (${CrashGuard.crashCount} crashes). Stock Quick Panel active."),
                recentLogs = ringLogs.toList()
            )
            registerIpcReceivers(context)
            broadcastStatus(context)
            return
        }

        val adapter = when {
            buildInfo.oneUiCode in 80000..80499 -> OneUi80Adapter()
            buildInfo.oneUiCode in 80500..89999 -> OneUi85Adapter()
            buildInfo.oneUiCode >= 90000 -> OneUi90Adapter()
            else -> SafeFallbackAdapter()
        }

        val verifier = HookVerifier(classLoader)
        val result = adapter.installHooks(classLoader, verifier) { shadeWindow ->
            attachOverlayAndTouchIntercept(shadeWindow)
        }

        latestReport = DiagnosticsReport(
            moduleHooked = result.success,
            safeModeTripped = false,
            crashCount = CrashGuard.crashCount,
            deviceModel = buildInfo.deviceModel,
            androidVersion = buildInfo.androidVersion,
            buildIncremental = buildInfo.buildIncremental,
            oneUiVersionName = buildInfo.oneUiDisplayName,
            oneUiVersionCode = buildInfo.oneUiCode,
            systemUiVersion = buildInfo.systemUiVersion,
            activeAdapter = result.adapterName,
            verificationNotes = result.verificationNotes,
            recentLogs = ringLogs.toList()
        )

        registerIpcReceivers(context)
        broadcastStatus(context)
    }

    private fun attachOverlayAndTouchIntercept(shadeWindow: ViewGroup) {
        val ctx = shadeWindow.context
        if (controlCenterView == null) {
            val panel = CentaControlCenterView(ctx, currentConfig) {
                isPanelOpen = false
            }
            controlCenterView = panel
            shadeWindow.addView(
                panel,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
            log("Attached CentaControlCenterView to ${shadeWindow.javaClass.simpleName}")
        }

        XposedHelpers.findAndHookMethod(
            shadeWindow.javaClass,
            "dispatchTouchEvent",
            MotionEvent::class.java,
            object : de.robv.android.xposed.XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val event = param.args[0] as? MotionEvent ?: return
                    val panel = controlCenterView ?: return
                    if (!currentConfig.enabled) return

                    if (isPanelOpen) {
                        panel.dispatchTouchEvent(event)
                        param.result = true
                        return
                    }

                    val screenWidth = shadeWindow.width.takeIf { it > 0 } ?: ctx.resources.displayMetrics.widthPixels
                    val isLandscape = ctx.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                    val rightZoneStart = screenWidth * (if (isLandscape) 0.65f else 0.55f)
                    val topEdgeLimit = (72 * ctx.resources.displayMetrics.density)

                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            if (event.x >= rightZoneStart && event.y <= topEdgeLimit) {
                                trackingTopRightSwipe = true
                                swipeStartY = event.y
                                log("Top-right swipe detected at x=${event.x.toInt()}")
                            } else {
                                trackingTopRightSwipe = false
                            }
                        }
                        MotionEvent.ACTION_MOVE -> {
                            if (trackingTopRightSwipe) {
                                val dy = event.y - swipeStartY
                                if (dy > 12f) {
                                    val progress = (dy / (240f * ctx.resources.displayMetrics.density)).coerceIn(0f, 1f)
                                    panel.updateDragProgress(progress)
                                    param.result = true
                                }
                            }
                        }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                            if (trackingTopRightSwipe) {
                                val dy = event.y - swipeStartY
                                trackingTopRightSwipe = false
                                if (dy > 64f * ctx.resources.displayMetrics.density) {
                                    isPanelOpen = true
                                    panel.expandAnimated()
                                } else {
                                    panel.collapseAnimated()
                                }
                                param.result = true
                            }
                        }
                    }
                }
            }
        )
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    private fun registerIpcReceivers(context: Context) {
        val filter = IntentFilter().apply {
            addAction(CentaPrefsBridge.ACTION_CONFIG_UPDATED)
            addAction(CentaPrefsBridge.ACTION_REQUEST_STATUS)
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                when (intent.action) {
                    CentaPrefsBridge.ACTION_CONFIG_UPDATED -> {
                        val json = intent.getStringExtra(CentaPrefsBridge.EXTRA_PAYLOAD) ?: return
                        currentConfig = CentaConfig.fromJson(json)
                        controlCenterView?.updateConfig(currentConfig)
                        log("Live config applied: preset=${currentConfig.preset.id}, enabled=${currentConfig.enabled}")
                    }
                    CentaPrefsBridge.ACTION_REQUEST_STATUS -> {
                        broadcastStatus(ctx)
                    }
                }
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
    }

    private fun broadcastStatus(context: Context) {
        val updated = latestReport.copy(recentLogs = ringLogs.toList())
        val intent = Intent(CentaPrefsBridge.ACTION_STATUS_REPORT).apply {
            setPackage("dev.midnit.centa")
            putExtra(CentaPrefsBridge.EXTRA_PAYLOAD, updated.toJson())
        }
        context.sendBroadcast(intent)
    }

    private fun loadInitialConfig() {
        try {
            val prefs = XSharedPreferences("dev.midnit.centa", CentaPrefsBridge.PREFS_NAME)
            prefs.makeWorldReadable()
            prefs.reload()
            val raw = prefs.getString(CentaPrefsBridge.KEY_CONFIG_JSON, null)
            if (!raw.isNullOrBlank()) {
                currentConfig = CentaConfig.fromJson(raw)
            }
        } catch (t: Throwable) {
            log("XSharedPreferences initial read fallback: ${t.message}")
        }
    }

    private fun log(msg: String) {
        val ts = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())
        val line = "[$ts] $msg"
        if (ringLogs.size >= 60) ringLogs.removeFirst()
        ringLogs.addLast(line)
        XposedBridge.log("[Centa] $msg")
    }
}