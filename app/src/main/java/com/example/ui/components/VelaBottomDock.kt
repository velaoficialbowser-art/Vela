package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.tr
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Square full-width 5-button navigation dock shared identically across HomeScreen, inline search,
 * and active browsing (BrowserScreen). The search/address bar lives fixed at the top of the screen
 * during active search and browsing so the dock stays compact, square, and rock-steady at the bottom.
 */
@Composable
fun VelaUnifiedBottomDock(
    isHomeMode: Boolean,
    isIncognito: Boolean,
    isTop: Boolean = false,
    addressText: String,
    isSecure: Boolean = true,
    isLoading: Boolean = false,
    progress: Float = 0f,
    canGoBack: Boolean,
    canGoForward: Boolean,
    tabCount: Int,
    isMenuOpen: Boolean = false,
    isInlineEditing: Boolean = false,
    searchValue: TextFieldValue = TextFieldValue(""),
    onSearchValueChange: (TextFieldValue) -> Unit = {},
    onSearchSubmit: (String) -> Unit = {},
    onActivateInlineSearch: (() -> Unit)? = null,
    onDismissInlineSearch: () -> Unit = {},
    searchFocusRequester: FocusRequester? = null,
    onOpenOmnibox: () -> Unit,
    onVoiceSearch: () -> Unit = {},
    onOpenSecurity: () -> Unit = {},
    onReloadOrStop: () -> Unit = {},
    onBack: () -> Unit,
    onForward: () -> Unit,
    onHome: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenMenu: () -> Unit,
    applyNavBarPadding: Boolean = true,
    showDragHandle: Boolean = true,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val dockLift = LocalVelaDockLift.current
    val dockScope = rememberCoroutineScope()
    val dockDensity = LocalDensity.current

    val fusedWithMenu = !isTop && (isMenuOpen || dockLift.progress > 0.04f)

    val isGlassTheme = com.example.ui.theme.LocalIsGlassTheme.current
    val containerColor = when {
        isGlassTheme -> Color.Black
        isDark -> MaterialTheme.colorScheme.surfaceContainer
        else -> MaterialTheme.colorScheme.surfaceContainerLowest
    }
    val textColor = MaterialTheme.colorScheme.onSurface
    val accentColor = MaterialTheme.colorScheme.secondary
    val activeIconTint = MaterialTheme.colorScheme.secondary
    val topDividerColor = if (isGlassTheme) {
        Color.White.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    }

    val latestMenuOpen by rememberUpdatedState(isMenuOpen)
    val latestOpenMenu by rememberUpdatedState(onOpenMenu)
    val latestDismissMenu by rememberUpdatedState(dockLift.onDismissMenu)
    val latestReduceAnimations by rememberUpdatedState(LocalReduceAnimations.current)
    val fallbackRisePx = remember(dockDensity) { with(dockDensity) { 216.dp.toPx() } }
    val maxElasticPx = remember(dockDensity) { with(dockDensity) { 20.dp.toPx() } }
    val settleJobHolder = remember { arrayOfNulls<Job>(2) } // [0]=progress, [1]=elastic

    val pullGestureModifier = if (!isTop && !isInlineEditing) {
        Modifier.pointerInput(isTop, isInlineEditing) {
            var accumulatedDragY = 0f
            var dragStartProgress = 0f
            var dragStartOpen = false
            var openedDuringDrag = false
            var lastDragDelta = 0f
            var hitElasticLimit = false

            fun launchSettle(targetProgress: Float) {
                settleJobHolder[0]?.cancel()
                val startP = dockLift.progress
                val startElastic = dockLift.elasticOvershootPx

                if (latestReduceAnimations) {
                    dockLift.progress = targetProgress
                    dockLift.elasticOvershootPx = 0f
                    return
                }

                if (startElastic != 0f) {
                    settleJobHolder[1]?.cancel()
                    settleJobHolder[1] = dockScope.launch {
                        Animatable(startElastic).animateTo(
                            targetValue = 0f,
                            animationSpec = spring(dampingRatio = 0.56f, stiffness = 480f)
                        ) {
                            dockLift.elasticOvershootPx = value
                        }
                        dockLift.elasticOvershootPx = 0f
                    }
                }

                if (kotlin.math.abs(targetProgress - startP) > 0.002f) {
                    settleJobHolder[0] = dockScope.launch {
                        Animatable(startP).animateTo(
                            targetValue = targetProgress,
                            animationSpec = spring(dampingRatio = 0.80f, stiffness = 460f)
                        ) {
                            dockLift.progress = value
                        }
                        dockLift.progress = targetProgress
                    }
                } else {
                    dockLift.progress = targetProgress
                }
            }

            detectVerticalDragGestures(
                onDragStart = {
                    settleJobHolder[0]?.cancel()
                    settleJobHolder[1]?.cancel()
                    accumulatedDragY = 0f
                    lastDragDelta = 0f
                    hitElasticLimit = false
                    dragStartOpen = latestMenuOpen
                    openedDuringDrag = false
                    dragStartProgress = dockLift.progress.coerceIn(0f, 1f)
                    dockLift.pullPreviewOffsetPx = 0f
                    dockLift.isDragging = true
                },
                onVerticalDrag = { change, dragAmount ->
                    accumulatedDragY += dragAmount
                    lastDragDelta = dragAmount
                    val effectiveOpen = dragStartOpen || openedDuringDrag || latestMenuOpen

                    if (!effectiveOpen && accumulatedDragY >= 0f) {
                        return@detectVerticalDragGestures
                    }

                    change.consume()

                    if (!effectiveOpen && accumulatedDragY < -2f) {
                        openedDuringDrag = true
                        latestOpenMenu()
                    }

                    val maxRise = if (dockLift.effectiveRisePx > 40f) {
                        dockLift.effectiveRisePx
                    } else {
                        fallbackRisePx
                    }

                    val rawProgress = dragStartProgress - (accumulatedDragY / maxRise)

                    if (rawProgress > 1f) {
                        dockLift.progress = 1f
                        if (latestReduceAnimations) {
                            dockLift.elasticOvershootPx = 0f
                        } else {
                            if (!hitElasticLimit) {
                                hitElasticLimit = true
                                VelaHaptics.tick()
                            }
                            val overPx = (rawProgress - 1f) * maxRise
                            dockLift.elasticOvershootPx = dockLift.computeElasticOvershootPx(overPx, maxElasticPx)
                        }
                    } else {
                        hitElasticLimit = false
                        dockLift.progress = rawProgress.coerceIn(0f, 1f)
                        dockLift.elasticOvershootPx = 0f
                    }
                },
                onDragEnd = {
                    dockLift.isDragging = false
                    dockLift.pullPreviewOffsetPx = 0f
                    val effectiveOpen = dragStartOpen || openedDuringDrag || latestMenuOpen

                    if (effectiveOpen) {
                        val shouldKeepOpen = when {
                            lastDragDelta < -8f && dockLift.progress > 0.14f -> true
                            lastDragDelta > 8f && dockLift.progress < 0.88f -> false
                            dragStartOpen -> dockLift.progress >= 0.64f
                            else -> dockLift.progress >= 0.34f
                        }
                        if (shouldKeepOpen) {
                            if (!dragStartOpen && !openedDuringDrag) {
                                latestOpenMenu()
                            }
                            if (!dragStartOpen) {
                                VelaHaptics.tick()
                            }
                            launchSettle(1f)
                        } else {
                            VelaHaptics.tick()
                            dockLift.elasticOvershootPx = 0f
                            latestDismissMenu()
                        }
                    } else {
                        dockLift.elasticOvershootPx = 0f
                    }

                    accumulatedDragY = 0f
                    lastDragDelta = 0f
                    openedDuringDrag = false
                },
                onDragCancel = {
                    dockLift.isDragging = false
                    dockLift.pullPreviewOffsetPx = 0f
                    val effectiveOpen = dragStartOpen || openedDuringDrag || latestMenuOpen
                    if (effectiveOpen) {
                        if (dragStartOpen) {
                            launchSettle(1f)
                        } else {
                            dockLift.elasticOvershootPx = 0f
                            latestDismissMenu()
                        }
                    } else {
                        dockLift.elasticOvershootPx = 0f
                    }
                    accumulatedDragY = 0f
                    lastDragDelta = 0f
                    openedDuringDrag = false
                }
            )
        }
    } else {
        Modifier
    }

    val dockShape = remember { RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp) }
    val reduceAnimations = LocalReduceAnimations.current
    val density = LocalDensity.current
    val topShadowHeightPx = remember(density) { with(density) { 20.dp.toPx() } }
    val bottomShadowHeightPx = remember(density) { with(density) { 28.dp.toPx() } }
    val topShadowBrush = remember(isDark, topShadowHeightPx) {
        Brush.verticalGradient(
            colors = listOf(
                Color.Black.copy(alpha = if (isDark) 0.28f else 0.12f),
                Color.Black.copy(alpha = if (isDark) 0.08f else 0.03f),
                Color.Transparent
            ),
            startY = 0f,
            endY = topShadowHeightPx
        )
    }
    val bottomShadowBrush = remember(isDark, bottomShadowHeightPx) {
        Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                Color.Black.copy(alpha = if (isDark) 0.10f else 0.03f),
                Color.Black.copy(alpha = if (isDark) 0.30f else 0.10f)
            ),
            startY = 0f,
            endY = bottomShadowHeightPx
        )
    }

    // Soft feathered vertical gradient shadow + crisp hairline edge along the dock
    val dockShadowModifier = Modifier.drawBehind {
        if (isTop) {
            translate(left = 0f, top = size.height) {
                drawRect(
                    brush = topShadowBrush,
                    topLeft = Offset.Zero,
                    size = Size(size.width, topShadowHeightPx)
                )
            }
            drawLine(
                color = topDividerColor,
                start = Offset(0f, size.height - 0.5.dp.toPx()),
                end = Offset(size.width, size.height - 0.5.dp.toPx()),
                strokeWidth = 1.dp.toPx()
            )
        } else {
            translate(left = 0f, top = -bottomShadowHeightPx) {
                drawRect(
                    brush = bottomShadowBrush,
                    topLeft = Offset.Zero,
                    size = Size(size.width, bottomShadowHeightPx)
                )
            }
            if (!fusedWithMenu) {
                drawLine(
                    color = topDividerColor,
                    start = Offset(0f, 0.5.dp.toPx()),
                    end = Offset(size.width, 0.5.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
            }
            // Solid bottom skirt during pull-up rubber-band / lockstep lift so there's never a hairline gap
            drawRect(
                color = containerColor,
                topLeft = Offset(0f, size.height - 2f),
                size = Size(size.width, 48.dp.toPx())
            )
        }
    }

    Surface(
        shape = RectangleShape,
        color = containerColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .then(dockShadowModifier)
            .graphicsLayer {
                if (!isTop && dockLift.progress > 0.01f) {
                    shape = dockShape
                    clip = true
                } else {
                    shape = RectangleShape
                    clip = false
                }
            }
            .then(pullGestureModifier)
            .onSizeChanged { size ->
                if (!isTop && !isInlineEditing && size.height > 0) {
                    dockLift.dockHeightPx = size.height
                }
            }
    ) {
        Column(
            modifier = (if (isTop || !applyNavBarPadding) Modifier else Modifier.navigationBarsPadding())
                .padding(
                    start = 14.dp,
                    end = 14.dp,
                    top = 10.dp,
                    bottom = 10.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Subtle centered drag handle pill (stays at top of the rising dock, toggles menu on tap)
            if (!isTop && showDragHandle && !isInlineEditing) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.36f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onOpenMenu
                        )
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            // 5 evenly spaced navigation buttons (clean, no sliding highlight pill)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    val backInteraction = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = onBack,
                        enabled = canGoBack,
                        interactionSource = backInteraction,
                        modifier = Modifier
                            .size(48.dp)
                            .velaGlassButton(shape = CircleShape, isHighlighted = false)
                            .clip(CircleShape)
                            .pressScale(backInteraction, 0.90f)
                            .testTag("nav_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = tr("Voltar", "Back"),
                            tint = if (canGoBack) textColor else textColor.copy(alpha = 0.34f)
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    val forwardInteraction = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = onForward,
                        enabled = canGoForward,
                        interactionSource = forwardInteraction,
                        modifier = Modifier
                            .size(48.dp)
                            .velaGlassButton(shape = CircleShape, isHighlighted = false)
                            .clip(CircleShape)
                            .pressScale(forwardInteraction, 0.90f)
                            .testTag("nav_forward_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = tr("Avançar", "Forward"),
                            tint = if (canGoForward) textColor else textColor.copy(alpha = 0.34f)
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    val homeInteraction = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = onHome,
                        interactionSource = homeInteraction,
                        modifier = Modifier
                            .size(48.dp)
                            .velaGlassButton(shape = CircleShape, isHighlighted = isHomeMode && !isMenuOpen)
                            .clip(CircleShape)
                            .pressScale(homeInteraction, 0.90f)
                            .testTag("nav_home_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Home,
                            contentDescription = tr("Início", "Home"),
                            tint = if (isHomeMode && !isMenuOpen) activeIconTint else textColor
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    TabCounterButton(
                        count = tabCount,
                        onClick = onOpenTabs,
                        contentColor = if (!isHomeMode && !isMenuOpen) activeIconTint else textColor,
                        withCircleBackground = false
                    )
                }

                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    val menuInteraction = remember { MutableInteractionSource() }
                    val menuMorph by animateFloatAsState(
                        targetValue = if (isMenuOpen) 1f else 0f,
                        animationSpec = if (reduceAnimations) {
                            androidx.compose.animation.core.snap()
                        } else {
                            tween(durationMillis = 180, easing = FastOutSlowInEasing)
                        },
                        label = "dock_menu_icon_morph"
                    )
                    IconButton(
                        onClick = onOpenMenu,
                        interactionSource = menuInteraction,
                        modifier = Modifier
                            .size(48.dp)
                            .velaGlassButton(shape = CircleShape, isHighlighted = isMenuOpen)
                            .clip(CircleShape)
                            .pressScale(menuInteraction, 0.90f)
                            .testTag("nav_menu_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.MoreVert,
                                contentDescription = if (isMenuOpen) null else tr("Menu do Vela", "Vela menu"),
                                tint = textColor,
                                modifier = Modifier.graphicsLayer {
                                    alpha = (1f - menuMorph).coerceIn(0f, 1f)
                                    rotationZ = menuMorph * 90f
                                    val s = 1f - 0.30f * menuMorph
                                    scaleX = s
                                    scaleY = s
                                }
                            )
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = if (isMenuOpen) tr("Fechar menu", "Close menu") else null,
                                tint = activeIconTint,
                                modifier = Modifier.graphicsLayer {
                                    alpha = menuMorph.coerceIn(0f, 1f)
                                    rotationZ = -90f + menuMorph * 90f
                                    val s = 0.70f + 0.30f * menuMorph
                                    scaleX = s
                                    scaleY = s
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
