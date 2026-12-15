package com.blackpearl.eq.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.blackpearl.eq.data.AppLanguage
import com.blackpearl.eq.data.ColorPalette
import com.blackpearl.eq.data.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    ui: MainUiState,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectColorPalette: (ColorPalette) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit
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
