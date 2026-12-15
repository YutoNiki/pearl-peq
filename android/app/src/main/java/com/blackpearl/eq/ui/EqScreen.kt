package com.blackpearl.eq.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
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
    val s = ui.strings
    var showDetailSheet by remember { mutableStateOf(false) }
    var presetMenuExpanded by remember { mutableStateOf(false) }
    var slidersLocked by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Minimal top control strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box {
                Surface(
                    onClick = { presetMenuExpanded = true },
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = ui.currentPresetName(),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                DropdownMenu(
                    expanded = presetMenuExpanded,
                    onDismissRequest = { presetMenuExpanded = false }
                ) {
                    if (ui.userPresets.isNotEmpty()) {
                        Text(
                            text = s.myPresets,
                            fontSize = 10.sp,
                            letterSpacing = 1.2.sp,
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
                                    { Icon(Icons.Default.Check, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary) }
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
                        text = s.builtInPresets,
                        fontSize = 10.sp,
                        letterSpacing = 1.2.sp,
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
                                { Icon(Icons.Default.Check, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary) }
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
                shape = RoundedCornerShape(4.dp),
                color = if (ui.eqEnabled) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                border = BorderStroke(
                    1.dp,
                    if (ui.eqEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.outline
                )
            ) {
                Text(
                    text = if (ui.eqEnabled) "ON" else "BYPASS",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.5.sp,
                    letterSpacing = 0.8.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (ui.eqEnabled) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
            IconButton(onClick = onReset, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onRequestSave, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Borderless full-width OLED analyzer graph
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.surfaceContainerLow,
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 6.dp)
                .alpha(if (ui.eqEnabled) 1f else 0.3f)
        ) {
            EqResponseGraph(
                bands = ui.bands,
                selectedBand = ui.selectedBand,
                height = 142.dp
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // 10-band Precision Console Faders
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "10-BAND PARAMETRIC",
                    fontSize = 10.sp,
                    letterSpacing = 1.4.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = if (slidersLocked) s.locked else s.tapFreqDetail,
                    fontSize = 10.5.sp,
                    color = if (slidersLocked) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(
                    onClick = { slidersLocked = !slidersLocked },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = if (slidersLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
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
                    .alpha(if (ui.eqEnabled) 1f else 0.35f),
                horizontalArrangement = Arrangement.spacedBy(1.dp)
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
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        ConsoleFaderSlider(
                            value = band.gainDb,
                            selected = isSelected,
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
                                .fillMaxWidth(0.92f)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else Color.Transparent
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                    else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(4.dp)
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
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = band.type.shortName,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.5.sp,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                        )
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
                strings = s,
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
private fun ConsoleFaderSlider(
    value: Float,
    selected: Boolean,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    onDoubleTapReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val slotColor = MaterialTheme.colorScheme.outline
    val activeColor = MaterialTheme.colorScheme.primary
    val capTop = MaterialTheme.colorScheme.surfaceContainerHighest
    val capBottom = MaterialTheme.colorScheme.surfaceContainerLow
    val capBorder = if (selected) activeColor.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline
    val ledColor = MaterialTheme.colorScheme.onPrimaryContainer

    fun yToGain(y: Float, height: Float): Float {
        val ratio = (1f - (y / height).coerceIn(0f, 1f))
        val raw = -10f + 20f * ratio
        return (raw * 2f).roundToInt() / 2f
    }

    Canvas(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.35f)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(onDoubleTap = { onDoubleTapReset() })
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
        val pad = 10.dp.toPx()
        val usableH = (size.height - pad * 2).coerceAtLeast(1f)
        val cx = size.width / 2f
        val midY = pad + usableH / 2f
        val norm = ((value.coerceIn(-10f, 10f) + 10f) / 20f)
        val thumbY = pad + (1f - norm) * usableH

        // Recessed hairline slot
        drawLine(slotColor, Offset(cx, pad), Offset(cx, pad + usableH), strokeWidth = 2.dp.toPx())
        // Center-zero detent tick
        drawLine(slotColor, Offset(cx - 5.dp.toPx(), midY), Offset(cx + 5.dp.toPx(), midY), strokeWidth = 1.dp.toPx())
        // Active line from center to thumb
        drawLine(activeColor, Offset(cx, midY), Offset(cx, thumbY), strokeWidth = 2.dp.toPx())
        // Machined rectangular console fader cap
        val capW = 22.dp.toPx().coerceAtMost(size.width - 2.dp.toPx())
        val capH = 13.dp.toPx()
        val capLeft = cx - capW / 2f
        val capTopY = thumbY - capH / 2f
        val r = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(capTop, capBottom), startY = capTopY, endY = capTopY + capH),
            topLeft = Offset(capLeft, capTopY),
            size = Size(capW, capH),
            cornerRadius = r
        )
        drawRoundRect(
            color = capBorder,
            topLeft = Offset(capLeft, capTopY),
            size = Size(capW, capH),
            cornerRadius = r,
            style = Stroke(width = 1.dp.toPx())
        )
        drawLine(
            color = ledColor,
            start = Offset(capLeft + 4.dp.toPx(), thumbY),
            end = Offset(capLeft + capW - 4.dp.toPx(), thumbY),
            strokeWidth = 1.5.dp.toPx()
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BandDetailSheetContent(
    strings: AppStrings,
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
                text = strings.bandParams(selectedIndex + 1),
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.titleSmall,
                letterSpacing = 1.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = null)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            bands.forEachIndexed { idx, b ->
                val sel = idx == selectedIndex
                Surface(
                    onClick = { onSelectBand(idx) },
                    shape = RoundedCornerShape(5.dp),
                    color = if (sel) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    border = BorderStroke(
                        1.dp,
                        if (sel) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Text(
                        text = formatFreqShort(b.freqHz),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (sel) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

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
                    Text(type.shortName, fontFamily = FontFamily.Monospace, maxLines = 1)
                }
            }
        }

        val freqPos = (log10(band.freqHz.coerceIn(20, 20000) / 20.0) / 3.0).toFloat()
        ParamSliderRow(
            label = strings.freqLabel,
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

        val gainPos = ((band.gainDb.coerceIn(-10f, 10f) + 10f) / 20f)
        ParamSliderRow(
            label = "Gain",
            valueText = "${formatGainShort(band.gainDb)} dB",
            sliderPosition = gainPos,
            enabled = band.type.hasGain,
            bidirectional = true,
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
    bidirectional: Boolean = false,
    onSliderChange: (Float) -> Unit,
    onSliderFinished: () -> Unit,
    onStep: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.35f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(46.dp)
        )
        StepperButton("−", enabled) { onStep(-1) }
        HairlineSlider(
            value = sliderPosition.coerceIn(0f, 1f),
            enabled = enabled,
            bidirectional = bidirectional,
            onValueChange = onSliderChange,
            onValueChangeFinished = onSliderFinished,
            modifier = Modifier
                .weight(1f)
                .height(30.dp)
        )
        StepperButton("+", enabled) { onStep(1) }
        Text(
            text = valueText,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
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
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.size(30.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text = text, fontSize = 15.sp)
        }
    }
}
