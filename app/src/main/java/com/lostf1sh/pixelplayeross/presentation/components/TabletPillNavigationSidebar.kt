package com.lostf1sh.pixelplayeross.presentation.components

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.lostf1sh.pixelplayeross.BottomNavItem
import com.lostf1sh.pixelplayeross.R
import com.lostf1sh.pixelplayeross.data.model.AppTabId
import com.lostf1sh.pixelplayeross.data.preferences.SidebarShortcutKeys
import com.lostf1sh.pixelplayeross.presentation.navigation.Screen
import com.lostf1sh.pixelplayeross.presentation.navigation.navigateSafely
import com.lostf1sh.pixelplayeross.presentation.navigation.navigateToTopLevelSafely
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val CollapsedSidebarWidth = 64.dp
private val SidebarPillCornerRadius = 30.dp
private val SidebarItemHeight = 46.dp
private val SidebarItemCornerRadius = 22.dp

private data class TabletSidebarEntry(
    val id: String,
    val route: String,
    val displayLabel: String,
    val iconResId: Int? = null,
    val selectedIconResId: Int? = null,
    val iconVector: ImageVector? = null,
    val isTopLevelTab: Boolean = false,
    val onClick: () -> Unit
)

/**
 * Compact displayed label helper so verbose titles don't bloat expanded sidebar width
 * while keeping the underlying feature and destination untouched.
 */
@Composable
private fun compactSidebarLabel(rawLabel: String, route: String): String {
    return when {
        route == Screen.Stats.route -> "Stats"
        rawLabel.equals("Listening Stats", ignoreCase = true) -> "Stats"
        else -> rawLabel
    }
}

/**
 * Computes a tight, content-aware expanded width from the actual displayed labels.
 */
@Composable
private fun rememberContentAwareExpandedWidth(labels: List<String>): Dp {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val labelStyle = MaterialTheme.typography.labelLarge.copy(
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold
    )
    return remember(labels, labelStyle, density) {
        val maxTextWidthPx = labels.maxOfOrNull { label ->
            textMeasurer.measure(text = label, style = labelStyle, maxLines = 1).size.width
        } ?: 0
        val textDp = with(density) { maxTextWidthPx.toDp() }
        // Outer padding (16dp) + item horizontal padding (24dp) + icon (22dp) + gap (12dp) + breathing room (16dp)
        (textDp + 90.dp).coerceIn(156.dp, 204.dp)
    }
}

@Composable
private fun rememberSidebarSections(
    navController: NavHostController,
    pinnedNavItems: ImmutableList<BottomNavItem>,
    unpinnedTabs: List<AppTabId>,
    enabledShortcuts: Set<String>,
    currentRoute: String?,
    onSearchIconDoubleTap: () -> Unit,
    onItemActivated: (() -> Unit)? = null
): Triple<List<TabletSidebarEntry>, List<TabletSidebarEntry>, TabletSidebarEntry> {
    val latestCurrentRoute by rememberUpdatedState(currentRoute)
    val latestOnSearchDoubleTap by rememberUpdatedState(onSearchIconDoubleTap)
    val latestOnItemActivated by rememberUpdatedState(onItemActivated)
    val scope = rememberCoroutineScope()
    var lastSearchTapTimestamp by remember { mutableLongStateOf(0L) }

    val primaryItems = pinnedNavItems.map { item ->
        val rawLabel = stringResource(item.labelResId)
        val route = item.screen.route
        TabletSidebarEntry(
            id = "tab_$route",
            route = route,
            displayLabel = compactSidebarLabel(rawLabel, route),
            iconResId = item.iconResId,
            selectedIconResId = item.selectedIconResId,
            isTopLevelTab = true,
            onClick = {
                val isSearchTab = route == Screen.Search.route
                val isAlreadySelected = latestCurrentRoute == route
                if (isSearchTab) {
                    val now = SystemClock.elapsedRealtime()
                    val isDoubleTap = now - lastSearchTapTimestamp <= 350L
                    lastSearchTapTimestamp = now
                    if (!isAlreadySelected) {
                        navController.navigateToTopLevelSafely(route)
                    }
                    if (isDoubleTap) {
                        lastSearchTapTimestamp = 0L
                        if (isAlreadySelected) {
                            latestOnSearchDoubleTap()
                        } else {
                            scope.launch {
                                delay(160L)
                                latestOnSearchDoubleTap()
                            }
                        }
                    }
                } else if (!isAlreadySelected) {
                    lastSearchTapTimestamp = 0L
                    navController.navigateToTopLevelSafely(route)
                } else {
                    lastSearchTapTimestamp = 0L
                }
                latestOnItemActivated?.invoke()
            }
        )
    }

    val pinnedRoutes = remember(pinnedNavItems) { pinnedNavItems.map { it.screen.route }.toSet() }
    val secondaryItems = buildList {
        unpinnedTabs.forEach { tab ->
            if (tab.route !in pinnedRoutes) {
                val rawLabel = stringResource(tab.labelRes)
                add(
                    TabletSidebarEntry(
                        id = "unpinned_${tab.route}",
                        route = tab.route,
                        displayLabel = compactSidebarLabel(rawLabel, tab.route),
                        iconResId = tab.iconRes,
                        selectedIconResId = tab.selectedIconRes,
                        isTopLevelTab = true,
                        onClick = {
                            navController.navigateToTopLevelSafely(tab.route)
                            latestOnItemActivated?.invoke()
                        }
                    )
                )
            }
        }
        if (Screen.Home.route !in pinnedRoutes &&
            unpinnedTabs.none { it == AppTabId.HOME } &&
            SidebarShortcutKeys.HOME in enabledShortcuts
        ) {
            add(
                TabletSidebarEntry(
                    id = "shortcut_home",
                    route = Screen.Home.route,
                    displayLabel = stringResource(R.string.tab_home),
                    iconVector = Icons.Rounded.Home,
                    onClick = {
                        navController.navigateToTopLevelSafely(Screen.Home.route)
                        latestOnItemActivated?.invoke()
                    }
                )
            )
        }
        if (SidebarShortcutKeys.STATS in enabledShortcuts) {
            add(
                TabletSidebarEntry(
                    id = "shortcut_stats",
                    route = Screen.Stats.route,
                    displayLabel = compactSidebarLabel(
                        stringResource(R.string.presentation_batch_g_stats_title),
                        Screen.Stats.route
                    ),
                    iconVector = Icons.Rounded.BarChart,
                    isTopLevelTab = true,
                    onClick = {
                        if (latestCurrentRoute != Screen.Stats.route) {
                            navController.navigateToTopLevelSafely(Screen.Stats.route)
                        }
                        latestOnItemActivated?.invoke()
                    }
                )
            )
        }
        if (SidebarShortcutKeys.EQUALIZER in enabledShortcuts) {
            add(
                TabletSidebarEntry(
                    id = "shortcut_equalizer",
                    route = Screen.Equalizer.route,
                    displayLabel = stringResource(R.string.settings_category_equalizer_title),
                    iconVector = Icons.Rounded.GraphicEq,
                    isTopLevelTab = true,
                    onClick = {
                        val isAlreadySelected = latestCurrentRoute == Screen.Equalizer.route ||
                            latestCurrentRoute?.startsWith("equalizer") == true
                        if (!isAlreadySelected) {
                            navController.navigateToTopLevelSafely(Screen.Equalizer.createRoute())
                        }
                        latestOnItemActivated?.invoke()
                    }
                )
            )
        }
    }

    val settingsEntry = TabletSidebarEntry(
        id = "dest_settings",
        route = Screen.Settings.route,
        displayLabel = stringResource(R.string.settings_top_bar_title),
        iconResId = R.drawable.rounded_settings_24,
        onClick = {
            navController.navigateSafely(Screen.Settings.route)
            latestOnItemActivated?.invoke()
        }
    )

    return Triple(primaryItems, secondaryItems, settingsEntry)
}

/**
 * Fixed docked M3 Expressive pill-shaped navigation sidebar for the redesigned tablet interface.
 *
 * - Collapsed by default (icons only with hover/long-press tooltips).
 * - Hamburger button is the sole expansion trigger.
 * - Smoothly animates width and slides labels horizontally when expanded in push mode.
 * - Smoothly glides a single rounded active background between navigation destinations.
 * - Anchors Settings at the bottom, visually separated by subtle dividers.
 */
@Composable
fun TabletPillNavigationSidebar(
    navController: NavHostController,
    pinnedNavItems: ImmutableList<BottomNavItem>,
    unpinnedTabs: List<AppTabId>,
    enabledShortcuts: Set<String>,
    currentRoute: String?,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onSearchIconDoubleTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (primaryItems, secondaryItems, settingsEntry) = rememberSidebarSections(
        navController = navController,
        pinnedNavItems = pinnedNavItems,
        unpinnedTabs = unpinnedTabs,
        enabledShortcuts = enabledShortcuts,
        currentRoute = currentRoute,
        onSearchIconDoubleTap = onSearchIconDoubleTap
    )

    val allLabels = remember(primaryItems, secondaryItems, settingsEntry) {
        (primaryItems + secondaryItems + settingsEntry).map { it.displayLabel }
    }
    val expandedWidth = rememberContentAwareExpandedWidth(allLabels)
    val animatedWidth by animateDpAsState(
        targetValue = if (isExpanded) expandedWidth else CollapsedSidebarWidth,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 360f),
        label = "TabletSidebarWidth"
    )

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = modifier
            .fillMaxHeight()
            .padding(
                start = 12.dp,
                end = 4.dp,
                top = topInset + 12.dp,
                bottom = bottomInset + 12.dp
            )
    ) {
        TabletPillSidebarSurface(
            width = animatedWidth,
            isExpanded = isExpanded,
            currentRoute = currentRoute,
            primaryItems = primaryItems,
            secondaryItems = secondaryItems,
            settingsEntry = settingsEntry,
            onHamburgerClick = onToggleExpand
        )
    }
}

/**
 * Floating pill-shaped sidebar overlay used on narrower tablet windows / portrait layouts
 * where an expanded docked sidebar would crowd the main content area.
 *
 * Uses an M3 Expressive tonal gradient wash backdrop, scale-up + fade-in motion,
 * and closes when tapping outside, tapping the hamburger button, or pressing Back.
 */
@Composable
fun TabletPillSidebarOverlay(
    visible: Boolean,
    navController: NavHostController,
    pinnedNavItems: ImmutableList<BottomNavItem>,
    unpinnedTabs: List<AppTabId>,
    enabledShortcuts: Set<String>,
    currentRoute: String?,
    onDismiss: () -> Unit,
    onSearchIconDoubleTap: () -> Unit,
    showShadow: Boolean = false,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = visible) {
        onDismiss()
    }

    val (primaryItems, secondaryItems, settingsEntry) = rememberSidebarSections(
        navController = navController,
        pinnedNavItems = pinnedNavItems,
        unpinnedTabs = unpinnedTabs,
        enabledShortcuts = enabledShortcuts,
        currentRoute = currentRoute,
        onSearchIconDoubleTap = onSearchIconDoubleTap,
        onItemActivated = null // Stays expanded until dismissed manually or via outside tap
    )

    val allLabels = remember(primaryItems, secondaryItems, settingsEntry) {
        (primaryItems + secondaryItems + settingsEntry).map { it.displayLabel }
    }
    val expandedWidth = rememberContentAwareExpandedWidth(allLabels)
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(modifier = modifier.fillMaxSize()) {
        if (visible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Transparent)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = tween(200, easing = FastOutSlowInEasing)) +
                scaleIn(
                    initialScale = 0.92f,
                    transformOrigin = TransformOrigin(0f, 0.5f),
                    animationSpec = spring(dampingRatio = 0.80f, stiffness = 360f)
                ),
            exit = fadeOut(animationSpec = tween(160, easing = FastOutSlowInEasing)) +
                scaleOut(
                    targetScale = 0.92f,
                    transformOrigin = TransformOrigin(0f, 0.5f),
                    animationSpec = tween(160, easing = FastOutSlowInEasing)
                ),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .padding(
                    start = 12.dp,
                    top = topInset + 12.dp,
                    bottom = bottomInset + 12.dp
                )
        ) {
            TabletPillSidebarSurface(
                width = expandedWidth,
                isExpanded = true,
                currentRoute = currentRoute,
                primaryItems = primaryItems,
                secondaryItems = secondaryItems,
                settingsEntry = settingsEntry,
                onHamburgerClick = onDismiss,
                shadowElevation = if (showShadow) 12.dp else 0.dp
            )
        }
    }
}

@Composable
private fun TabletPillSidebarSurface(
    width: Dp,
    isExpanded: Boolean,
    currentRoute: String?,
    primaryItems: List<TabletSidebarEntry>,
    secondaryItems: List<TabletSidebarEntry>,
    settingsEntry: TabletSidebarEntry,
    onHamburgerClick: () -> Unit,
    shadowElevation: Dp = 0.dp
) {
    val activeRoute = currentRoute ?: Screen.Home.route
    val isRouteMatch: (String) -> Boolean = { route ->
        when {
            route == Screen.Settings.route -> {
                activeRoute == Screen.Settings.route ||
                    activeRoute.startsWith("settings_category/") ||
                    activeRoute.startsWith("settings_")
            }
            route == Screen.Equalizer.route -> {
                activeRoute == Screen.Equalizer.route ||
                    activeRoute.startsWith("equalizer")
            }
            else -> activeRoute == route
        }
    }

    val allEntries = primaryItems + secondaryItems + settingsEntry
    val activeEntryId = allEntries.firstOrNull { isRouteMatch(it.route) }?.id

    // Track Y offsets & heights inside the items container so a single M3 Expressive
    // rounded active pill glides smoothly between destinations when switching tabs.
    val itemMetrics = remember { mutableStateMapOf<String, Pair<Float, Float>>() }
    var itemsContainerWindowY by remember { mutableFloatStateOf(0f) }

    val activeMetric = activeEntryId?.let { itemMetrics[it] }
    val hasActiveMetric = activeMetric != null
    val indicatorTargetY = activeMetric?.first ?: 0f
    val indicatorTargetHeightPx = activeMetric?.second ?: 0f

    val animatedIndicatorY by animateFloatAsState(
        targetValue = indicatorTargetY,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 380f),
        label = "ActiveNavPillY"
    )
    val animatedIndicatorAlpha by animateFloatAsState(
        targetValue = if (hasActiveMetric) 1f else 0f,
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "ActiveNavPillAlpha"
    )
    val density = LocalDensity.current
    val indicatorHeightDp = if (indicatorTargetHeightPx > 0f) {
        with(density) { indicatorTargetHeightPx.toDp() }
    } else {
        SidebarItemHeight
    }

    val sidebarContainerColor = androidx.compose.ui.graphics.lerp(
        MaterialTheme.colorScheme.surfaceContainerHigh,
        MaterialTheme.colorScheme.secondaryContainer,
        0.30f
    )

    Surface(
        modifier = Modifier
            .width(width)
            .fillMaxHeight(),
        shape = RoundedCornerShape(SidebarPillCornerRadius),
        color = sidebarContainerColor,
        tonalElevation = 0.dp,
        shadowElevation = shadowElevation,
        border = null
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 12.dp)
                .onGloballyPositioned { coords ->
                    itemsContainerWindowY = coords.localToWindow(androidx.compose.ui.geometry.Offset.Zero).y
                }
        ) {
            // Sliding full-item active pill background (no left-edge bar).
            if (animatedIndicatorAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(indicatorHeightDp)
                        .offset { IntOffset(0, animatedIndicatorY.roundToInt()) }
                        .graphicsLayer { alpha = animatedIndicatorAlpha }
                        .clip(RoundedCornerShape(SidebarItemCornerRadius))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                )
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.Start
            ) {
                // Top hamburger button — the sole expansion/collapse trigger.
                SidebarHamburgerTrigger(
                    isExpanded = isExpanded,
                    onClick = onHamburgerClick
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)
                )

                // Primary navigation items
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    primaryItems.forEach { entry ->
                        SidebarNavItemRow(
                            entry = entry,
                            selected = entry.id == activeEntryId,
                            isExpanded = isExpanded,
                            onBoundsMeasured = { yInContainer, heightPx ->
                                itemMetrics[entry.id] = yInContainer to heightPx
                            },
                            containerWindowY = itemsContainerWindowY
                        )
                    }
                }

                if (secondaryItems.isNotEmpty()) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.26f)
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        secondaryItems.forEach { entry ->
                            SidebarNavItemRow(
                                entry = entry,
                                selected = entry.id == activeEntryId,
                                isExpanded = isExpanded,
                                onBoundsMeasured = { yInContainer, heightPx ->
                                    itemMetrics[entry.id] = yInContainer to heightPx
                                },
                                containerWindowY = itemsContainerWindowY
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // Bottom-anchored Settings section
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)
                )

                SidebarNavItemRow(
                    entry = settingsEntry,
                    selected = settingsEntry.id == activeEntryId,
                    isExpanded = isExpanded,
                    onBoundsMeasured = { yInContainer, heightPx ->
                        itemMetrics[settingsEntry.id] = yInContainer to heightPx
                    },
                    containerWindowY = itemsContainerWindowY
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SidebarHamburgerTrigger(
    isExpanded: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val hoverScale by animateFloatAsState(
        targetValue = if (isHovered) 1.04f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "HamburgerHoverScale"
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            isHovered -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
            isExpanded -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
            else -> Color.Transparent
        },
        animationSpec = tween(160),
        label = "HamburgerBg"
    )
    val toggleLabel = if (isExpanded) "Collapse navigation" else stringResource(R.string.sidebar_open)
    val tooltipState = rememberTooltipState()

    val triggerContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(SidebarItemHeight)
                .graphicsLayer {
                    scaleX = hoverScale
                    scaleY = hoverScale
                }
                .clip(RoundedCornerShape(SidebarItemCornerRadius))
                .background(bgColor)
                .hoverable(interactionSource = interactionSource)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Menu,
                    contentDescription = toggleLabel,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
            AnimatedVisibility(
                visible = isExpanded,
                enter = slideInHorizontally(
                    initialOffsetX = { -it / 3 },
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 380f)
                ) + fadeIn(animationSpec = tween(180)),
                exit = slideOutHorizontally(
                    targetOffsetX = { -it / 3 },
                    animationSpec = tween(130)
                ) + fadeOut(animationSpec = tween(110))
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.1.sp
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
        }
    }

    if (!isExpanded) {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.End),
            tooltip = { PlainTooltip { Text(toggleLabel) } },
            state = tooltipState
        ) {
            triggerContent()
        }
    } else {
        triggerContent()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SidebarNavItemRow(
    entry: TabletSidebarEntry,
    selected: Boolean,
    isExpanded: Boolean,
    onBoundsMeasured: (yInContainer: Float, heightPx: Float) -> Unit,
    containerWindowY: Float
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val hoverScale by animateFloatAsState(
        targetValue = if (isHovered && !selected) 1.025f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "SidebarItemHoverScale"
    )
    val hoverBackground by animateColorAsState(
        targetValue = if (isHovered && !selected) {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
        } else {
            Color.Transparent
        },
        animationSpec = tween(140),
        label = "SidebarItemHoverBg"
    )
    val contentTint by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(180),
        label = "SidebarItemTint"
    )

    val painter: Painter = when {
        selected && entry.selectedIconResId != null && entry.selectedIconResId != 0 ->
            painterResource(id = entry.selectedIconResId)
        entry.iconResId != null ->
            painterResource(id = entry.iconResId)
        entry.iconVector != null ->
            rememberVectorPainter(entry.iconVector)
        else ->
            painterResource(id = R.drawable.rounded_music_note_24)
    }

    val tooltipState = rememberTooltipState()
    val itemRow: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(SidebarItemHeight)
                .onGloballyPositioned { coords ->
                    val yInWindow = coords.localToWindow(androidx.compose.ui.geometry.Offset.Zero).y
                    onBoundsMeasured(yInWindow - containerWindowY, coords.size.height.toFloat())
                }
                .graphicsLayer {
                    scaleX = hoverScale
                    scaleY = hoverScale
                }
                .clip(RoundedCornerShape(SidebarItemCornerRadius))
                .background(hoverBackground)
                .hoverable(interactionSource = interactionSource)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = entry.onClick
                )
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painter,
                    contentDescription = entry.displayLabel,
                    tint = contentTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            AnimatedVisibility(
                visible = isExpanded,
                enter = slideInHorizontally(
                    initialOffsetX = { -it / 3 },
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 380f)
                ) + fadeIn(animationSpec = tween(180)),
                exit = slideOutHorizontally(
                    targetOffsetX = { -it / 3 },
                    animationSpec = tween(130)
                ) + fadeOut(animationSpec = tween(110))
            ) {
                Text(
                    text = entry.displayLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 14.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = contentTint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
        }
    }

    if (!isExpanded) {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.End),
            tooltip = { PlainTooltip { Text(entry.displayLabel) } },
            state = tooltipState
        ) {
            itemRow()
        }
    } else {
        itemRow()
    }
}
