package dev.midnit.centa.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.midnit.centa.ipc.CentaPrefsBridge
import dev.midnit.centa.ipc.CentaStatusReceiver
import dev.midnit.centa.model.CentaConfig
import dev.midnit.centa.model.PresetType
import dev.midnit.centa.ui.theme.LocalCentaPalette

@Composable
fun CentaHomeScreen() {
    val palette = LocalCentaPalette.current
    val context = LocalContext.current

    var config by remember { mutableStateOf(CentaPrefsBridge.loadConfig(context)) }
    val liveReport by CentaStatusReceiver.latestReport.collectAsState()
    val diagnostics = liveReport ?: remember { CentaPrefsBridge.loadDiagnostics(context) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var selectedNavIndex by remember { mutableIntStateOf(0) }
    var showDiagnostics by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        CentaPrefsBridge.requestSystemUiStatus(context)
    }

    fun applyConfig(updated: CentaConfig) {
        config = updated
        CentaPrefsBridge.saveConfig(context, updated)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!raw.isNullOrBlank()) {
                    val imported = CentaConfig.fromJson(raw)
                    applyConfig(imported)
                    Toast.makeText(context, "Imported theme: ${imported.themeName}", Toast.LENGTH_SHORT).show()
                }
            } catch (t: Throwable) {
                Toast.makeText(context, "Import failed: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    if (showDiagnostics) {
        DiagnosticsDialog(
            report = diagnostics,
            onRefresh = { CentaPrefsBridge.requestSystemUiStatus(context) },
            onDismiss = { showDiagnostics = false }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .padding(bottom = 84.dp)
        ) {
            Text(
                text = "Hello, midnit",
                color = palette.primaryInk,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "What do you want to change today?",
                color = palette.mutedText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .background(palette.card, RoundedCornerShape(16.dp))
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = palette.mutedText,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search settings, quick options",
                                color = palette.mutedText,
                                fontSize = 13.sp
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(color = palette.primaryInk, fontSize = 13.sp),
                            cursorBrush = SolidColor(palette.primaryInk),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.primaryInk)
                        .clickable { showDiagnostics = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Quick Options",
                        tint = palette.inverseInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PresetType.entries.forEach { preset ->
                    val selected = config.preset == preset
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(palette.card)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) palette.primaryInk else palette.cardBorder,
                                shape = RoundedCornerShape(13.dp)
                            )
                            .clickable { applyConfig(config.copy(preset = preset)) }
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(13.dp)
                                .clip(CircleShape)
                                .background(if (selected) palette.primaryInk else palette.ringTrack)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = preset.displayName,
                            color = if (selected) palette.primaryInk else palette.mutedText,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.card, RoundedCornerShape(22.dp))
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(22.dp))
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (diagnostics.safeModeTripped) {
                                "Safe Mode (Stock)"
                            } else if (diagnostics.moduleHooked) {
                                "Module Active"
                            } else {
                                "Awaiting LSPosed"
                            },
                            color = palette.mutedText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (diagnostics.oneUiVersionCode > 0) {
                                diagnostics.oneUiVersionName
                            } else {
                                "One UI 8+"
                            },
                            color = palette.primaryInk,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.surfaceSubtle)
                                .clickable { applyConfig(config.copy(enabled = !config.enabled)) }
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (config.enabled) "Enabled" else "Disabled",
                                color = palette.primaryInk,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(if (config.enabled) palette.primaryInk else palette.mutedText),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (config.enabled) Icons.Rounded.Check else Icons.Rounded.Close,
                                    contentDescription = null,
                                    tint = palette.inverseInk,
                                    modifier = Modifier.size(10.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .background(palette.card, RoundedCornerShape(18.dp))
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(18.dp))
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = palette.primaryInk,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        BasicTextField(
                            value = config.themeName,
                            onValueChange = { applyConfig(config.copy(themeName = it)) },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = palette.primaryInk,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(palette.primaryInk),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(palette.card, RoundedCornerShape(22.dp))
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(22.dp))
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FileUpload,
                        contentDescription = null,
                        tint = palette.primaryInk,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Import Theme",
                        color = palette.primaryInk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "JSON preset or wallpaper",
                        color = palette.mutedText,
                        fontSize = 10.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .background(palette.surfaceSubtle, RoundedCornerShape(12.dp))
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = config.preset.displayName.uppercase(),
                            color = palette.mutedText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(palette.primaryInk)
                            .clickable { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Import",
                            color = palette.inverseInk,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .background(palette.primaryInk, RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (config.liquidGlassEnabled) "AGSL" else "4",
                        color = palette.inverseInk,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(palette.card, RoundedCornerShape(16.dp))
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(16.dp))
                        .padding(4.dp)
                ) {
                    listOf("Colors", "Liquid Glass").forEachIndexed { idx, label ->
                        val active = selectedTabIndex == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) palette.surfaceSubtle else Color.Transparent)
                                .clickable {
                                    selectedTabIndex = idx
                                    applyConfig(config.copy(liquidGlassEnabled = idx == 1))
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (active) palette.primaryInk else palette.mutedText,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val blurPct = (config.blurStrength * 100).toInt()
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(154.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.card)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(22.dp))
                        .clickable {
                            val next = if (config.blurStrength >= 0.95f) 0.25f else (config.blurStrength + 0.25f).coerceAtMost(1f)
                            applyConfig(config.copy(blurStrength = next))
                        }
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${blurPct}%",
                            color = palette.primaryInk,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Backdrop Blur Strength",
                            color = palette.mutedText,
                            fontSize = 11.sp
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        val barHeights = listOf(0.45f, 0.9f, 0.35f, 0.8f, 0.55f, 0.95f, 0.4f, 0.7f)
                        barHeights.forEachIndexed { i, h ->
                            val activeBar = (i.toFloat() / barHeights.size) <= config.blurStrength
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .fillMaxHeight(h)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (activeBar) palette.primaryInk else palette.ringTrack)
                            )
                        }
                    }
                }

                val animatedSweep by animateFloatAsState(
                    targetValue = config.backgroundOpacity * 360f,
                    animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
                    label = "opacityRing"
                )
                val opacityPct = (config.backgroundOpacity * 100).toInt()

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(154.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.card)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(22.dp))
                        .clickable {
                            val next = if (config.backgroundOpacity >= 0.96f) 0.40f else (config.backgroundOpacity + 0.15f).coerceAtMost(1f)
                            applyConfig(config.copy(backgroundOpacity = next))
                        }
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(104.dp)) {
                        val strokePx = 10.dp.toPx()
                        val inset = strokePx / 2f
                        val arcSize = Size(size.width - strokePx, size.height - strokePx)
                        drawArc(
                            color = palette.ringTrack,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = palette.primaryInk,
                            startAngle = -90f,
                            sweepAngle = animatedSweep,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(palette.primaryInk),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Opacity,
                                contentDescription = null,
                                tint = palette.inverseInk,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${opacityPct}%",
                            color = palette.primaryInk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Opacity",
                            color = palette.mutedText,
                            fontSize = 9.sp
                        )
                    }
                }
            }
        }

        val navItems = listOf(
            Pair("Home", Icons.Outlined.Home),
            Pair("Search", Icons.Outlined.Search),
            Pair("Customize", Icons.Outlined.Tune),
            Pair("Animations", Icons.Outlined.AutoAwesome),
            Pair("About", Icons.Outlined.PersonOutline)
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .fillMaxWidth()
                .height(62.dp)
                .background(palette.card, RoundedCornerShape(24.dp))
                .border(1.dp, palette.cardBorder, RoundedCornerShape(24.dp))
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            navItems.forEachIndexed { idx, (label, icon) ->
                val active = selectedNavIndex == idx
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            selectedNavIndex = idx
                            if (idx == 4) showDiagnostics = true
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (active) palette.primaryInk else palette.mutedText,
                        modifier = Modifier.size(21.dp)
                    )
                    if (active) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (idx == 4) "Centa by midnit" else label,
                            color = palette.primaryInk,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}