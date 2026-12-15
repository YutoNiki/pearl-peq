package com.blackpearl.eq

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.sin
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.blackpearl.eq.ui.AppTab
import com.blackpearl.eq.ui.DacSettingsScreen
import com.blackpearl.eq.ui.EqScreen
import com.blackpearl.eq.ui.MainUiState
import com.blackpearl.eq.ui.MainViewModel
import com.blackpearl.eq.ui.PresetsScreen
import com.blackpearl.eq.ui.ProtrudingBottomBar
import com.blackpearl.eq.ui.SettingsScreen
import com.blackpearl.eq.ui.TopScreen
import com.blackpearl.eq.ui.theme.BlackPearlTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val ui by viewModel.ui.collectAsState()
            BlackPearlTheme(
                themeMode = ui.themeMode,
                colorPalette = ui.colorPalette
            ) {
                BlackPearlApp(
                    ui = ui,
                    vm = viewModel,
                    onOpenNotificationSettings = {
                        runCatching {
                            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        }
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissionsAndMedia()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        viewModel.rescanUsb()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BlackPearlApp(
    ui: MainUiState,
    vm: MainViewModel,
    onOpenNotificationSettings: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showSplash by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(1500)
        showSplash = false
    }

    LaunchedEffect(ui.snackbarMessage) {
        val msg = ui.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearSnackbar()
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val dotColor = when {
                            ui.usb.isConnected -> Color(0xFF3DDC84)
                            ui.demoMode -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.outline
                        }
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Column {
                            Text(
                                text = "TRN Black Pearl",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            val sub = when {
                                ui.usb.isConnected -> "接続中"
                                ui.demoMode -> "デモモード（未接続）"
                                ui.usb.isPermissionPending -> "USB権限を待機中…"
                                else -> ui.usb.statusMessage ?: "未接続"
                            }
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    AnimatedVisibility(
                        visible = ui.audio.isPlaying || ui.nowPlaying.isPlaying,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        NowPlayingPill(formatLabel = ui.audio.formatLabel)
                    }
                    IconButton(
                        onClick = {
                            if (ui.isActive) vm.disconnectDevice() else vm.rescanUsb()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.PowerSettingsNew,
                            contentDescription = if (ui.isActive) "接続を解除" else "USB再検索",
                            tint = if (ui.isActive) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        },
        bottomBar = {
            if (ui.isActive) {
                ProtrudingBottomBar(
                    currentTab = ui.tab,
                    onSelectTab = { vm.selectTab(it) }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!ui.isActive) {
                DisconnectedView(
                    statusMessage = ui.usb.statusMessage,
                    onRescan = { vm.rescanUsb() },
                    onStartDemo = { vm.toggleDemoMode() }
                )
            } else {
                when (ui.tab) {
                    AppTab.TOP -> TopScreen(
                        ui = ui,
                        onPlayPause = { vm.playPause() },
                        onSkipPrevious = { vm.skipToPrevious() },
                        onSkipNext = { vm.skipToNext() },
                        onSeekTo = { vm.seekTo(it) },
                        onOpenNotificationSettings = onOpenNotificationSettings,
                        onOpenEq = { vm.selectTab(AppTab.EQ) },
                        onOpenDac = { vm.selectTab(AppTab.DAC) },
                        onToggleEqEnabled = { vm.toggleEqEnabled() }
                    )
                    AppTab.EQ -> EqScreen(
                        ui = ui,
                        onApplyPreset = { vm.applyPreset(it) },
                        onToggleEqEnabled = { vm.toggleEqEnabled() },
                        onReset = { vm.resetEq() },
                        onRequestSave = { showSaveDialog = true },
                        onSelectBand = { vm.selectBand(it) },
                        onUpdateBand = { idx, tr, imm -> vm.updateBand(idx, tr, imm) },
                        onUpdateBandType = { idx, type -> vm.updateBandType(idx, type) }
                    )
                    AppTab.DAC -> DacSettingsScreen(
                        ui = ui,
                        onSelectFilter = { vm.setDacFilter(it) },
                        onSelectWorkMode = { vm.setWorkMode(it) },
                        onSelectGainMode = { vm.setGainMode(it) },
                        onBalanceChange = { b, imm -> vm.setBalance(b, imm) }
                    )
                    AppTab.PRESETS -> PresetsScreen(
                        ui = ui,
                        onApplyPreset = { vm.applyPreset(it) },
                        onRequestSave = { showSaveDialog = true },
                        onRenamePreset = { id, name -> vm.renamePreset(id, name) },
                        onDeletePreset = { vm.deletePreset(it) }
                    )
                    AppTab.SETTINGS -> SettingsScreen(
                        ui = ui,
                        onSelectThemeMode = { vm.setThemeMode(it) },
                        onSelectColorPalette = { vm.setColorPalette(it) }
                    )
                }
            }
        }
    }

    if (showSaveDialog) {
        var name by remember { mutableStateOf("My EQ") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("プリセットとして保存") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    label = { Text("プリセット名") }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.saveCurrentAsPreset(name)
                        showSaveDialog = false
                    },
                    enabled = name.isNotBlank()
                ) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("キャンセル") }
            }
        )
    }

    AnimatedVisibility(
        visible = showSplash,
        enter = fadeIn(tween(1)),
        exit = fadeOut(tween(400))
    ) {
        SplashOverlay()
    }
    }
}

@Composable
private fun SplashOverlay() {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1450, easing = FastOutSlowInEasing)
        )
    }
    val p = progress.value

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        // Concentric expanding ripples
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = size.minDimension * 0.62f
            val baseRadius = 38.dp.toPx()

            val rippleStarts = floatArrayOf(0.0f, 0.22f, 0.44f)
            for (start in rippleStarts) {
                val local = ((p - start) / (1f - start)).coerceIn(0f, 1f)
                if (local > 0f && local < 1f) {
                    val eased = 1f - (1f - local) * (1f - local)
                    val radius = baseRadius + (maxRadius - baseRadius) * eased
                    val alpha = (1f - local) * (1f - local) * 0.55f
                    val strokeW = (2.6f - 1.6f * local).dp.toPx()
                    drawCircle(
                        color = Color.White.copy(alpha = alpha),
                        radius = radius,
                        center = center,
                        style = Stroke(width = strokeW)
                    )
                }
            }
        }

        // Center logo (3-bar EQ mark matching app icon)
        val logoScale = 0.86f + 0.14f * (p * 2.5f).coerceAtMost(1f)
        val logoAlpha = (p * 4f).coerceIn(0f, 1f)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer(
                scaleX = logoScale,
                scaleY = logoScale,
                alpha = logoAlpha
            )
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF141418)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(38.dp)) {
                    val barW = size.width * 0.20f
                    val gap = size.width * 0.20f
                    val heights = floatArrayOf(0.56f, 0.92f, 0.44f)
                    val totalW = barW * 3 + gap * 2
                    val startX = (size.width - totalW) / 2f
                    for (i in 0..2) {
                        val h = size.height * heights[i]
                        val x = startX + i * (barW + gap)
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(x, size.height - h),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Black Pearl",
                color = Color.White.copy(alpha = 0.9f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.5.sp
            )
        }
    }
}

@Composable
private fun NowPlayingPill(formatLabel: String?) {
    val barColor = MaterialTheme.colorScheme.primary
    val transition = rememberInfiniteTransition(label = "now_playing_bars")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bar_phase"
    )

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.padding(end = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Canvas(modifier = Modifier.size(width = 16.dp, height = 14.dp)) {
                val barCount = 4
                val gap = 2.dp.toPx()
                val barW = (size.width - gap * (barCount - 1)) / barCount
                val multipliers = floatArrayOf(1.0f, 1.4f, 0.85f, 1.25f)
                val offsets = floatArrayOf(0.0f, 1.5f, 3.1f, 4.6f)
                for (i in 0 until barCount) {
                    val wave = (sin(phase * multipliers[i] + offsets[i]) + 1f) * 0.5f
                    val h = size.height * (0.24f + 0.76f * wave)
                    val x = i * (barW + gap)
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x, size.height - h),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }
            if (formatLabel != null) {
                Text(
                    text = formatLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun DisconnectedView(
    statusMessage: String?,
    onRescan: () -> Unit,
    onStartDemo: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Usb,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "DACが接続されていません",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = statusMessage ?: "TRN Black Pearl を USB-C で接続すると自動で認識します。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = onRescan) {
            Icon(Icons.Default.Usb, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("USBデバイスを再検索")
        }
        Spacer(modifier = Modifier.height(10.dp))
        FilledTonalButton(onClick = onStartDemo) {
            Text("未接続のままUIを試す（デモモード）")
        }
    }
}
