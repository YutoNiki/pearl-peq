package com.blackpearl.eq.ui

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blackpearl.eq.data.AppLanguage
import com.blackpearl.eq.data.ColorPalette
import com.blackpearl.eq.data.MButtonAction
import com.blackpearl.eq.data.MButtonGesture
import com.blackpearl.eq.data.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    ui: MainUiState,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectColorPalette: (ColorPalette) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleAutoLaunchOnUsb: (Boolean) -> Unit,
    onToggleBackgroundButton: (Boolean) -> Unit,
    onSelectMButtonAction: (MButtonGesture, MButtonAction) -> Unit
) {
    val s = ui.strings
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // Appearance section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionHeader(title = s.appearanceSection)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = s.themeModeLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val modes = listOf(
                    ThemeMode.DARK to s.themeDark,
                    ThemeMode.LIGHT to s.themeLight,
                    ThemeMode.SYSTEM to s.themeSystem
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    modes.forEachIndexed { idx, (mode, label) ->
                        SegmentedButton(
                            selected = ui.themeMode == mode,
                            onClick = { onSelectThemeMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = modes.size)
                        ) {
                            Text(label, maxLines = 1)
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = s.accentLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val palettes = listOf(
                    ColorPalette.BRONZE to s.accentBronze,
                    ColorPalette.MONO to s.accentMono,
                    ColorPalette.DYNAMIC to s.accentDynamic
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    palettes.forEachIndexed { idx, (pal, label) ->
                        SegmentedButton(
                            selected = ui.colorPalette == pal,
                            onClick = { onSelectColorPalette(pal) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = palettes.size)
                        ) {
                            Text(label, maxLines = 1)
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // USB connection section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SectionHeader(title = s.usbSection)
            SettingsToggleRow(
                title = s.autoLaunchLabel,
                subtitle = s.autoLaunchDesc,
                checked = ui.autoLaunchOnUsb,
                onCheckedChange = onToggleAutoLaunchOnUsb
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            SettingsToggleRow(
                title = s.bgButtonLabel,
                subtitle = s.bgButtonDesc,
                checked = ui.backgroundButtonEnabled,
                onCheckedChange = onToggleBackgroundButton
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Hardware M-button mapping section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SectionHeader(title = s.mButtonSection)
            Spacer(modifier = Modifier.height(2.dp))
            MButtonGesture.entries.forEachIndexed { idx, gesture ->
                val currentAction = ui.mButtonConfig.actionFor(gesture)
                MButtonMappingRow(
                    gestureLabel = s.mGestureLabel(gesture),
                    currentAction = currentAction,
                    actionLabel = s.mActionLabel,
                    onSelectAction = { onSelectMButtonAction(gesture, it) }
                )
                if (idx < MButtonGesture.entries.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Language section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionHeader(title = s.languageSection)
            val langs = listOf(AppLanguage.JA to "日本語", AppLanguage.EN to "English")
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                langs.forEachIndexed { idx, (lang, label) ->
                    SegmentedButton(
                        selected = ui.language == lang,
                        onClick = { onSelectLanguage(lang) },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = langs.size)
                    ) {
                        Text(label, maxLines = 1)
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // About & Disclaimer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SectionHeader(title = s.aboutSection, value = "MIT")
            Text(
                text = s.aboutDisclaimer,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun MButtonMappingRow(
    gestureLabel: String,
    currentAction: MButtonAction,
    actionLabel: (MButtonAction) -> String,
    onSelectAction: (MButtonAction) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true }
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = gestureLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = actionLabel(currentAction),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = if (currentAction == MButtonAction.NONE) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            MButtonAction.entries.forEach { action ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = actionLabel(action),
                            fontWeight = if (action == currentAction) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (action == currentAction) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    },
                    trailingIcon = {
                        if (action == currentAction) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    onClick = {
                        expanded = false
                        onSelectAction(action)
                    }
                )
            }
        }
    }
}
