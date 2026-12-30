package com.lormusic.app.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState

@Composable
fun TabletSideNavRail(
    tabOrder: List<LorTab>,
    selected: LorTab,
    onSelect: (LorTab) -> Unit,
    isSearchActive: Boolean,
    onToggleSearch: () -> Unit,
    hazeState: HazeState?,
    enableBlur: Boolean,
    useLiquidGlass: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val colors = MaterialTheme.colorScheme
    val newsTabEnabled = remember(context) { newsTabPreference(context) }.value
    val visibleTabs = remember(tabOrder, newsTabEnabled) {
        val base = tabOrder.ifEmpty { LorTab.entries.toList() }
        base.filter { it != LorTab.NEWS || newsTabEnabled }
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(64.dp)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(Modifier.height(4.dp))

        // Floating vertical Liquid Glass tab pill (matches Photo 5 + 1.10.x redesign)
        Column(
            modifier = Modifier
                .width(56.dp)
                .liquidGlassBubble(RoundedCornerShape(28.dp), hazeState, enableBlur, useLiquidGlass)
                .padding(vertical = 6.dp, horizontal = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            visibleTabs.forEach { tab ->
                val isSelected = selected == tab && !isSearchActive
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .then(
                            if (isSelected) {
                                Modifier
                                    .background(colors.primaryContainer.copy(alpha = 0.85f), CircleShape)
                                    .border(1.dp, colors.primary.copy(alpha = 0.32f), CircleShape)
                            } else Modifier
                        )
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            onSelect(tab)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = tab.filled,
                        contentDescription = null,
                        tint = if (isSelected) colors.onPrimaryContainer else colors.onSurface.copy(alpha = 0.72f),
                        modifier = Modifier.size(23.dp)
                    )
                }
            }
        }

        // Separate circular Search bubble at the bottom
        Box(
            modifier = Modifier
                .size(52.dp)
                .liquidGlassBubble(CircleShape, hazeState, enableBlur, useLiquidGlass)
                .clip(CircleShape)
                .then(
                    if (isSearchActive) {
                        Modifier.background(colors.primaryContainer.copy(alpha = 0.85f), CircleShape)
                    } else Modifier
                )
                .clickable {
                    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                    onToggleSearch()
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = if (isSearchActive) colors.onPrimaryContainer else colors.onSurface,
                modifier = Modifier.size(23.dp)
            )
        }
    }
}
