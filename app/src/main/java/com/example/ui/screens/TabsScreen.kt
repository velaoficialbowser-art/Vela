package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Swipe
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Workspaces
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.BrowserTab
import com.example.data.TabGroup
import com.example.data.UrlUtils
import com.example.data.UserSettings
import com.example.ui.components.LocalVelaTransitionAnchors
import com.example.ui.components.ThemeToggleButton
import com.example.ui.components.VelaMotion
import com.example.ui.components.VelaSailboatIcon
import com.example.ui.components.pressScale
import com.example.ui.components.velaBlockShadow
import com.example.ui.components.velaInteractiveShadow
import com.example.ui.i18n.isEnglishUi
import com.example.ui.i18n.tr
import com.example.ui.theme.RedHatMono
import com.example.ui.theme.VelaIncognitoCard
import com.example.ui.theme.VelaIncognitoSurface
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun TabsScreen(
    settings: UserSettings,
    allTabs: List<BrowserTab>,
    activeTabId: String,
    groups: List<TabGroup>,
    showingIncognito: Boolean,
    onSetIncognitoMode: (Boolean) -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onCloseAll: (Boolean) -> Unit,
    onNewTab: (Boolean) -> Unit,
    onCreateGroup: (String, List<String>) -> Unit,
    onToggleGroupExpanded: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onDismiss: () -> Unit,
    recentlyClosedTab: BrowserTab? = null,
    onUndoCloseTab: () -> Unit = {},
    onDismissUndoCloseTab: () -> Unit = {}
) {
    BackHandler { onDismiss() }

    DisposableEffect(Unit) {
        onDispose { onDismissUndoCloseTab() }
    }

    val normalTabs = remember(allTabs) { allTabs.filterNot { it.isIncognito } }
    val incognitoTabs = remember(allTabs) { allTabs.filter { it.isIncognito } }
    val displayedTabs = if (showingIncognito) incognitoTabs else normalTabs
    val groupedTabsByGroupId = remember(displayedTabs, groups) {
        groups.associate { g -> g.id to displayedTabs.filter { it.groupId == g.id } }
    }
    val ungroupedTabs = remember(displayedTabs, groups) {
        val groupIds = groups.map { it.id }.toSet()
        displayedTabs.filter { it.groupId == null || it.groupId !in groupIds }
    }
    val ungroupedRows = remember(ungroupedTabs) { ungroupedTabs.chunked(2) }

    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var animatingRestoreTabId by remember { mutableStateOf<String?>(null) }
    val anchors = LocalVelaTransitionAnchors.current
    val activeCardVisible = displayedTabs.any { it.id == activeTabId }
    LaunchedEffect(showingIncognito, activeTabId, activeCardVisible) {
        if (!activeCardVisible) anchors.activeTabCardRect = null
    }

    val screenTones = com.example.ui.theme.rememberVelaScreenTones()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(screenTones.screenBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Refined Header with title, count pill, and theme toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr("Guias", "Tabs"),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.width(10.dp))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "${displayedTabs.size}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
            }

            // Animated Sliding-Pill Segmented Switcher
            AnimatedTabSegmentedSwitcher(
                showingIncognito = showingIncognito,
                normalCount = normalTabs.size,
                incognitoCount = incognitoTabs.size,
                onSelectIncognito = onSetIncognitoMode,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )

            // Scrollable Tab Groups + Portrait Tab Cards Grid
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Groups section
                if (!showingIncognito) {
                    groups.forEach { group ->
                        val groupTabs = groupedTabsByGroupId[group.id].orEmpty()
                        if (groupTabs.isNotEmpty()) {
                            item(key = "group_${group.id}") {
                                TabGroupContainer(
                                    group = group,
                                    groupTabs = groupTabs,
                                    activeTabId = activeTabId,
                                    animatingRestoreTabId = animatingRestoreTabId,
                                    onRestoreAnimationFinished = { restoredId ->
                                        if (animatingRestoreTabId == restoredId) animatingRestoreTabId = null
                                    },
                                    onToggleExpanded = { onToggleGroupExpanded(group.id) },
                                    onSelectTab = onSelectTab,
                                    onCloseTab = onCloseTab
                                )
                            }
                        }
                    }
                }

                // Subtle swipe hint label
                if (displayedTabs.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Swipe,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tr("Deslize uma guia para fechar", "Swipe a tab to close"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Ungrouped 2-column portrait tab cards
                if (ungroupedRows.isNotEmpty()) {
                    ungroupedRows.forEach { pair ->
                        val rowKey = "row_${showingIncognito}_${pair.joinToString("_") { it.id }}"
                        item(key = rowKey) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                pair.forEach { tab ->
                                    SwipeableTabCard(
                                        tab = tab,
                                        isActive = tab.id == activeTabId,
                                        animateRestore = tab.id == animatingRestoreTabId,
                                        onRestoreAnimationFinished = {
                                            if (animatingRestoreTabId == tab.id) animatingRestoreTabId = null
                                        },
                                        onClick = { onSelectTab(tab.id) },
                                        onClose = { onCloseTab(tab.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                } else if (displayedTabs.isEmpty()) {
                    item {
                        EmptyTabsPlaceholder(showingIncognito = showingIncognito)
                    }
                }
            }
        }

        // 4-second Undo Close Tab bar floating cleanly above the bottom dock
        AnimatedVisibility(
            visible = recentlyClosedTab != null && recentlyClosedTab.isIncognito == showingIncognito,
            enter = slideInVertically(
                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                initialOffsetY = { it / 2 }
            ) + fadeIn(animationSpec = tween(150)),
            exit = slideOutVertically(
                animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                targetOffsetY = { it / 2 }
            ) + fadeOut(animationSpec = tween(130)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 90.dp)
        ) {
            val closedFallback = tr("Guia fechada", "Tab closed")
            val closedTitle = recentlyClosedTab?.let { tab ->
                if (tab.url.isBlank() && (tab.title == "Nova guia" || tab.title == "New tab")) {
                    tr("Nova guia", "New tab")
                } else {
                    tab.title.takeIf { it.isNotBlank() }
                }
            } ?: closedFallback
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.inverseSurface,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tabs_undo_close_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Restore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.inverseOnSurface,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (recentlyClosedTab != null) tr("Fechada: $closedTitle", "Closed: $closedTitle") else closedFallback,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.inverseOnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = {
                            animatingRestoreTabId = recentlyClosedTab?.id
                            onUndoCloseTab()
                        },
                        shape = CircleShape,
                        modifier = Modifier.testTag("tabs_undo_close_button")
                    ) {
                        Text(
                            text = tr("Desfazer", "Undo"),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        )
                    }
                }
            }
        }

        // Sleek Floating Bottom Pill Dock
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            val dockShape = CircleShape
            val dockGlass = com.example.ui.components.rememberVelaGlassStyle(
                fallbackColor = if (screenTones.isDark) screenTones.cardHighlight else screenTones.cardBackground,
                isHighlighted = false,
                strong = true
            )
            Surface(
                shape = dockShape,
                color = dockGlass.containerColor,
                border = dockGlass.borderStroke,
                tonalElevation = if (dockGlass.isActive) 0.dp else 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .velaBlockShadow(shape = dockShape, elevation = 16.dp, intensity = 1.15f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (dockGlass.fillBrush != null) Modifier.background(dockGlass.fillBrush, dockShape)
                            else Modifier
                        )
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val closeAllInteraction = remember { MutableInteractionSource() }
                    TextButton(
                        onClick = { onCloseAll(showingIncognito) },
                        enabled = displayedTabs.isNotEmpty(),
                        interactionSource = closeAllInteraction,
                        shape = CircleShape,
                        modifier = Modifier
                            .pressScale(closeAllInteraction, 0.94f)
                            .testTag("tabs_close_all")
                    ) {
                        Text(
                            text = tr("Fechar tudo", "Close all"),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (displayedTabs.isNotEmpty()) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.outline
                        )
                    }

                    val newTabInteraction = remember { MutableInteractionSource() }
                    var newTabBounds by remember { mutableStateOf<Rect?>(null) }
                    val isGlassTheme = com.example.ui.theme.LocalIsGlassTheme.current
                    Button(
                        onClick = {
                            anchors.selectedTabCardRect = newTabBounds
                            onNewTab(showingIncognito)
                        },
                        interactionSource = newTabInteraction,
                        shape = CircleShape,
                        border = if (isGlassTheme) dockGlass.borderStroke else null,
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isGlassTheme) {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = if (screenTones.isDark) 0.22f else 0.88f)
                            } else MaterialTheme.colorScheme.primary,
                            contentColor = if (isGlassTheme) {
                                Color.White
                            } else MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .onGloballyPositioned { coords ->
                                if (coords.isAttached) newTabBounds = coords.boundsInRoot()
                            }
                            .pressScale(newTabInteraction, 0.94f)
                            .testTag("tabs_new_tab_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("Nova guia", "New tab"), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
                    }

                    val groupBtnInteraction = remember { MutableInteractionSource() }
                    val canCreateGroup = !showingIncognito && normalTabs.isNotEmpty()
                    val groupGlass = com.example.ui.components.rememberVelaGlassStyle(
                        fallbackColor = if (canCreateGroup) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent,
                        isHighlighted = canCreateGroup,
                        strong = true
                    )
                    Surface(
                        onClick = { if (canCreateGroup) showCreateGroupDialog = true },
                        enabled = canCreateGroup,
                        shape = CircleShape,
                        color = if (canCreateGroup) groupGlass.containerColor else Color.Transparent,
                        border = if (canCreateGroup) groupGlass.borderStroke else null,
                        interactionSource = groupBtnInteraction,
                        modifier = Modifier
                            .size(48.dp)
                            .pressScale(groupBtnInteraction, 0.90f)
                            .testTag("tabs_create_group_button")
                    ) {
                        Box(
                            modifier = if (canCreateGroup && groupGlass.fillBrush != null) {
                                Modifier.background(groupGlass.fillBrush, CircleShape)
                            } else Modifier,
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Workspaces,
                                contentDescription = tr("Criar grupo de abas", "Create tab group"),
                                tint = if (canCreateGroup) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateGroupDialog) {
        CreateGroupDialog(
            tabs = normalTabs,
            onDismiss = { showCreateGroupDialog = false },
            onConfirm = { name, selectedIds ->
                onCreateGroup(name, selectedIds)
                showCreateGroupDialog = false
            }
        )
    }
}

@Composable
private fun AnimatedTabSegmentedSwitcher(
    showingIncognito: Boolean,
    normalCount: Int,
    incognitoCount: Int,
    onSelectIncognito: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val screenTones = com.example.ui.theme.rememberVelaScreenTones()
    val segGlass = com.example.ui.components.rememberVelaGlassStyle(
        fallbackColor = screenTones.cardBackground,
        isHighlighted = false,
        strong = true
    )
    Surface(
        shape = CircleShape,
        color = segGlass.containerColor,
        border = segGlass.borderStroke,
        modifier = modifier.height(52.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (segGlass.fillBrush != null) Modifier.background(segGlass.fillBrush, CircleShape)
                    else Modifier
                )
                .padding(4.dp)
        ) {
            val segmentWidth = maxWidth / 2
            val reduceAnimations = com.example.ui.components.LocalReduceAnimations.current
            val indicatorOffset by animateDpAsState(
                targetValue = if (showingIncognito) segmentWidth else 0.dp,
                animationSpec = if (reduceAnimations) {
                    androidx.compose.animation.core.snap()
                } else {
                    tween(durationMillis = 175, easing = FastOutSlowInEasing)
                },
                label = "tab_segment_indicator"
            )
            val indicatorColor by animateColorAsState(
                targetValue = MaterialTheme.colorScheme.secondaryContainer,
                animationSpec = if (reduceAnimations) {
                    androidx.compose.animation.core.snap()
                } else {
                    tween(durationMillis = 175, easing = FastOutSlowInEasing)
                },
                label = "tab_segment_color"
            )

            // Sliding pill indicator
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(segmentWidth)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(indicatorColor)
            )

            Row(modifier = Modifier.fillMaxSize()) {
                TabSegmentItem(
                    label = tr("Normais ($normalCount)", "Regular ($normalCount)"),
                    selected = !showingIncognito,
                    selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    icon = Icons.Outlined.Public,
                    onClick = { onSelectIncognito(false) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                TabSegmentItem(
                    label = tr("Anônimas ($incognitoCount)", "Incognito ($incognitoCount)"),
                    selected = showingIncognito,
                    selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    icon = Icons.Outlined.VisibilityOff,
                    onClick = { onSelectIncognito(true) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun TabSegmentItem(
    label: String,
    selected: Boolean,
    selectedContentColor: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentColor by animateColorAsState(
        targetValue = if (selected) selectedContentColor else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 360f),
        label = "tab_segment_text"
    )
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            )
            .pressScale(interaction, 0.95f),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TabGroupContainer(
    group: TabGroup,
    groupTabs: List<BrowserTab>,
    activeTabId: String,
    animatingRestoreTabId: String? = null,
    onRestoreAnimationFinished: (String) -> Unit = {},
    onToggleExpanded: () -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit
) {
    val reduceAnimations = com.example.ui.components.LocalReduceAnimations.current
    val chevronRotation by animateFloatAsState(
        targetValue = if (group.isExpanded) 180f else 0f,
        animationSpec = if (reduceAnimations) {
            androidx.compose.animation.core.snap()
        } else {
            tween(durationMillis = 170, easing = FastOutSlowInEasing)
        },
        label = "group_chevron_rotation"
    )
    val screenTones = com.example.ui.theme.rememberVelaScreenTones()
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = screenTones.cardBackground,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onToggleExpanded)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color(group.colorHex).copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(Color(group.colorHex))
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = group.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "${groupTabs.size}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowDown,
                    contentDescription = if (group.isExpanded) tr("Recolher grupo", "Collapse group") else tr("Expandir grupo", "Expand group"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.graphicsLayer { rotationZ = chevronRotation }
                )
            }

            AnimatedVisibility(
                visible = group.isExpanded,
                enter = if (reduceAnimations) {
                    androidx.compose.animation.EnterTransition.None
                } else {
                    expandVertically(animationSpec = VelaMotion.DampedSizeSpec) +
                        fadeIn(animationSpec = VelaMotion.DampedFloatSpec)
                },
                exit = if (reduceAnimations) {
                    androidx.compose.animation.ExitTransition.None
                } else {
                    shrinkVertically(animationSpec = VelaMotion.DampedSizeSpec) +
                        fadeOut(animationSpec = VelaMotion.DampedFloatSpec)
                }
            ) {
                Column(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    groupTabs.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { tab ->
                                SwipeableTabCard(
                                    tab = tab,
                                    isActive = tab.id == activeTabId,
                                    animateRestore = tab.id == animatingRestoreTabId,
                                    onRestoreAnimationFinished = { onRestoreAnimationFinished(tab.id) },
                                    onClick = { onSelectTab(tab.id) },
                                    onClose = { onCloseTab(tab.id) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyTabsPlaceholder(showingIncognito: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 84.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (showingIncognito) Icons.Outlined.VisibilityOff else Icons.Outlined.Public,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = if (showingIncognito) tr("Nenhuma guia anônima aberta", "No incognito tabs open") else tr("Nenhuma guia aberta", "No open tabs"),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = tr("Toque em \"Nova guia\" abaixo para começar", "Tap \"New tab\" below to get started"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SwipeableTabCard(
    tab: BrowserTab,
    isActive: Boolean,
    animateRestore: Boolean = false,
    onRestoreAnimationFinished: () -> Unit = {},
    onClick: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val anchors = LocalVelaTransitionAnchors.current
    val offsetX = remember(tab.id) { Animatable(0f) }
    val closeScale = remember(tab.id) { Animatable(if (animateRestore) 0.55f else 1f) }
    val closeAlpha = remember(tab.id) { Animatable(if (animateRestore) 0f else 1f) }
    var isClosing by remember(tab.id) { mutableStateOf(false) }

    LaunchedEffect(animateRestore) {
        if (animateRestore) {
            closeScale.snapTo(0.55f)
            closeAlpha.snapTo(0f)
            val scaleJob = launch {
                closeScale.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                )
            }
            val alphaJob = launch {
                closeAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                )
            }
            scaleJob.join()
            alphaJob.join()
            onRestoreAnimationFinished()
        }
    }
    val interaction = remember { MutableInteractionSource() }
    var cardBounds by remember { mutableStateOf<Rect?>(null) }
    val alpha = ((1f - abs(offsetX.value) / 360f).coerceIn(0.2f, 1f)) * closeAlpha.value
    val cardShape = RoundedCornerShape(24.dp)
    val isEnglish = isEnglishUi()
    val displayTitle = if (tab.url.isBlank() && (tab.title == "Nova guia" || tab.title == "New tab")) {
        tr("Nova guia", "New tab")
    } else {
        tab.title
    }
    val subtitleText = remember(tab.url, isActive, tab.isIncognito, isEnglish) {
        when {
            isActive -> if (isEnglish) "Active" else "Ativa"
            tab.url.isBlank() -> if (tab.isIncognito) {
                if (isEnglish) "Incognito" else "Anônima"
            } else {
                if (isEnglish) "Home" else "Início"
            }
            else -> UrlUtils.extractDomain(tab.url)
        }
    }

    val triggerShrinkAndClose: () -> Unit = {
        if (!isClosing) {
            isClosing = true
            scope.launch {
                val scaleJob = launch {
                    closeScale.animateTo(
                        targetValue = 0.55f,
                        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                    )
                }
                val alphaJob = launch {
                    closeAlpha.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                    )
                }
                scaleJob.join()
                alphaJob.join()
                onClose()
            }
        }
    }

    Surface(
        onClick = {
            if (!isClosing) {
                anchors.selectedTabCardRect = cardBounds
                onClick()
            }
        },
        shape = cardShape,
        color = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) {
            com.example.ui.theme.rememberVelaScreenTones().cardHighlight
        } else {
            Color.White
        },
        interactionSource = interaction,
        modifier = modifier
            .offset { IntOffset(offsetX.value.roundToInt(), 0) }
            .onGloballyPositioned { coords ->
                if (coords.isAttached) {
                    val rect = coords.boundsInRoot()
                    cardBounds = rect
                    if (isActive) anchors.activeTabCardRect = rect
                }
            }
            .graphicsLayer {
                rotationZ = (offsetX.value / 45f).coerceIn(-12f, 12f)
                scaleX = closeScale.value
                scaleY = closeScale.value
            }
            .alpha(alpha)
            .velaInteractiveShadow(
                interactionSource = interaction,
                shape = cardShape,
                restElevation = if (isActive) 13.dp else 7.dp,
                pressedElevation = 2.dp
            )
            .then(
                if (isActive) Modifier.border(
                    2.dp,
                    MaterialTheme.colorScheme.secondary,
                    cardShape
                ) else Modifier
            )
            .pointerInput(tab.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (isClosing) return@detectHorizontalDragGestures
                        scope.launch {
                            if (abs(offsetX.value) > 150f) {
                                isClosing = true
                                val target = if (offsetX.value > 0) 600f else -600f
                                val moveJob = launch {
                                    offsetX.animateTo(target, tween(170, easing = FastOutSlowInEasing))
                                }
                                val scaleJob = launch {
                                    closeScale.animateTo(0.72f, tween(170, easing = FastOutSlowInEasing))
                                }
                                val alphaJob = launch {
                                    closeAlpha.animateTo(0f, tween(160, easing = FastOutSlowInEasing))
                                }
                                moveJob.join()
                                scaleJob.join()
                                alphaJob.join()
                                onClose()
                            } else {
                                offsetX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                            }
                        }
                    },
                    onDragCancel = {
                        if (!isClosing) {
                            scope.launch { offsetX.animateTo(0f, spring()) }
                        }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        if (!isClosing) {
                            change.consume()
                            scope.launch { offsetX.snapTo(offsetX.value + dragAmount) }
                        }
                    }
                )
            }
            .pressScale(interaction, 0.96f)
    ) {
        Column(modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (tab.isIncognito) Icons.Outlined.VisibilityOff else Icons.Outlined.Public,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Spacer(modifier = Modifier.width(7.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (isActive) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val closeInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = triggerShrinkAndClose,
                    interactionSource = closeInteraction,
                    modifier = Modifier
                        .size(48.dp)
                        .pressScale(closeInteraction, 0.90f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = tr("Fechar guia", "Close tab"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Taller Portrait Preview matching phone screen ratio for smooth minimize/expand morph
            val primaryContainer = MaterialTheme.colorScheme.primaryContainer
            val surfaceLow = MaterialTheme.colorScheme.surfaceContainerLow
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 4.dp)
                    .height(152.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        when {
                            tab.url.isBlank() -> Brush.verticalGradient(
                                listOf(primaryContainer, primaryContainer.copy(alpha = 0.80f))
                            )
                            else -> Brush.verticalGradient(
                                listOf(surfaceLow, MaterialTheme.colorScheme.surfaceContainer)
                            )
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                val bmp = tab.thumbnail
                if (bmp != null) {
                    val imageBitmap = remember(bmp) { bmp.asImageBitmap() }
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = tab.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (tab.url.isBlank()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        VelaSailboatIcon(
                            modifier = Modifier.size(40.dp),
                            showWave = true,
                            monochromeLight = false
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (tab.isIncognito) tr("Navegação anônima", "Incognito browsing") else tr("Início do Vela", "Vela Home"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = tab.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest
                        ) {
                            Text(
                                text = UrlUtils.extractDomain(tab.url),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = RedHatMono),
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateGroupDialog(
    tabs: List<BrowserTab>,
    onDismiss: () -> Unit,
    onConfirm: (String, List<String>) -> Unit
) {
    var groupName by remember { mutableStateOf("") }
    val selected = remember { mutableStateListOf<String>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Novo grupo de abas", "New tab group"), style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = groupName,
                    onValueChange = { groupName = it },
                    label = { Text(tr("Nome do grupo", "Group name")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(tr("Selecione as abas:", "Select tabs:"), style = MaterialTheme.typography.labelLarge)
                tabs.forEach { tab ->
                    val checked = tab.id in selected
                    val tabLabel = if (tab.url.isBlank() && (tab.title == "Nova guia" || tab.title == "New tab")) {
                        tr("Nova guia", "New tab")
                    } else tab.title
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (checked) selected.remove(tab.id) else selected.add(tab.id)
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                if (it) selected.add(tab.id) else selected.remove(tab.id)
                            }
                        )
                        Text(
                            text = tabLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(groupName, selected.toList()) },
                enabled = groupName.isNotBlank()
            ) { Text(tr("Criar", "Create")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("Cancelar", "Cancel")) }
        }
    )
}
