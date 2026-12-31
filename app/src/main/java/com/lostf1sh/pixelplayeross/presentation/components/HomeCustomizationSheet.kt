package com.lostf1sh.pixelplayeross.presentation.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lostf1sh.pixelplayeross.R
import com.lostf1sh.pixelplayeross.data.model.HomeAlbumsSort
import com.lostf1sh.pixelplayeross.data.model.HomeLayoutConfig
import com.lostf1sh.pixelplayeross.data.model.HomeRecentlyAddedSort
import com.lostf1sh.pixelplayeross.data.model.HomeSectionId
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/**
 * Bottom sheet allowing users to toggle Home sections on/off, drag to reorder them,
 * and configure sort orders and item counts for Recently Added & Recent Albums.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeCustomizationSheet(
    currentConfig: HomeLayoutConfig,
    onDismiss: () -> Unit,
    onSave: (HomeLayoutConfig) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptic = LocalHapticFeedback.current

    val orderedSections = remember(currentConfig) {
        mutableStateListOf<HomeSectionId>().apply {
            addAll(HomeSectionId.sanitizeOrder(currentConfig.orderedSections))
        }
    }
    var hiddenSections by remember(currentConfig) {
        mutableStateOf(currentConfig.hiddenSections)
    }
    var recentlyAddedSort by remember(currentConfig) {
        mutableStateOf(currentConfig.recentlyAddedSort)
    }
    var recentlyAddedLimit by remember(currentConfig) {
        mutableIntStateOf(currentConfig.recentlyAddedLimit)
    }
    var recentAlbumsSort by remember(currentConfig) {
        mutableStateOf(currentConfig.recentAlbumsSort)
    }
    var recentAlbumsLimit by remember(currentConfig) {
        mutableIntStateOf(currentConfig.recentAlbumsLimit)
    }
    var mornyeTopAlbums by remember(currentConfig) {
        mutableStateOf(currentConfig.mornyeTopAlbums)
    }
    var mornyeFeaturedMixes by remember(currentConfig) {
        mutableStateOf(currentConfig.mornyeFeaturedMixes)
    }
    var mornyeFavorites by remember(currentConfig) {
        mutableStateOf(currentConfig.mornyeFavorites)
    }

    val lazyListState = rememberLazyListState()
    val reorderableState = rememberReorderableLazyListState(lazyListState) { from, to ->
        val fromIdx = orderedSections.indexOfFirst { it.storageKey == from.key }
        val toIdx = orderedSections.indexOfFirst { it.storageKey == to.key }
        if (fromIdx != -1 && toIdx != -1 && fromIdx != toIdx) {
            orderedSections.add(toIdx, orderedSections.removeAt(fromIdx))
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_custom_sheet_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.home_custom_sheet_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = {
                        orderedSections.clear()
                        orderedSections.addAll(HomeSectionId.DEFAULT_ORDER)
                        hiddenSections = HomeSectionId.DEFAULT_HIDDEN
                        recentlyAddedSort = HomeRecentlyAddedSort.NEWEST_FIRST
                        recentlyAddedLimit = HomeLayoutConfig.DEFAULT_RECENTLY_ADDED_LIMIT
                        recentAlbumsSort = HomeAlbumsSort.RECENTLY_PLAYED
                        recentAlbumsLimit = HomeLayoutConfig.DEFAULT_RECENT_ALBUMS_LIMIT
                        mornyeTopAlbums = true
                        mornyeFeaturedMixes = false
                        mornyeFavorites = false
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = stringResource(R.string.home_custom_reset))
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                state = lazyListState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                item(key = "header_sections") {
                    Text(
                        text = stringResource(R.string.home_custom_sections_header),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }

                items(
                    items = orderedSections,
                    key = { it.storageKey }
                ) { section ->
                    ReorderableItem(reorderableState, key = section.storageKey) { isDragging ->
                        val elevation by animateDpAsState(
                            targetValue = if (isDragging) 6.dp else 0.dp,
                            label = "homeSectionDragElevation"
                        )
                        val isEnabled = section !in hiddenSections
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isDragging) {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            shadowElevation = elevation,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        hiddenSections = if (isEnabled) {
                                            hiddenSections + section
                                        } else {
                                            hiddenSections - section
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .draggableHandle(
                                            onDragStarted = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                        )
                                        .padding(6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DragHandle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(section.titleRes),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isEnabled) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = isEnabled,
                                    onCheckedChange = { checked ->
                                        hiddenSections = if (checked) {
                                            hiddenSections - section
                                        } else {
                                            hiddenSections + section
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                item(key = "section_sorting_divider") {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )
                }

                item(key = "recently_added_options") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.home_custom_recently_added_options),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HomeRecentlyAddedSort.entries.forEach { sort ->
                                FilterChip(
                                    selected = recentlyAddedSort == sort,
                                    onClick = { recentlyAddedSort = sort },
                                    label = { Text(stringResource(sort.labelRes)) }
                                )
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HomeLayoutConfig.RECENTLY_ADDED_LIMIT_OPTIONS.forEach { limit ->
                                FilterChip(
                                    selected = recentlyAddedLimit == limit,
                                    onClick = { recentlyAddedLimit = limit },
                                    label = { Text(stringResource(R.string.home_custom_items_count, limit)) }
                                )
                            }
                        }
                    }
                }

                item(key = "recent_albums_options") {
                    Column(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.home_custom_recent_albums_options),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HomeAlbumsSort.entries.forEach { sort ->
                                FilterChip(
                                    selected = recentAlbumsSort == sort,
                                    onClick = { recentAlbumsSort = sort },
                                    label = { Text(stringResource(sort.labelRes)) }
                                )
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HomeLayoutConfig.RECENT_ALBUMS_LIMIT_OPTIONS.forEach { limit ->
                                FilterChip(
                                    selected = recentAlbumsLimit == limit,
                                    onClick = { recentAlbumsLimit = limit },
                                    label = { Text(stringResource(R.string.home_custom_items_count, limit)) }
                                )
                            }
                        }
                    }
                }

                item(key = "section_stage_cards_divider") {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )
                }

                item(key = "stage_cards_options") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.home_custom_stage_cards_header),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.home_custom_stage_cards_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        @Composable
                        fun StageCardToggleRow(
                            label: String,
                            checked: Boolean,
                            onCheckedChange: (Boolean) -> Unit
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onCheckedChange(!checked) }
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = checked,
                                        onCheckedChange = onCheckedChange
                                    )
                                }
                            }
                        }

                        StageCardToggleRow(
                            label = stringResource(R.string.home_custom_section_top_albums),
                            checked = mornyeTopAlbums,
                            onCheckedChange = { mornyeTopAlbums = it }
                        )
                        StageCardToggleRow(
                            label = stringResource(R.string.home_custom_section_featured_mixes),
                            checked = mornyeFeaturedMixes,
                            onCheckedChange = { mornyeFeaturedMixes = it }
                        )
                        StageCardToggleRow(
                            label = stringResource(R.string.home_custom_section_favorites),
                            checked = mornyeFavorites,
                            onCheckedChange = { mornyeFavorites = it }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        onSave(
                            HomeLayoutConfig(
                                orderedSections = orderedSections.toList(),
                                hiddenSections = hiddenSections,
                                recentlyAddedSort = recentlyAddedSort,
                                recentlyAddedLimit = recentlyAddedLimit,
                                recentAlbumsSort = recentAlbumsSort,
                                recentAlbumsLimit = recentAlbumsLimit,
                                mornyeTopAlbums = mornyeTopAlbums,
                                mornyeFeaturedMixes = mornyeFeaturedMixes,
                                mornyeFavorites = mornyeFavorites
                            )
                        )
                    }
                ) {
                    Text(stringResource(R.string.save))
                }
            }
        }
    }
}
