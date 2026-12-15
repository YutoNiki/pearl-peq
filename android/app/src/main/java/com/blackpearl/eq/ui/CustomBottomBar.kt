package com.blackpearl.eq.ui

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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ProtrudingBottomBar(
    currentTab: AppTab,
    onSelectTab: (AppTab) -> Unit
) {
    val barHeight = 64.dp
    val circleSize = 76.dp
    val protrusion = 16.dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .height(barHeight + protrusion),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Bar surface
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
        ) {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(barHeight),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NavSideItem(
                        icon = Icons.Default.Equalizer,
                        label = "EQ",
                        selected = currentTab == AppTab.EQ,
                        onClick = { onSelectTab(AppTab.EQ) },
                        modifier = Modifier.weight(1f)
                    )
                    NavSideItem(
                        icon = Icons.Default.Bookmark,
                        label = "プリセット",
                        selected = currentTab == AppTab.PRESETS,
                        onClick = { onSelectTab(AppTab.PRESETS) },
                        modifier = Modifier.weight(1f)
                    )
                    // Center gap for protruding Top button
                    Spacer(modifier = Modifier.width(circleSize + 6.dp))
                    NavSideItem(
                        icon = Icons.Default.Tune,
                        label = "DAC設定",
                        selected = currentTab == AppTab.DAC,
                        onClick = { onSelectTab(AppTab.DAC) },
                        modifier = Modifier.weight(1f)
                    )
                    NavSideItem(
                        icon = Icons.Default.Settings,
                        label = "設定",
                        selected = currentTab == AppTab.SETTINGS,
                        onClick = { onSelectTab(AppTab.SETTINGS) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Protruding center circular "Top" button (SMBC-style)
        val isTop = currentTab == AppTab.TOP
        Surface(
            onClick = { onSelectTab(AppTab.TOP) },
            shape = CircleShape,
            color = if (isTop) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.primaryContainer,
            shadowElevation = if (isTop) 8.dp else 4.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(circleSize)
        ) {
            val contentColor = if (isTop) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onPrimaryContainer
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Headphones,
                    contentDescription = "Top",
                    tint = contentColor,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Top",
                    color = contentColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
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
    val tint = if (selected) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.onSurfaceVariant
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
            modifier = Modifier.size(23.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
