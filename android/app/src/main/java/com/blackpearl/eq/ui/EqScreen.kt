package com.blackpearl.eq.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackpearl.eq.dsp.DefaultEq
import com.blackpearl.eq.dsp.EqBand
import com.blackpearl.eq.dsp.EqPreset
import com.blackpearl.eq.dsp.FilterType
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqScreen(
    ui: MainUiState,
    onApplyPreset: (EqPreset) -> Unit,
    onToggleEqEnabled: () -> Unit,
    onReset: () -> Unit,
    onRequestSave: () -> Unit,
    onSelectBand: (Int) -> Unit,
    onUpdateBand: (Int, (EqBand) -> EqBand, Boolean) -> Unit,
    onUpdateBandType: (Int, FilterType) -> Unit
) {
    var showDetailSheet by remember { mutableStateOf(false) }
    var presetMenuExpanded by remember { mutableStateOf(false) }
    var slidersLocked by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Preset dropdown + reset/save
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                Surface(
                    onClick = { presetMenuExpanded = true },
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bookmark,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = ui.currentPresetName(),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                DropdownMenu(
                    expanded = presetMenuExpanded,
                    onDismissRequest = { presetMenuExpanded = false }
                ) {
                    if (ui.userPresets.isNotEmpty()) {
                        Text(
                            text = "マイプリセット",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                        ui.userPresets.forEach { preset ->
                            val isSelected = ui.activePresetId == preset.id && !ui.isDirty
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = preset.name,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                trailingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                } else null,
                                onClick = {
                                    presetMenuExpanded = false
                                    onApplyPreset(preset)
                                }
                            )
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    }
                    Text(
                        text = "内蔵プリセット",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                    DefaultEq.BUILT_IN_PRESETS.forEach { preset ->
                        val isSelected = ui.activePresetId == preset.id && !ui.isDirty
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = preset.name,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            trailingIcon = if (isSelected) {
                                {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            } else null,
                            onClick = {
                                presetMenuExpanded = false
                                onApplyPreset(preset)
                            }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            Surface(
                onClick = onToggleEqEnabled,
                shape = RoundedCornerShape(999.dp),
                color = if (ui.eqEnabled) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = if (ui.eqEnabled) "EQ ON" else "EQ OFF",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (ui.eqEnabled) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
            IconButton(onClick = onReset, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Default.Refresh, contentDescription = "リセット", modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onRequestSave, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Default.Save, contentDescription = "保存", modifier = Modifier.size(20.dp))
            }
        }

        // Frequency response graph card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .alpha(if (ui.eqEnabled) 1f else 0.35f)
            ) {
                EqResponseGraph(
                    bands = ui.bands,
                    selectedBand = ui.selectedBand,
                    height = 136.dp
                )
            }
        }

        // 10-band vertical sliders card (fills remaining space so no scrolling is needed)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ゲイン",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = if (slidersLocked) "ロック中" else "周波数タップで詳細",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (slidersLocked) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(
                        onClick = { slidersLocked = !slidersLocked },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = if (slidersLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                            contentDescription = if (slidersLocked) "ロック解除" else "スライダーをロック",
                            modifier = Modifier.size(18.dp),
                            tint = if (slidersLocked) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .alpha(if (ui.eqEnabled) 1f else 0.45f),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    ui.bands.forEachIndexed { idx, band ->
                        val isSelected = idx == ui.selectedBand
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (band.type.hasGain) formatGainShort(band.gainDb) else "—",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            VerticalGainSlider(
                                value = band.gainDb,
                                enabled = band.type.hasGain && !slidersLocked,
                                onValueChange = { newGain ->
                                    onUpdateBand(idx, { it.copy(gainDb = newGain) }, false)
                                },
                                onValueChangeFinished = {
                                    onUpdateBand(idx, { it }, true)
                                },
                                onDoubleTapReset = {
                                    onUpdateBand(idx, { it.copy(gainDb = 0f) }, true)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerHigh
                                    )
                                    .clickable {
                                        onSelectBand(idx)
                                        showDetailSheet = true
                                    }
                                    .padding(vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = formatFreqShort(band.freqHz),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = band.type.shortName,
                                fontSize = 9.5.sp,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDetailSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showDetailSheet = false },
            sheetState = sheetState
        ) {
            BandDetailSheetContent(
                bands = ui.bands,
                selectedIndex = ui.selectedBand,
                onSelectBand = onSelectBand,
                onUpdateBand = onUpdateBand,
                onUpdateBandType = onUpdateBandType,
                onClose = { showDetailSheet = false }
            )
        }
    }
}

@Composable
private fun VerticalGainSlider(
    value: Float,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    onDoubleTapReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val activeColor = MaterialTheme.colorScheme.primary
    val handleOutline = MaterialTheme.colorScheme.surfaceContainerLow

    fun yToGain(y: Float, height: Float): Float {
        val ratio = (1f - (y / height).coerceIn(0f, 1f))
        val raw = -10f + 20f * ratio
        return (raw * 2f).roundToInt() / 2f
    }

    Canvas(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.4f)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onDoubleTap = { onDoubleTapReset() }
                )
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectVerticalDragGestures(
                    onDragEnd = { onValueChangeFinished() },
                    onDragCancel = { onValueChangeFinished() }
                ) { change, _ ->
                    change.consume()
                    onValueChange(yToGain(change.position.y, size.height.toFloat()))
                }
            }
    ) {
        val trackW = 11.dp.toPx()
        val trackLeft = (size.width - trackW) / 2f
        val pad = 8.dp.toPx()
        val usableH = (size.height - pad * 2).coerceAtLeast(1f)
        val radius = CornerRadius(trackW / 2f, trackW / 2f)

        // Inactive track
        drawRoundRect(
            color = trackColor,
            topLeft = Offset(trackLeft, pad),
            size = Size(trackW, usableH),
            cornerRadius = radius
        )

        // Active fill from center (0 dB) to current value
        val norm = ((value.coerceIn(-10f, 10f) + 10f) / 20f)
        val thumbY = pad + (1f - norm) * usableH
        val midY = pad + usableH / 2f
        val fillTop = minOf(midY, thumbY)
        val fillHeight = kotlin.math.abs(thumbY - midY)
        if (fillHeight > 0.5f) {
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(trackLeft, fillTop),
                size = Size(trackW, fillHeight),
                cornerRadius = radius
            )
        }

        // M3 horizontal bar thumb with cutout gap
        val handleW = 24.dp.toPx().coerceAtMost(size.width - 2.dp.toPx())
        val handleH = 4.dp.toPx()
        val gapH = 10.dp.toPx()
        drawRoundRect(
            color = handleOutline,
            topLeft = Offset((size.width - handleW) / 2f, thumbY - gapH / 2f),
            size = Size(handleW, gapH),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        drawRoundRect(
            color = activeColor,
            topLeft = Offset((size.width - handleW) / 2f, thumbY - handleH / 2f),
            size = Size(handleW, handleH),
            cornerRadius = CornerRadius(handleH / 2f, handleH / 2f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BandDetailSheetContent(
    bands: List<EqBand>,
    selectedIndex: Int,
    onSelectBand: (Int) -> Unit,
    onUpdateBand: (Int, (EqBand) -> EqBand, Boolean) -> Unit,
    onUpdateBandType: (Int, FilterType) -> Unit,
    onClose: () -> Unit
) {
    val band = bands[selectedIndex]

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "バンド ${selectedIndex + 1} の詳細",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = "閉じる")
            }
        }

        // Band selector row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            bands.forEachIndexed { idx, b ->
                FilterChip(
                    selected = idx == selectedIndex,
                    onClick = { onSelectBand(idx) },
                    label = { Text(formatFreqShort(b.freqHz)) }
                )
            }
        }

        // Filter type segmented buttons
        val types = listOf(
            FilterType.PEAKING,
            FilterType.LOW_SHELF,
            FilterType.HIGH_SHELF,
            FilterType.LOW_PASS,
            FilterType.HIGH_PASS
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            types.forEachIndexed { i, type ->
                SegmentedButton(
                    selected = band.type == type,
                    onClick = { onUpdateBandType(selectedIndex, type) },
                    shape = SegmentedButtonDefaults.itemShape(index = i, count = types.size)
                ) {
                    Text(type.shortName, maxLines = 1)
                }
            }
        }

        // Frequency (log scale 20..20000 Hz)
        val freqPos = (log10(band.freqHz.coerceIn(20, 20000) / 20.0) / 3.0).toFloat()
        ParamSliderRow(
            label = "周波数",
            valueText = "${formatFreqShort(band.freqHz)} Hz",
            sliderPosition = freqPos,
            enabled = true,
            onSliderChange = { pos ->
                val raw = 20.0 * 1000.0.pow(pos.toDouble())
                val rounded = if (raw < 1000.0) raw.roundToInt() else (raw / 10.0).roundToInt() * 10
                onUpdateBand(selectedIndex, { it.copy(freqHz = rounded.coerceIn(20, 20000)) }, false)
            },
            onSliderFinished = { onUpdateBand(selectedIndex, { it }, true) },
            onStep = { dir ->
                val next = (band.freqHz * 2.0.pow(dir / 12.0)).roundToInt().coerceIn(20, 20000)
                onUpdateBand(selectedIndex, { it.copy(freqHz = next) }, true)
            }
        )

        // Q (log scale 0.10..10.00)
        val qPos = (log10(band.q.coerceIn(0.1f, 10f) / 0.1) / 2.0).toFloat()
        ParamSliderRow(
            label = "Q",
            valueText = "%.2f".format(band.q),
            sliderPosition = qPos,
            enabled = true,
            onSliderChange = { pos ->
                val raw = 0.1 * 100.0.pow(pos.toDouble())
                val rounded = ((raw * 100.0).roundToInt() / 100.0).toFloat().coerceIn(0.1f, 10f)
                onUpdateBand(selectedIndex, { it.copy(q = rounded) }, false)
            },
            onSliderFinished = { onUpdateBand(selectedIndex, { it }, true) },
            onStep = { dir ->
                val next = (((band.q + dir * 0.05f) * 100f).roundToInt() / 100f).coerceIn(0.1f, 10f)
                onUpdateBand(selectedIndex, { it.copy(q = next) }, true)
            }
        )

        // Gain (-10.0..+10.0 dB)
        val gainPos = ((band.gainDb.coerceIn(-10f, 10f) + 10f) / 20f)
        ParamSliderRow(
            label = "ゲイン",
            valueText = "${formatGainShort(band.gainDb)} dB",
            sliderPosition = gainPos,
            enabled = band.type.hasGain,
            onSliderChange = { pos ->
                val rounded = ((-10f + 20f * pos) * 10f).roundToInt() / 10f
                onUpdateBand(selectedIndex, { it.copy(gainDb = rounded.coerceIn(-10f, 10f)) }, false)
            },
            onSliderFinished = { onUpdateBand(selectedIndex, { it }, true) },
            onStep = { dir ->
                val next = (((band.gainDb + dir * 0.5f) * 10f).roundToInt() / 10f).coerceIn(-10f, 10f)
                onUpdateBand(selectedIndex, { it.copy(gainDb = next) }, true)
            }
        )
    }
}

@Composable
private fun ParamSliderRow(
    label: String,
    valueText: String,
    sliderPosition: Float,
    enabled: Boolean,
    onSliderChange: (Float) -> Unit,
    onSliderFinished: () -> Unit,
    onStep: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.38f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(44.dp)
        )
        StepperButton("−", enabled) { onStep(-1) }
        Slider(
            value = sliderPosition.coerceIn(0f, 1f),
            onValueChange = onSliderChange,
            onValueChangeFinished = onSliderFinished,
            enabled = enabled,
            modifier = Modifier.weight(1f)
        )
        StepperButton("+", enabled) { onStep(1) }
        Text(
            text = valueText,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.End,
            modifier = Modifier.width(68.dp),
            maxLines = 1
        )
    }
}

@Composable
fun StepperButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.size(32.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text = text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        }
    }
}
