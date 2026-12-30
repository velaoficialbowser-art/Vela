package com.example.ui.sheets

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.BrowserTab
import com.example.data.UserSettings
import com.example.ui.components.LocalReduceAnimations
import com.example.ui.components.VelaDockLiftState
import com.example.ui.components.VelaHaptics
import com.example.ui.components.pressScale
import com.example.ui.i18n.tr
import com.example.ui.theme.VelaBrandMint
import com.example.ui.theme.VelaIncognitoCard
import kotlinx.coroutines.launch

/**
 * Compact 2-row Vela menu drawer sitting flush underneath the rising bottom dock:
 * Row 1: Ajustes, Histórico, Downloads
 * Row 2: 2×3 actions card (Salvar, Enviar, Favoritos / Traduzir, Leitura, Computador)
 */
@Composable
fun VelaMenuSheet(
    visible: Boolean,
    dockLiftState: VelaDockLiftState,
    activeTab: BrowserTab?,
    settings: UserSettings,
    isBookmarked: Boolean,
    activeDownloadsCount: Int,
    onDismiss: () -> Unit,
    onToggleTheme: () -> Unit,
    onNewTab: () -> Unit,
    onNewIncognitoTab: () -> Unit,
    onToggleBookmark: () -> Unit,
    onShare: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onFindInPage: () -> Unit,
    onTranslatePage: () -> Unit,
    onToggleReaderMode: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onAddToHomeScreen: () -> Unit,
    onClearCache: () -> Unit,
    onOpenSettings: () -> Unit,
    snapClosedWhenHidden: Boolean = false,
    enableBackHandler: Boolean = true
) {
    val reduceAnimations = LocalReduceAnimations.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val navBarInsetPx = WindowInsets.navigationBars.getBottom(density)
    val initialProgress = if (visible) dockLiftState.progress.coerceIn(0f, 1f) else 0f
    val progressAnim = remember { Animatable(initialProgress) }
    var shouldCompose by remember { mutableStateOf(visible) }

    LaunchedEffect(navBarInsetPx) {
        dockLiftState.navBarInsetPx = navBarInsetPx
    }

    val maxElasticPx = remember(density) { with(density) { 20.dp.toPx() } }

    LaunchedEffect(visible, snapClosedWhenHidden, reduceAnimations) {
        if (visible) {
            shouldCompose = true
            if (dockLiftState.isDragging) {
                return@LaunchedEffect
            }
            if (reduceAnimations) {
                progressAnim.snapTo(1f)
                dockLiftState.progress = 1f
                dockLiftState.elasticOvershootPx = 0f
            } else {
                progressAnim.snapTo(dockLiftState.progress.coerceIn(0f, 1f))
                if (progressAnim.value < 0.99f) {
                    withFrameNanos { }
                    progressAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing)
                    ) {
                        dockLiftState.progress = value
                    }
                }
            }
            dockLiftState.progress = 1f
        } else if (shouldCompose) {
            dockLiftState.elasticOvershootPx = 0f
            if (snapClosedWhenHidden || reduceAnimations) {
                progressAnim.snapTo(0f)
                dockLiftState.progress = 0f
                shouldCompose = false
            } else {
                progressAnim.snapTo(dockLiftState.progress.coerceIn(0f, 1f))
                progressAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                ) {
                    dockLiftState.progress = value
                }
                dockLiftState.progress = 0f
                shouldCompose = false
            }
        }
    }

    if (!shouldCompose) return

    if (visible && enableBackHandler) {
        BackHandler { onDismiss() }
    }

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val isIncognito = dockLiftState.isBottomDockLifted && dockLiftState.isIncognitoDock
    val attachedToBottomDock = dockLiftState.isBottomDockLifted

    val sheetShape = if (attachedToBottomDock) {
        RectangleShape
    } else {
        RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    }
    val isGlassTheme = com.example.ui.theme.LocalIsGlassTheme.current
    val sheetColor = when {
        isGlassTheme -> Color.Black
        isDark -> MaterialTheme.colorScheme.surfaceContainer
        else -> MaterialTheme.colorScheme.surfaceContainerLowest
    }
    val tileColor = when {
        isGlassTheme -> Color(0xFF0A0A0D)
        isDark -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> MaterialTheme.colorScheme.surfaceContainer
    }
    val primaryText = MaterialTheme.colorScheme.onSurface
    val activeIconTint = MaterialTheme.colorScheme.secondary
    val cardBorder = BorderStroke(
        1.dp,
        if (isGlassTheme) Color.White.copy(alpha = 0.16f)
        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.48f else 0.45f)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(20f)
    ) {
        // Drawer rising cleanly from bottom edge directly beneath the lifting dock
        Surface(
            shape = sheetShape,
            color = sheetColor,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .graphicsLayer {
                    val p = dockLiftState.progress.coerceIn(0f, 1f)
                    translationY = (1f - p) * size.height + dockLiftState.elasticOvershootPx
                    alpha = if (p > 0.002f) 1f else 0f
                }
                .drawBehind {
                    // Solid bottom skirt so upward elastic stretch never exposes a gap below the sheet
                    drawRect(
                        color = sheetColor,
                        topLeft = Offset(0f, size.height - 2f),
                        size = Size(size.width, 56.dp.toPx())
                    )
                }
                .onSizeChanged { size ->
                    if (size.height > 0) dockLiftState.menuHeightPx = size.height
                }
                .pointerInput(attachedToBottomDock, reduceAnimations) {
                    var dragAccumulatedY = 0f
                    var dragStartProgress = 1f
                    var hitElastic = false
                    detectVerticalDragGestures(
                        onDragStart = {
                            dragAccumulatedY = 0f
                            dragStartProgress = dockLiftState.progress.coerceIn(0f, 1f)
                            hitElastic = false
                            dockLiftState.isDragging = true
                        },
                        onDragEnd = {
                            dockLiftState.isDragging = false
                            val startElastic = dockLiftState.elasticOvershootPx
                            val startP = dockLiftState.progress
                            scope.launch {
                                if (startP < 0.72f) {
                                    VelaHaptics.tick()
                                    dockLiftState.elasticOvershootPx = 0f
                                    onDismiss()
                                } else {
                                    if (startElastic != 0f && !reduceAnimations) {
                                        launch {
                                            Animatable(startElastic).animateTo(
                                                targetValue = 0f,
                                                animationSpec = spring(dampingRatio = 0.56f, stiffness = 480f)
                                            ) {
                                                dockLiftState.elasticOvershootPx = value
                                            }
                                            dockLiftState.elasticOvershootPx = 0f
                                        }
                                    } else {
                                        dockLiftState.elasticOvershootPx = 0f
                                    }
                                    progressAnim.snapTo(startP)
                                    progressAnim.animateTo(
                                        targetValue = 1f,
                                        animationSpec = spring(dampingRatio = 0.80f, stiffness = 460f)
                                    ) {
                                        dockLiftState.progress = value
                                    }
                                    dockLiftState.progress = 1f
                                }
                            }
                        },
                        onDragCancel = {
                            dockLiftState.isDragging = false
                            val startElastic = dockLiftState.elasticOvershootPx
                            val startP = dockLiftState.progress
                            scope.launch {
                                if (startElastic != 0f && !reduceAnimations) {
                                    launch {
                                        Animatable(startElastic).animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(dampingRatio = 0.56f, stiffness = 480f)
                                        ) {
                                            dockLiftState.elasticOvershootPx = value
                                        }
                                        dockLiftState.elasticOvershootPx = 0f
                                    }
                                } else {
                                    dockLiftState.elasticOvershootPx = 0f
                                }
                                progressAnim.snapTo(startP)
                                progressAnim.animateTo(
                                    targetValue = 1f,
                                    animationSpec = spring(dampingRatio = 0.80f, stiffness = 460f)
                                ) {
                                    dockLiftState.progress = value
                                }
                                dockLiftState.progress = 1f
                            }
                        },
                        onVerticalDrag = { change, dragAmount ->
                            dragAccumulatedY += dragAmount
                            change.consume()
                            val maxRise = dockLiftState.effectiveRisePx
                                .coerceAtLeast(dockLiftState.menuHeightPx.toFloat())
                                .coerceAtLeast(1f)
                            val raw = dragStartProgress - (dragAccumulatedY / maxRise)
                            if (raw > 1f) {
                                dockLiftState.progress = 1f
                                if (!reduceAnimations) {
                                    if (!hitElastic) {
                                        hitElastic = true
                                        VelaHaptics.tick()
                                    }
                                    val overPx = (raw - 1f) * maxRise
                                    dockLiftState.elasticOvershootPx =
                                        dockLiftState.computeElasticOvershootPx(overPx, maxElasticPx)
                                }
                            } else {
                                hitElastic = false
                                dockLiftState.progress = raw.coerceIn(0f, 1f)
                                dockLiftState.elasticOvershootPx = 0f
                            }
                        }
                    )
                }
                .testTag("vela_menu_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 16.dp)
            ) {
                // Row 1: 3 rounded square tiles (Ajustes, Histórico, Downloads)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MenuLibraryTile(
                        icon = Icons.Outlined.Settings,
                        label = tr("Ajustes", "Settings"),
                        containerColor = tileColor,
                        contentColor = primaryText,
                        iconTint = activeIconTint,
                        border = cardBorder,
                        onClick = onOpenSettings,
                        modifier = Modifier.weight(1f),
                        testTag = "menu_settings"
                    )
                    MenuLibraryTile(
                        icon = Icons.Outlined.History,
                        label = tr("Histórico", "History"),
                        containerColor = tileColor,
                        contentColor = primaryText,
                        iconTint = activeIconTint,
                        border = cardBorder,
                        onClick = onOpenHistory,
                        modifier = Modifier.weight(1f),
                        testTag = "menu_history"
                    )
                    MenuLibraryTile(
                        icon = Icons.Outlined.Download,
                        label = if (activeDownloadsCount > 0) "Downloads ($activeDownloadsCount)" else "Downloads",
                        containerColor = tileColor,
                        contentColor = primaryText,
                        iconTint = activeIconTint,
                        border = cardBorder,
                        badgeCount = activeDownloadsCount,
                        onClick = onOpenDownloads,
                        modifier = Modifier.weight(1f),
                        testTag = "menu_downloads"
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Row 2: Grouped 2×3 page actions card
                val readerOn = activeTab?.isReaderMode == true
                val desktopOn = activeTab?.isDesktopMode == true

                val actionsGlass = com.example.ui.components.rememberVelaGlassStyle(
                    fallbackColor = tileColor,
                    isHighlighted = false,
                    strong = true
                )
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = actionsGlass.containerColor,
                    border = actionsGlass.borderStroke ?: cardBorder,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (actionsGlass.fillBrush != null) {
                                    Modifier.background(actionsGlass.fillBrush, RoundedCornerShape(22.dp))
                                } else Modifier
                            )
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            MenuGridActionItem(
                                icon = if (isBookmarked) Icons.Outlined.BookmarkAdded else Icons.Outlined.BookmarkAdd,
                                label = if (isBookmarked) tr("Salvo", "Saved") else tr("Salvar", "Save"),
                                tint = if (isBookmarked) activeIconTint else primaryText,
                                textColor = if (isBookmarked) activeIconTint else primaryText,
                                onClick = onToggleBookmark,
                                modifier = Modifier.weight(1f),
                                testTag = "menu_bookmark"
                            )
                            MenuGridActionItem(
                                icon = Icons.Outlined.Share,
                                label = tr("Enviar", "Share"),
                                tint = primaryText,
                                textColor = primaryText,
                                onClick = onShare,
                                modifier = Modifier.weight(1f),
                                testTag = "menu_share"
                            )
                            MenuGridActionItem(
                                icon = Icons.Outlined.Bookmarks,
                                label = tr("Favoritos", "Bookmarks"),
                                tint = primaryText,
                                textColor = primaryText,
                                onClick = onOpenBookmarks,
                                modifier = Modifier.weight(1f),
                                testTag = "menu_bookmarks"
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            MenuGridActionItem(
                                icon = Icons.Outlined.Translate,
                                label = tr("Traduzir", "Translate"),
                                tint = primaryText,
                                textColor = primaryText,
                                onClick = onTranslatePage,
                                modifier = Modifier.weight(1f)
                            )
                            MenuGridActionItem(
                                icon = Icons.AutoMirrored.Outlined.MenuBook,
                                label = tr("Leitura", "Reader"),
                                tint = if (readerOn) activeIconTint else primaryText,
                                textColor = if (readerOn) activeIconTint else primaryText,
                                onClick = onToggleReaderMode,
                                modifier = Modifier.weight(1f)
                            )
                            MenuGridActionItem(
                                icon = Icons.Outlined.DesktopWindows,
                                label = tr("Computador", "Desktop"),
                                tint = if (desktopOn) activeIconTint else primaryText,
                                textColor = if (desktopOn) activeIconTint else primaryText,
                                onClick = onToggleDesktopMode,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuLibraryTile(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    iconTint: Color,
    border: BorderStroke?,
    badgeCount: Int = 0,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    val interaction = remember { MutableInteractionSource() }
    val glass = com.example.ui.components.rememberVelaGlassStyle(
        fallbackColor = containerColor,
        isHighlighted = false,
        strong = true
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = glass.containerColor,
        border = glass.borderStroke ?: border,
        interactionSource = interaction,
        modifier = modifier
            .height(74.dp)
            .pressScale(interaction, 0.95f)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (glass.fillBrush != null) Modifier.background(glass.fillBrush, RoundedCornerShape(20.dp))
                    else Modifier
                )
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
                if (badgeCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MenuGridActionItem(
    icon: ImageVector,
    label: String,
    tint: Color,
    textColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            )
            .pressScale(interaction, 0.95f)
            .padding(horizontal = 8.dp)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MenuFooterAction(
    icon: ImageVector,
    label: String,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            )
            .pressScale(interaction, 0.95f)
            .padding(horizontal = 4.dp)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
