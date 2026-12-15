package com.blackpearl.eq.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ProtrudingBottomBar(
    currentTab: AppTab,
    strings: AppStrings,
    onSelectTab: (AppTab) -> Unit
) {
    val barHeight = 62.dp
    val circleSize = 68.dp
    val protrusion = 14.dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .height(barHeight + protrusion),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
        ) {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(barHeight),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NavSideItem(
                        icon = Icons.Default.Equalizer,
                        label = strings.tabEq,
                        selected = currentTab == AppTab.EQ,
                        onClick = { onSelectTab(AppTab.EQ) },
                        modifier = Modifier.weight(1f)
                    )
                    NavSideItem(
                        icon = Icons.Default.Bookmark,
                        label = strings.tabPresets,
                        selected = currentTab == AppTab.PRESETS,
                        onClick = { onSelectTab(AppTab.PRESETS) },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(circleSize + 10.dp))
                    NavSideItem(
                        icon = Icons.Default.Tune,
                        label = strings.tabDac,
                        selected = currentTab == AppTab.DAC,
                        onClick = { onSelectTab(AppTab.DAC) },
                        modifier = Modifier.weight(1f)
                    )
                    NavSideItem(
                        icon = Icons.Default.Settings,
                        label = strings.tabSettings,
                        selected = currentTab == AppTab.SETTINGS,
                        onClick = { onSelectTab(AppTab.SETTINGS) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Obsidian Medallion Center Button (headphones icon only)
        val isTop = currentTab == AppTab.TOP
        val borderColor = if (isTop) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
        else MaterialTheme.colorScheme.outline
        Surface(
            onClick = { onSelectTab(AppTab.TOP) },
            shape = CircleShape,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = if (isTop) 10.dp else 6.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(circleSize)
        ) {
            Box(
                modifier = Modifier.background(
                    Brush.radialGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                            MaterialTheme.colorScheme.background
                        )
                    )
                ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Headphones,
                    contentDescription = "Top",
                    tint = if (isTop) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}

@Composable
private fun NavSideItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
    Column(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 9.5.sp,
            letterSpacing = 0.4.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
