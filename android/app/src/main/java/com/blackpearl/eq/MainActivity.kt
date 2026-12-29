package com.blackpearl.eq

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackpearl.eq.ui.AppStrings
import com.blackpearl.eq.ui.AppTab
import com.blackpearl.eq.ui.DacSettingsScreen
import com.blackpearl.eq.ui.EqScreen
import com.blackpearl.eq.ui.MainUiState
import com.blackpearl.eq.ui.MainViewModel
import com.blackpearl.eq.ui.PresetsScreen
import com.blackpearl.eq.ui.ProtrudingBottomBar
import com.blackpearl.eq.ui.SettingsScreen
import com.blackpearl.eq.ui.SplashOverlay
import com.blackpearl.eq.ui.TopScreen
import com.blackpearl.eq.ui.theme.BlackPearlTheme
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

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
    val s = ui.strings
    val snackbarHostState = remember { SnackbarHostState() }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showSplash by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(1100)
        showSplash = false
    }

    LaunchedEffect(ui.snackbarMessage) {
        val msg = ui.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearSnackbar()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val dotColor = if (ui.usb.isConnected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                                Column {
                                    Text(
                                        text = "TRN Black Pearl",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    val sub = when {
                                        ui.usb.isConnected -> s.connected
                                        ui.usb.isPermissionPending -> s.waitingPermission
                                        else -> ui.usb.statusMessage ?: s.disconnected
                                    }
                                    Text(
                                        text = sub,
                                        fontSize = 10.5.sp,
                                        letterSpacing = 0.6.sp,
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
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = if (ui.isActive) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            },
            bottomBar = {
                if (ui.isActive) {
                    ProtrudingBottomBar(
                        currentTab = ui.tab,
                        strings = s,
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
                        strings = s,
                        statusMessage = ui.usb.statusMessage,
                        onRescan = { vm.rescanUsb() }
                    )
                } else {
                    AnimatedContent(
                        targetState = ui.tab,
                        transitionSpec = {
                            val forward = targetState.visualIndex >= initialState.visualIndex
                            val dir = if (forward) 1 else -1
                            (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                                slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { w -> dir * (w / 10) })
                                .togetherWith(
                                    fadeOut(tween(150, easing = FastOutSlowInEasing)) +
                                        slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { w -> -dir * (w / 12) }
                                )
                        },
                        label = "tab_transition"
                    ) { currentTab ->
                        when (currentTab) {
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
                                onSelectColorPalette = { vm.setColorPalette(it) },
                                onSelectLanguage = { vm.setLanguage(it) },
                                onToggleAutoLaunchOnUsb = { vm.setAutoLaunchOnUsb(it) },
                                onToggleBackgroundButton = { vm.setBackgroundButtonEnabled(it) },
                                onSelectMButtonAction = { g, a -> vm.setMButtonAction(g, a) }
                            )
                        }
                    }
                }
            }
        }

        if (showSaveDialog) {
            var name by remember { mutableStateOf("My EQ") }
            AlertDialog(
                onDismissRequest = { showSaveDialog = false },
                title = { Text(s.saveDialogTitle) },
                text = {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        label = { Text(s.nameFieldLabel) }
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            vm.saveCurrentAsPreset(name)
                            showSaveDialog = false
                        },
                        enabled = name.isNotBlank()
                    ) { Text(s.saveBtn) }
                },
                dismissButton = {
                    TextButton(onClick = { showSaveDialog = false }) { Text(s.cancelBtn) }
                }
            )
        }

        AnimatedVisibility(
            visible = showSplash,
            enter = fadeIn(tween(1)),
            exit = fadeOut(tween(durationMillis = 520, easing = FastOutSlowInEasing))
        ) {
            SplashOverlay()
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
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.padding(end = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Canvas(modifier = Modifier.size(width = 16.dp, height = 13.dp)) {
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
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    letterSpacing = 0.3.sp,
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
    strings: AppStrings,
    statusMessage: String?,
    onRescan: () -> Unit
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
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = strings.noDacTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = statusMessage ?: strings.noDacDesc,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Surface(
            onClick = onRescan,
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Usb, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.rescanUsb, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
