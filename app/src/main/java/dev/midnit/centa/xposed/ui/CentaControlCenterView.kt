package dev.midnit.centa.xposed.ui

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.provider.Settings
import android.telephony.TelephonyManager
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.dynamicanimation.animation.DynamicAnimation
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce
import dev.midnit.centa.model.CentaConfig
import dev.midnit.centa.model.PresetType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@SuppressLint("ViewConstructor")
class CentaControlCenterView(
    context: Context,
    private var config: CentaConfig,
    private val onDismissRequested: () -> Unit
) : FrameLayout(context) {

    private val contentWrapper = FrameLayout(context)
    private var dismissStartY = 0f

    init {
        isClickable = true
        isFocusable = true
        visibility = View.GONE
        alpha = 0f
        addView(
            contentWrapper,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        )
        rebuildUi()
    }

    fun updateConfig(newConfig: CentaConfig) {
        config = newConfig
        if (!config.enabled && visibility == View.VISIBLE) {
            collapseAnimated()
        }
        rebuildUi()
    }

    fun updateDragProgress(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        if (visibility != View.VISIBLE) {
            visibility = View.VISIBLE
            refreshLiveStates()
        }
        alpha = clamped
        contentWrapper.translationY = -dp(36) * (1f - clamped)
        contentWrapper.scaleX = 0.96f + 0.04f * clamped
        contentWrapper.scaleY = 0.96f + 0.04f * clamped
    }

    fun expandAnimated() {
        if (!config.enabled) return
        if (visibility != View.VISIBLE) {
            visibility = View.VISIBLE
            refreshLiveStates()
        }
        SpringAnimation(this, DynamicAnimation.ALPHA, 1f).apply {
            spring.stiffness = SpringForce.STIFFNESS_MEDIUM_LOW
            spring.dampingRatio = SpringForce.DAMPING_RATIO_NO_BOUNCY
            start()
        }
        SpringAnimation(contentWrapper, DynamicAnimation.TRANSLATION_Y, 0f).apply {
            spring.stiffness = SpringForce.STIFFNESS_MEDIUM_LOW
            spring.dampingRatio = 0.86f
            start()
        }
        SpringAnimation(contentWrapper, DynamicAnimation.SCALE_X, 1f).start()
        SpringAnimation(contentWrapper, DynamicAnimation.SCALE_Y, 1f).start()
    }

    fun collapseAnimated() {
        SpringAnimation(this, DynamicAnimation.ALPHA, 0f).apply {
            spring.stiffness = SpringForce.STIFFNESS_MEDIUM
            spring.dampingRatio = SpringForce.DAMPING_RATIO_NO_BOUNCY
            addEndListener { _, _, _, _ ->
                visibility = View.GONE
                onDismissRequested()
            }
            start()
        }
        SpringAnimation(contentWrapper, DynamicAnimation.TRANSLATION_Y, -dp(28).toFloat()).start()
    }

    override fun onConfigurationChanged(newConfig: Configuration?) {
        super.onConfigurationChanged(newConfig)
        rebuildUi()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                dismissStartY = event.rawY
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dy = event.rawY - dismissStartY
                if (dy < 0f) {
                    val progress = (1f + dy / dp(260)).coerceIn(0f, 1f)
                    alpha = progress
                    contentWrapper.translationY = dy * 0.35f
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val dy = event.rawY - dismissStartY
                if (dy < -dp(64)) {
                    collapseAnimated()
                } else {
                    expandAnimated()
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun refreshLiveStates() {
        rebuildUi()
    }

    private fun rebuildUi() {
        contentWrapper.removeAllViews()
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

        val opacityAlpha = (config.backgroundOpacity * 255).toInt().coerceIn(40, 255)
        val baseBackdrop = when (config.preset) {
            PresetType.MONO -> Color.argb(opacityAlpha, 10, 10, 12)
            PresetType.COLOR -> Color.argb(opacityAlpha, 16, 16, 20)
            PresetType.GLASS -> Color.argb(opacityAlpha, 22, 28, 34)
            PresetType.CUSTOM -> applyAlpha(parseColorSafe(config.customBgHex, 0x121418), opacityAlpha)
        }
        setBackgroundColor(baseBackdrop)

        val scroll = ScrollView(context).apply {
            isVerticalScrollBarEnabled = false
            setPadding(dp(20), dp(42), dp(20), dp(28))
        }

        val rootCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LayoutParams(
                if (isLandscape) dp(560) else LayoutParams.MATCH_PARENT,
                LayoutParams.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL
            )
        }

        when (config.preset) {
            PresetType.MONO -> buildMonoPreset(rootCol)
            PresetType.COLOR -> buildColorPreset(rootCol)
            PresetType.GLASS, PresetType.CUSTOM -> buildGlassPreset(rootCol)
        }

        scroll.addView(rootCol)
        contentWrapper.addView(scroll)
    }

    private fun buildMonoPreset(container: LinearLayout) {
        val state = readDeviceState()

        container.addView(LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), 0, dp(4), dp(14))

            addView(TextView(context).apply {
                text = state.dateLabel
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                typeface = Typeface.DEFAULT_BOLD
                layoutParams = LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
            })

            addView(TextView(context).apply {
                text = "${state.carrier}  •  ${state.batteryPct}%"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                typeface = Typeface.DEFAULT_BOLD
            })
        })

        val topPills = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, dp(12))
        }
        topPills.addView(
            createConnectivityPill(
                iconRes = android.R.drawable.ic_menu_share,
                title = "Wi-Fi",
                subtitle = if (state.wifiOn) "Connected" else "Off",
                active = state.wifiOn,
                activeBg = Color.WHITE,
                inactiveBg = Color.parseColor("#060606"),
                activeFg = Color.BLACK,
                inactiveFg = Color.WHITE
            ),
            LinearLayout.LayoutParams(0, dp(64), 1f).apply { marginEnd = dp(10) }
        )
        topPills.addView(
            createConnectivityPill(
                iconRes = android.R.drawable.stat_sys_data_bluetooth,
                title = "Mobile Data",
                subtitle = if (state.dataOn) "Active" else "Off",
                active = state.dataOn,
                activeBg = Color.WHITE,
                inactiveBg = Color.parseColor("#060606"),
                activeFg = Color.BLACK,
                inactiveFg = Color.WHITE
            ),
            LinearLayout.LayoutParams(0, dp(64), 1f)
        )
        container.addView(topPills)

        val midRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, dp(12))
        }
        midRow.addView(
            createMediaCard(
                bgColor = Color.parseColor("#060606"),
                borderColor = Color.TRANSPARENT,
                accentColor = Color.WHITE,
                compactMonoStyle = true
            ),
            LinearLayout.LayoutParams(0, dp(152), 1f).apply { marginEnd = dp(10) }
        )
        val slidersRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        slidersRow.addView(
            createVerticalSlider(
                fillFraction = state.brightnessPct / 100f,
                trackColor = Color.parseColor("#060606"),
                fillColor = Color.WHITE,
                iconTint = Color.BLACK,
                iconRes = android.R.drawable.ic_menu_day,
                cornerRadiusDp = 34f
            ),
            LinearLayout.LayoutParams(0, dp(152), 1f).apply { marginEnd = dp(10) }
        )
        slidersRow.addView(
            createVerticalSlider(
                fillFraction = state.volumePct / 100f,
                trackColor = Color.parseColor("#060606"),
                fillColor = Color.WHITE,
                iconTint = Color.BLACK,
                iconRes = android.R.drawable.ic_lock_silent_mode_off,
                cornerRadiusDp = 34f
            ),
            LinearLayout.LayoutParams(0, dp(152), 1f)
        )
        midRow.addView(slidersRow, LinearLayout.LayoutParams(0, dp(152), 1f))
        container.addView(midRow)

        container.addView(FrameLayout(context).apply {
            background = roundRect(Color.parseColor("#060606"), dp(27).toFloat(), Color.TRANSPARENT)
            setPadding(dp(20), 0, dp(20), 0)
            addView(TextView(context).apply {
                text = "Device Hub"
                setTextColor(Color.parseColor("#8E8E93"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.START or Gravity.CENTER_VERTICAL)
            })
            addView(TextView(context).apply {
                text = "•••"
                setTextColor(Color.parseColor("#8E8E93"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.END or Gravity.CENTER_VERTICAL)
            })
        }, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(52)).apply { bottomMargin = dp(12) })

        val items = listOf(
            ToggleSpec(android.R.drawable.ic_menu_send, state.airplaneOn),
            ToggleSpec(android.R.drawable.ic_menu_share, false),
            ToggleSpec(android.R.drawable.ic_menu_mylocation, state.locationOn),
            ToggleSpec(android.R.drawable.stat_sys_data_bluetooth, state.btOn),
            ToggleSpec(android.R.drawable.ic_menu_rotate, state.rotationLocked),
            ToggleSpec(android.R.drawable.ic_menu_day, false),
            ToggleSpec(android.R.drawable.ic_menu_view, true),
            ToggleSpec(android.R.drawable.ic_menu_camera, false),
            ToggleSpec(android.R.drawable.ic_menu_crop, false),
            ToggleSpec(android.R.drawable.ic_menu_compass, false),
            ToggleSpec(android.R.drawable.ic_lock_silent_mode_off, true),
            ToggleSpec(android.R.drawable.ic_menu_upload, false),
            ToggleSpec(android.R.drawable.ic_btn_speak_now, false),
            ToggleSpec(android.R.drawable.ic_menu_sort_by_size, state.darkModeOn),
            ToggleSpec(android.R.drawable.ic_menu_manage, false),
            ToggleSpec(android.R.drawable.ic_menu_preferences, false)
        )
        container.addView(buildCircleGrid(items, columns = 4) { active ->
            Triple(
                if (active) Color.WHITE else Color.parseColor("#060606"),
                if (active) Color.BLACK else Color.WHITE,
                Color.TRANSPARENT
            )
        })

        container.addView(TextView(context).apply {
            text = "Edit"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            background = roundRect(Color.parseColor("#18181C"), dp(16).toFloat(), Color.TRANSPARENT)
            setPadding(dp(22), dp(7), dp(22), dp(7))
        }, LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            topMargin = dp(14)
        })
    }

    private fun buildColorPreset(container: LinearLayout) {
        val state = readDeviceState()
        val cardBg = Color.parseColor("#24242A")

        container.addView(LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), 0, dp(4), dp(14))
            addView(TextView(context).apply {
                text = "${state.carrier}  •  ${state.dateLabel}"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                typeface = Typeface.DEFAULT_BOLD
                layoutParams = LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
            })
            addView(TextView(context).apply {
                text = "${state.batteryPct}%"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                typeface = Typeface.DEFAULT_BOLD
                background = roundRect(Color.parseColor("#30C878"), dp(10).toFloat(), Color.TRANSPARENT)
                setPadding(dp(8), dp(2), dp(8), dp(2))
            })
        })

        val row1 = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, dp(12))
        }
        val cluster = GridLayout(context).apply {
            columnCount = 2
            rowCount = 2
            background = roundRect(cardBg, dp(26).toFloat(), Color.TRANSPARENT)
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        val clusterSpecs = listOf(
            Triple(android.R.drawable.ic_menu_send, Color.parseColor("#34343C"), Color.WHITE),
            Triple(android.R.drawable.ic_menu_share, Color.parseColor("#28CD41"), Color.WHITE),
            Triple(android.R.drawable.ic_menu_sort_by_size, Color.parseColor("#34343C"), Color.WHITE),
            Triple(android.R.drawable.stat_sys_data_bluetooth, Color.parseColor("#FF2D55"), Color.WHITE)
        )
        clusterSpecs.forEachIndexed { idx, (icon, bg, fg) ->
            cluster.addView(createCircleIcon(icon, bg, fg, Color.TRANSPARENT, dp(56)), GridLayout.LayoutParams().apply {
                width = 0
                height = dp(56)
                columnSpec = GridLayout.spec(idx % 2, 1f)
                rowSpec = GridLayout.spec(idx / 2, 1f)
                setMargins(dp(4), dp(4), dp(4), dp(4))
            })
        }
        row1.addView(cluster, LinearLayout.LayoutParams(0, dp(152), 1f).apply { marginEnd = dp(10) })
        row1.addView(
            createMediaCard(
                bgColor = cardBg,
                borderColor = Color.TRANSPARENT,
                accentColor = Color.parseColor("#FF9500"),
                compactMonoStyle = false
            ),
            LinearLayout.LayoutParams(0, dp(152), 1f)
        )
        container.addView(row1)

        val row2 = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, dp(12))
        }
        val leftSub = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val topCircles = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        topCircles.addView(
            createCircleIcon(android.R.drawable.ic_menu_rotate, Color.WHITE, Color.parseColor("#FF3B30"), Color.TRANSPARENT, dp(64)),
            LinearLayout.LayoutParams(0, dp(64), 1f).apply { marginEnd = dp(10) }
        )
        topCircles.addView(
            createCircleIcon(android.R.drawable.ic_menu_view, cardBg, Color.WHITE, Color.TRANSPARENT, dp(64)),
            LinearLayout.LayoutParams(0, dp(64), 1f)
        )
        leftSub.addView(topCircles, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(64)).apply { bottomMargin = dp(12) })
        leftSub.addView(
            createConnectivityPill(
                iconRes = android.R.drawable.ic_lock_idle_alarm,
                title = "Do Not Disturb",
                subtitle = "Off",
                active = false,
                activeBg = Color.WHITE,
                inactiveBg = cardBg,
                activeFg = Color.BLACK,
                inactiveFg = Color.WHITE
            ),
            LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(76))
        )
        row2.addView(leftSub, LinearLayout.LayoutParams(0, dp(152), 1f).apply { marginEnd = dp(10) })

        val rightSliders = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        rightSliders.addView(
            createVerticalSlider(
                fillFraction = state.brightnessPct / 100f,
                trackColor = cardBg,
                fillColor = Color.WHITE,
                iconTint = Color.parseColor("#FFCC00"),
                iconRes = android.R.drawable.ic_menu_day,
                cornerRadiusDp = 24f
            ),
            LinearLayout.LayoutParams(0, dp(152), 1f).apply { marginEnd = dp(10) }
        )
        rightSliders.addView(
            createVerticalSlider(
                fillFraction = state.volumePct / 100f,
                trackColor = cardBg,
                fillColor = Color.WHITE,
                iconTint = Color.parseColor("#32ADE6"),
                iconRes = android.R.drawable.ic_lock_silent_mode_off,
                cornerRadiusDp = 24f
            ),
            LinearLayout.LayoutParams(0, dp(152), 1f)
        )
        row2.addView(rightSliders, LinearLayout.LayoutParams(0, dp(152), 1f))
        container.addView(row2)

        val lowerItems = listOf(
            ToggleSpec(android.R.drawable.ic_menu_mylocation, true),
            ToggleSpec(android.R.drawable.ic_menu_day, false),
            ToggleSpec(android.R.drawable.ic_menu_view, true),
            ToggleSpec(android.R.drawable.ic_menu_camera, false),
            ToggleSpec(android.R.drawable.ic_menu_share, false),
            ToggleSpec(android.R.drawable.ic_btn_speak_now, false),
            ToggleSpec(android.R.drawable.ic_menu_compass, false),
            ToggleSpec(android.R.drawable.ic_popup_sync, false),
            ToggleSpec(android.R.drawable.ic_lock_silent_mode_off, true),
            ToggleSpec(android.R.drawable.ic_menu_rotate, false),
            ToggleSpec(android.R.drawable.ic_menu_preferences, false),
            ToggleSpec(android.R.drawable.ic_input_add, false)
        )
        container.addView(buildCircleGrid(lowerItems, columns = 4) { active ->
            Triple(
                if (active) Color.WHITE else cardBg,
                if (active) Color.parseColor("#FF9500") else Color.WHITE,
                Color.TRANSPARENT
            )
        })
    }

    private fun buildGlassPreset(container: LinearLayout) {
        val state = readDeviceState()
        val glassFill = Color.parseColor("#2AFFFFFF")
        val glassActive = Color.parseColor("#E6FFFFFF")
        val rimColor = Color.parseColor("#4AFFFFFF")
        val blueAccent = if (config.preset == PresetType.CUSTOM) {
            parseColorSafe(config.customAccentHex, 0x0A84FF)
        } else {
            Color.parseColor("#0A84FF")
        }

        container.addView(LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), 0, dp(4), dp(8))
            addView(TextView(context).apply {
                text = "+"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
                layoutParams = LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
            })
            addView(TextView(context).apply {
                text = "⏻"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            })
        })

        container.addView(LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), 0, dp(4), dp(14))
            addView(TextView(context).apply {
                text = state.carrier
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                typeface = Typeface.DEFAULT_BOLD
                layoutParams = LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
            })
            addView(TextView(context).apply {
                text = "${state.batteryPct}%"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                typeface = Typeface.DEFAULT_BOLD
            })
        })

        container.addView(
            createFullWidthGlassMediaCard(glassFill, rimColor),
            LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(132)).apply { bottomMargin = dp(12) }
        )

        val connRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, dp(12))
        }
        val connButtons = listOf(
            Triple(android.R.drawable.ic_menu_share, state.wifiOn, blueAccent),
            Triple(android.R.drawable.ic_menu_sort_by_size, false, Color.WHITE),
            Triple(android.R.drawable.ic_menu_compass, false, Color.parseColor("#8E8E93")),
            Triple(android.R.drawable.stat_sys_data_bluetooth, state.btOn, blueAccent)
        )
        connButtons.forEachIndexed { i, (icon, active, activeIconColor) ->
            connRow.addView(
                createCircleIcon(
                    iconRes = icon,
                    bgColor = if (active) glassActive else glassFill,
                    fgColor = if (active) activeIconColor else Color.WHITE,
                    borderColor = rimColor,
                    sizePx = dp(66)
                ),
                LinearLayout.LayoutParams(0, dp(66), 1f).apply {
                    if (i < 3) marginEnd = dp(10)
                }
            )
        }
        container.addView(connRow)

        val row3 = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, dp(12))
        }
        row3.addView(
            createCircleIcon(android.R.drawable.ic_menu_send, glassFill, Color.WHITE, rimColor, dp(66)),
            LinearLayout.LayoutParams(0, dp(66), 1f).apply { marginEnd = dp(10) }
        )
        row3.addView(
            createCircleIcon(android.R.drawable.ic_menu_rotate, glassActive, Color.parseColor("#FF453A"), rimColor, dp(66)),
            LinearLayout.LayoutParams(0, dp(66), 1f).apply { marginEnd = dp(10) }
        )
        row3.addView(
            createConnectivityPill(
                iconRes = android.R.drawable.ic_menu_share,
                title = "Quick Share",
                subtitle = "Contacts Only",
                active = false,
                activeBg = glassActive,
                inactiveBg = glassFill,
                activeFg = Color.BLACK,
                inactiveFg = Color.WHITE,
                borderColor = rimColor
            ),
            LinearLayout.LayoutParams(0, dp(66), 2.1f)
        )
        container.addView(row3)

        val row4 = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, dp(12))
        }
        val stackedPills = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        stackedPills.addView(
            createConnectivityPill(
                iconRes = android.R.drawable.ic_lock_idle_alarm,
                title = "Focus",
                subtitle = "",
                active = false,
                activeBg = glassActive,
                inactiveBg = glassFill,
                activeFg = Color.BLACK,
                inactiveFg = Color.WHITE,
                borderColor = rimColor
            ),
            LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(68)).apply { bottomMargin = dp(12) }
        )
        stackedPills.addView(
            createConnectivityPill(
                iconRes = android.R.drawable.ic_menu_view,
                title = "Smart View",
                subtitle = "Nearby Devices",
                active = false,
                activeBg = glassActive,
                inactiveBg = glassFill,
                activeFg = Color.BLACK,
                inactiveFg = Color.WHITE,
                borderColor = rimColor
            ),
            LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(68))
        )
        row4.addView(stackedPills, LinearLayout.LayoutParams(0, dp(148), 1f).apply { marginEnd = dp(10) })

        val dualSliders = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        dualSliders.addView(
            createVerticalSlider(
                fillFraction = state.volumePct / 100f,
                trackColor = glassFill,
                fillColor = Color.parseColor("#F2FFFFFF"),
                iconTint = Color.parseColor("#32ADE6"),
                iconRes = android.R.drawable.ic_lock_silent_mode_off,
                cornerRadiusDp = 34f,
                borderColor = rimColor
            ),
            LinearLayout.LayoutParams(0, dp(148), 1f).apply { marginEnd = dp(10) }
        )
        dualSliders.addView(
            createVerticalSlider(
                fillFraction = state.brightnessPct / 100f,
                trackColor = glassFill,
                fillColor = Color.parseColor("#F2FFFFFF"),
                iconTint = Color.parseColor("#FFCC00"),
                iconRes = android.R.drawable.ic_menu_day,
                cornerRadiusDp = 34f,
                borderColor = rimColor
            ),
            LinearLayout.LayoutParams(0, dp(148), 1f)
        )
        row4.addView(dualSliders, LinearLayout.LayoutParams(0, dp(148), 1f))
        container.addView(row4)

        val bottomCluster = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }

        val leftCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        leftCol.addView(
            createCircleIcon(android.R.drawable.ic_btn_speak_now, glassFill, Color.WHITE, rimColor, dp(66)),
            LinearLayout.LayoutParams(dp(66), dp(66)).apply { bottomMargin = dp(12) }
        )
        leftCol.addView(
            createCircleIcon(android.R.drawable.ic_lock_idle_charging, glassFill, Color.WHITE, rimColor, dp(66)),
            LinearLayout.LayoutParams(dp(66), dp(66))
        )
        bottomCluster.addView(leftCol, LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, dp(144)).apply { marginEnd = dp(12) })

        val torchCard = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = roundRect(glassFill, dp(26).toFloat(), rimColor)
            setPadding(dp(16), dp(14), dp(16), dp(14))
            addView(ImageView(context).apply {
                setImageResource(android.R.drawable.ic_menu_camera)
                setColorFilter(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(dp(24), dp(24))
            })
            addView(View(context), LinearLayout.LayoutParams(1, 0, 1f))
            addView(TextView(context).apply {
                text = "Torch"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                typeface = Typeface.DEFAULT_BOLD
            })
            addView(TextView(context).apply {
                text = "Off"
                setTextColor(Color.parseColor("#B0FFFFFF"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            })
        }
        bottomCluster.addView(torchCard, LinearLayout.LayoutParams(0, dp(144), 1f).apply { marginEnd = dp(12) })

        val rightCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        rightCol.addView(
            createCircleIcon(android.R.drawable.ic_menu_crop, glassFill, Color.WHITE, rimColor, dp(66)),
            LinearLayout.LayoutParams(dp(66), dp(66)).apply { bottomMargin = dp(12) }
        )
        rightCol.addView(
            createCircleIcon(android.R.drawable.ic_presence_video_online, glassFill, Color.WHITE, rimColor, dp(66)),
            LinearLayout.LayoutParams(dp(66), dp(66))
        )
        bottomCluster.addView(rightCol, LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, dp(144)))

        container.addView(bottomCluster)
    }

    private data class ToggleSpec(val iconRes: Int, val active: Boolean)

    private fun buildCircleGrid(
        items: List<ToggleSpec>,
        columns: Int,
        styleProvider: (Boolean) -> Triple<Int, Int, Int>
    ): GridLayout = GridLayout(context).apply {
        columnCount = columns
        items.forEachIndexed { idx, spec ->
            val (bg, fg, border) = styleProvider(spec.active)
            addView(
                createCircleIcon(spec.iconRes, bg, fg, border, dp(64)),
                GridLayout.LayoutParams().apply {
                    width = 0
                    height = dp(64)
                    columnSpec = GridLayout.spec(idx % columns, 1f)
                    rowSpec = GridLayout.spec(idx / columns)
                    setMargins(dp(5), dp(5), dp(5), dp(5))
                }
            )
        }
    }

    private fun createCircleIcon(
        iconRes: Int,
        bgColor: Int,
        fgColor: Int,
        borderColor: Int,
        sizePx: Int
    ): FrameLayout = FrameLayout(context).apply {
        background = roundRect(bgColor, sizePx / 2f, borderColor)
        addView(ImageView(context).apply {
            setImageResource(iconRes)
            setColorFilter(fgColor)
            layoutParams = LayoutParams(dp(24), dp(24), Gravity.CENTER)
        })
    }

    private fun createConnectivityPill(
        iconRes: Int,
        title: String,
        subtitle: String,
        active: Boolean,
        activeBg: Int,
        inactiveBg: Int,
        activeFg: Int,
        inactiveFg: Int,
        borderColor: Int = Color.TRANSPARENT
    ): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        background = roundRect(if (active) activeBg else inactiveBg, dp(32).toFloat(), borderColor)
        setPadding(dp(16), dp(8), dp(14), dp(8))

        val fg = if (active) activeFg else inactiveFg
        addView(ImageView(context).apply {
            setImageResource(iconRes)
            setColorFilter(fg)
            layoutParams = LinearLayout.LayoutParams(dp(22), dp(22)).apply { marginEnd = dp(10) }
        })

        addView(LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(TextView(context).apply {
                text = title
                setTextColor(fg)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                typeface = Typeface.DEFAULT_BOLD
                maxLines = 1
            })
            if (subtitle.isNotEmpty()) {
                addView(TextView(context).apply {
                    text = subtitle
                    setTextColor(if (active) Color.parseColor("#666666") else Color.parseColor("#9A9AA0"))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                    maxLines = 1
                })
            }
        })
    }

    private fun createVerticalSlider(
        fillFraction: Float,
        trackColor: Int,
        fillColor: Int,
        iconTint: Int,
        iconRes: Int,
        cornerRadiusDp: Float,
        borderColor: Int = Color.TRANSPARENT
    ): FrameLayout = FrameLayout(context).apply {
        val radiusPx = dp(cornerRadiusDp.toInt()).toFloat()
        background = roundRect(trackColor, radiusPx, borderColor)
        clipToOutline = true

        val fillHeight = (dp(152) * fillFraction.coerceIn(0.24f, 1f)).toInt()
        addView(View(context).apply {
            background = roundRect(fillColor, radiusPx, Color.TRANSPARENT)
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, fillHeight, Gravity.BOTTOM)
        })

        addView(ImageView(context).apply {
            setImageResource(iconRes)
            setColorFilter(iconTint)
            layoutParams = LayoutParams(dp(22), dp(22), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply {
                bottomMargin = dp(14)
            }
        })
    }

    private fun createMediaCard(
        bgColor: Int,
        borderColor: Int,
        accentColor: Int,
        compactMonoStyle: Boolean
    ): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        background = roundRect(bgColor, dp(26).toFloat(), borderColor)
        setPadding(dp(14), dp(12), dp(14), dp(14))

        if (compactMonoStyle) {
            addView(ImageView(context).apply {
                setImageResource(android.R.drawable.ic_menu_view)
                setColorFilter(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(dp(18), dp(18)).apply { gravity = Gravity.END }
            })
            addView(View(context), LinearLayout.LayoutParams(1, 0, 1f))
            addView(TextView(context).apply {
                text = "Not Playing"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                typeface = Typeface.DEFAULT_BOLD
            })
            addView(View(context), LinearLayout.LayoutParams(1, 0, 1f))
            addView(ImageView(context).apply {
                setImageResource(android.R.drawable.ic_media_play)
                setColorFilter(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(dp(26), dp(26))
            })
        } else {
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                addView(View(context).apply {
                    background = roundRect(Color.parseColor("#383842"), dp(12).toFloat(), Color.TRANSPARENT)
                    layoutParams = LinearLayout.LayoutParams(dp(44), dp(44))
                })
                addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
                addView(createCircleIcon(android.R.drawable.ic_menu_view, Color.parseColor("#33FF9500"), accentColor, Color.TRANSPARENT, dp(32)))
            })
            addView(View(context), LinearLayout.LayoutParams(1, 0, 1f))
            addView(TextView(context).apply {
                text = "Not Playing"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                typeface = Typeface.DEFAULT_BOLD
                layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
            })
            addView(TextView(context).apply {
                text = "Tap to launch media"
                setTextColor(Color.parseColor("#8E8E93"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
                layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
            })
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                addView(ImageView(context).apply {
                    setImageResource(android.R.drawable.ic_media_previous)
                    setColorFilter(accentColor)
                    layoutParams = LinearLayout.LayoutParams(dp(20), dp(20)).apply { marginEnd = dp(16) }
                })
                addView(ImageView(context).apply {
                    setImageResource(android.R.drawable.ic_media_play)
                    setColorFilter(Color.WHITE)
                    layoutParams = LinearLayout.LayoutParams(dp(24), dp(24)).apply { marginEnd = dp(16) }
                })
                addView(ImageView(context).apply {
                    setImageResource(android.R.drawable.ic_media_next)
                    setColorFilter(accentColor)
                    layoutParams = LinearLayout.LayoutParams(dp(20), dp(20))
                })
            })
        }
    }

    private fun createFullWidthGlassMediaCard(bgColor: Int, borderColor: Int): LinearLayout =
        LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = roundRect(bgColor, dp(26).toFloat(), borderColor)
            setPadding(dp(14), dp(14), dp(16), dp(14))

            addView(View(context).apply {
                background = roundRect(Color.parseColor("#24FFFFFF"), dp(16).toFloat(), borderColor)
                layoutParams = LinearLayout.LayoutParams(dp(96), dp(96)).apply { marginEnd = dp(14) }
            })

            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f)

                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    addView(TextView(context).apply {
                        text = "Not Playing"
                        setTextColor(Color.WHITE)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                        typeface = Typeface.DEFAULT_BOLD
                        layoutParams = LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
                    })
                    addView(createCircleIcon(android.R.drawable.ic_menu_view, Color.parseColor("#28FFFFFF"), Color.WHITE, borderColor, dp(32)))
                })

                addView(View(context), LinearLayout.LayoutParams(1, 0, 1f))

                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER
                    addView(ImageView(context).apply {
                        setImageResource(android.R.drawable.ic_media_previous)
                        setColorFilter(Color.parseColor("#B0FFFFFF"))
                        layoutParams = LinearLayout.LayoutParams(dp(22), dp(22)).apply { marginEnd = dp(24) }
                    })
                    addView(ImageView(context).apply {
                        setImageResource(android.R.drawable.ic_media_play)
                        setColorFilter(Color.WHITE)
                        layoutParams = LinearLayout.LayoutParams(dp(28), dp(28)).apply { marginEnd = dp(24) }
                    })
                    addView(ImageView(context).apply {
                        setImageResource(android.R.drawable.ic_media_next)
                        setColorFilter(Color.parseColor("#B0FFFFFF"))
                        layoutParams = LinearLayout.LayoutParams(dp(22), dp(22))
                    })
                })

                addView(View(context), LinearLayout.LayoutParams(1, 0, 1f))

                addView(View(context).apply {
                    background = roundRect(Color.parseColor("#45FFFFFF"), dp(3).toFloat(), Color.TRANSPARENT)
                    layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(4))
                })
            })
        }

    private data class DeviceState(
        val dateLabel: String,
        val carrier: String,
        val batteryPct: Int,
        val wifiOn: Boolean,
        val dataOn: Boolean,
        val btOn: Boolean,
        val airplaneOn: Boolean,
        val locationOn: Boolean,
        val rotationLocked: Boolean,
        val darkModeOn: Boolean,
        val brightnessPct: Int,
        val volumePct: Int
    )

    @SuppressLint("MissingPermission")
    private fun readDeviceState(): DeviceState {
        val dateLabel = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date())

        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        val carrier = tm?.networkOperatorName?.takeIf { it.isNotBlank() } ?: "No SIM"

        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val battery = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 0..100 } ?: 100

        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val wifiOn = try { wm?.isWifiEnabled == true } catch (_: Throwable) { false }

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val dataOn = try {
            val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        } catch (_: Throwable) { false }

        val btm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val btOn = try { btm?.adapter?.isEnabled == true } catch (_: Throwable) { false }

        val cr = context.contentResolver
        val airplane = Settings.Global.getInt(cr, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
        val locMode = Settings.Secure.getInt(cr, Settings.Secure.LOCATION_MODE, Settings.Secure.LOCATION_MODE_OFF)
        val rotLocked = Settings.System.getInt(cr, Settings.System.ACCELEROMETER_ROTATION, 1) == 0
        val nightFlags = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val darkOn = nightFlags == Configuration.UI_MODE_NIGHT_YES

        val rawBright = Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS, 128)
        val brightPct = ((rawBright / 255f) * 100).toInt().coerceIn(5, 100)

        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val curVol = am?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 7
        val maxVol = am?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
        val volPct = ((curVol.toFloat() / maxVol) * 100).toInt().coerceIn(5, 100)

        return DeviceState(
            dateLabel = dateLabel,
            carrier = carrier,
            batteryPct = battery,
            wifiOn = wifiOn,
            dataOn = dataOn,
            btOn = btOn,
            airplaneOn = airplane,
            locationOn = locMode != Settings.Secure.LOCATION_MODE_OFF,
            rotationLocked = rotLocked,
            darkModeOn = darkOn,
            brightnessPct = brightPct,
            volumePct = volPct
        )
    }

    private fun roundRect(fillColor: Int, radiusPx: Float, strokeColor: Int): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx
            setColor(fillColor)
            if (strokeColor != Color.TRANSPARENT) {
                setStroke(dp(1), strokeColor)
            }
        }

    private fun parseColorSafe(hex: String, fallbackRgb: Int): Int = try {
        Color.parseColor(hex)
    } catch (_: Throwable) {
        Color.rgb((fallbackRgb shr 16) and 0xFF, (fallbackRgb shr 8) and 0xFF, fallbackRgb and 0xFF)
    }

    private fun applyAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()
}