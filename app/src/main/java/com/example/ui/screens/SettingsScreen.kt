package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MotionPhotosOff
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.HomePageMode
import com.example.data.SearchEngine
import com.example.data.UserSettings
import com.example.ui.components.LocalReduceAnimations
import com.example.ui.components.ThemeToggleButton
import com.example.ui.components.VelaBadge
import com.example.ui.components.VelaHaptics
import com.example.ui.components.pressScale
import com.example.ui.components.velaBlockShadow
import com.example.ui.components.velaInteractiveShadow
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.localizedDescription
import com.example.ui.i18n.localizedName
import com.example.ui.i18n.tr
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import com.example.ui.theme.VelaBrandMint
import com.example.ui.theme.VelaBrandNavy

@Composable
fun SettingsScreen(
    settings: UserSettings,
    sessionBlockedAds: Long = 0L,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenDonate: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenDownloads: () -> Unit,
    onSelectSearchEngine: (SearchEngine) -> Unit,
    onSetHomePage: (HomePageMode, String) -> Unit,
    onSetBlockTrackers: (Boolean) -> Unit,
    onSetAskSaveLocation: (Boolean) -> Unit,
    onSetNotificationsEnabled: (Boolean) -> Unit,
    onSetForceZoom: (Boolean) -> Unit,
    onSetLanguage: (String) -> Unit,
    onSetHapticStrength: (Int) -> Unit,
    onSetShowRecentHistoryOnHome: (Boolean) -> Unit,
    onSetReduceAnimations: (Boolean) -> Unit,
    onOpenDefaultBrowserSettings: () -> Unit
) {
    BackHandler { onBack() }

    var showEngineDialog by remember { mutableStateOf(false) }
    var showHomeDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }

    val screenTones = com.example.ui.theme.rememberVelaScreenTones()
    val screenBg = screenTones.screenBackground
    val cardColor = screenTones.cardBackground

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(screenBg)
                .statusBarsPadding()
        ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val backInteraction = remember { MutableInteractionSource() }
            IconButton(
                onClick = onBack,
                interactionSource = backInteraction,
                modifier = Modifier
                    .size(48.dp)
                    .let { base ->
                        if (com.example.ui.theme.LocalIsGlassTheme.current) {
                            base.background(
                                Color.White.copy(alpha = if (screenTones.isDark) 0.12f else 0.55f),
                                CircleShape
                            )
                        } else base
                    }
                    .pressScale(backInteraction, 0.90f)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = tr("Voltar", "Back"),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = tr("Configurações", "Settings"),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            ThemeToggleButton(themeMode = settings.themeMode, onToggle = onToggleTheme)
            Spacer(modifier = Modifier.width(6.dp))
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Standout Donate hero banner — glassmorphism effect (disabled when reduceAnimations is true)
            item {
                val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
                val reduceAnimations = LocalReduceAnimations.current
                val secondaryColor = MaterialTheme.colorScheme.secondary
                val primaryColor = MaterialTheme.colorScheme.primary
                val primaryContainerColor = MaterialTheme.colorScheme.primaryContainer
                val onSecondaryColor = MaterialTheme.colorScheme.onSecondary

                val solidGradient = remember(isDark, secondaryColor, primaryColor, primaryContainerColor) {
                    if (isDark) listOf(secondaryColor, primaryColor)
                    else listOf(secondaryColor, primaryContainerColor)
                }
                val glassGradient = remember(isDark, secondaryColor, primaryColor, primaryContainerColor) {
                    if (isDark) {
                        listOf(
                            secondaryColor.copy(alpha = 0.28f),
                            primaryColor.copy(alpha = 0.22f),
                            Color.White.copy(alpha = 0.08f)
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = 0.72f),
                            secondaryColor.copy(alpha = 0.30f),
                            primaryContainerColor.copy(alpha = 0.42f)
                        )
                    }
                }
                val glassBorderBrush = remember(isDark, secondaryColor) {
                    Brush.linearGradient(
                        colors = if (isDark) {
                            listOf(
                                Color.White.copy(alpha = 0.42f),
                                secondaryColor.copy(alpha = 0.26f),
                                Color.White.copy(alpha = 0.10f),
                                secondaryColor.copy(alpha = 0.22f)
                            )
                        } else {
                            listOf(
                                Color.White.copy(alpha = 0.92f),
                                secondaryColor.copy(alpha = 0.32f),
                                Color.White.copy(alpha = 0.55f)
                            )
                        }
                    )
                }
                val contentColor = when {
                    reduceAnimations && isDark -> onSecondaryColor
                    reduceAnimations -> Color.White
                    isDark -> Color.White
                    else -> MaterialTheme.colorScheme.onSurface
                }
                val badgeBg = when {
                    reduceAnimations && isDark -> contentColor.copy(alpha = 0.14f)
                    reduceAnimations -> Color.White.copy(alpha = 0.22f)
                    isDark -> Color.White.copy(alpha = 0.14f)
                    else -> Color.White.copy(alpha = 0.58f)
                }
                val badgeBorder = if (reduceAnimations) {
                    null
                } else {
                    androidx.compose.foundation.BorderStroke(
                        1.dp,
                        Color.White.copy(alpha = if (isDark) 0.28f else 0.80f)
                    )
                }
                val chipBg = when {
                    reduceAnimations && isDark -> contentColor.copy(alpha = 0.14f)
                    reduceAnimations -> Color.White.copy(alpha = 0.24f)
                    isDark -> secondaryColor.copy(alpha = 0.28f)
                    else -> secondaryColor.copy(alpha = 0.18f)
                }
                val orbColor = if (isDark) {
                    secondaryColor.copy(alpha = 0.34f)
                } else {
                    secondaryColor.copy(alpha = 0.22f)
                }
                val highlightOrb = Color.White.copy(alpha = if (isDark) 0.16f else 0.45f)

                val heroInteraction = remember { MutableInteractionSource() }
                val iconPulse: Float
                val shimmerProgress: Float
                if (reduceAnimations) {
                    iconPulse = 1f
                    shimmerProgress = -1f
                } else {
                    val glassTransition = rememberInfiniteTransition(label = "donate_glass_motion")
                    val animatedPulse by glassTransition.animateFloat(
                        initialValue = 1f,
                        targetValue = 1.09f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "donate_icon_scale"
                    )
                    val animatedShimmer by glassTransition.animateFloat(
                        initialValue = -0.35f,
                        targetValue = 1.35f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Restart
                        ),
                        label = "donate_glass_shimmer"
                    )
                    iconPulse = animatedPulse
                    shimmerProgress = animatedShimmer
                }
                val heroShape = RoundedCornerShape(28.dp)

                Surface(
                    onClick = onOpenDonate,
                    shape = heroShape,
                    color = Color.Transparent,
                    border = if (reduceAnimations) null else androidx.compose.foundation.BorderStroke(1.2.dp, glassBorderBrush),
                    interactionSource = heroInteraction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .velaInteractiveShadow(
                            interactionSource = heroInteraction,
                            shape = heroShape,
                            restElevation = if (reduceAnimations) 8.dp else 14.dp,
                            pressedElevation = 4.dp,
                            intensity = if (reduceAnimations) 0.9f else 1.1f
                        )
                        .pressScale(heroInteraction, 0.975f)
                        .testTag("settings_donate_card")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(heroShape)
                            .background(
                                if (reduceAnimations) {
                                    Brush.linearGradient(colors = solidGradient)
                                } else {
                                    Brush.linearGradient(colors = glassGradient)
                                }
                            )
                            .drawBehind {
                                if (!reduceAnimations) {
                                    // Ambient soft refraction orbs behind the frosted glass surface
                                    drawCircle(
                                        color = orbColor,
                                        radius = size.height * 0.92f,
                                        center = Offset(size.width * 0.88f, -size.height * 0.08f)
                                    )
                                    drawCircle(
                                        color = highlightOrb,
                                        radius = size.height * 0.62f,
                                        center = Offset(size.width * 0.12f, size.height * 1.08f)
                                    )
                                    // Subtle top specular reflection band
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                Color.White.copy(alpha = if (isDark) 0.18f else 0.42f),
                                                Color.Transparent
                                            ),
                                            startY = 0f,
                                            endY = size.height * 0.48f
                                        )
                                    )
                                    // Gentle diagonal glass sheen sweep
                                    val sheenCenter = size.width * shimmerProgress
                                    val sheenHalf = size.width * 0.24f
                                    drawRect(
                                        brush = Brush.linearGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color.White.copy(alpha = if (isDark) 0.12f else 0.28f),
                                                Color.Transparent
                                            ),
                                            start = Offset(sheenCenter - sheenHalf, 0f),
                                            end = Offset(sheenCenter + sheenHalf, size.height)
                                        )
                                    )
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = badgeBg,
                                border = badgeBorder,
                                modifier = Modifier.size(62.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.VolunteerActivism,
                                        contentDescription = null,
                                        tint = contentColor,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .graphicsLayer {
                                                scaleX = iconPulse
                                                scaleY = iconPulse
                                            }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = tr("Apoie o Vela", "Support Vela"),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = contentColor
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = chipBg,
                                        border = badgeBorder
                                    ) {
                                        Text(
                                            text = "Pix",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.4.sp
                                            ),
                                            color = contentColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = tr(
                                        "Ajude a manter o projeto independente e sem anúncios",
                                        "Help keep the project independent and ad-free"
                                    ),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = contentColor.copy(alpha = 0.86f)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Surface(
                                shape = CircleShape,
                                color = badgeBg,
                                border = badgeBorder,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = contentColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Navegação e visual
            item {
                val navGlass = com.example.ui.components.rememberVelaGlassStyle(fallbackColor = cardColor)
                SettingsSectionHeader(tr("Navegação e visual", "Navigation & look"))
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = navGlass.containerColor,
                    border = navGlass.borderStroke,
                    modifier = Modifier
                        .fillMaxWidth()
                        .velaBlockShadow(shape = RoundedCornerShape(24.dp), elevation = 8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .then(
                                if (navGlass.fillBrush != null) Modifier.background(navGlass.fillBrush, RoundedCornerShape(24.dp))
                                else Modifier
                            )
                            .padding(vertical = 4.dp)
                    ) {
                        SettingsRow(
                            icon = Icons.Outlined.Public,
                            title = tr("Buscador padrão", "Default search engine"),
                            subtitle = settings.searchEngine.displayName,
                            onClick = { showEngineDialog = true }
                        )
                        SettingsRow(
                            icon = Icons.Outlined.Home,
                            title = tr("Página inicial", "Home page"),
                            subtitle = if (settings.homePageMode == HomePageMode.VELA_HOME) {
                                tr("Início do Vela", "Vela Home")
                            } else {
                                settings.customHomeUrl.ifBlank { tr("URL personalizada", "Custom URL") }
                            },
                            onClick = { showHomeDialog = true }
                        )
                        SettingsRow(
                            icon = Icons.Outlined.Palette,
                            title = tr("Aparência", "Appearance"),
                            subtitle = tr(
                                "Tema, cor ${settings.accentVariant.localizedName()} e tamanho do texto",
                                "Theme, ${settings.accentVariant.localizedName()} color & text size"
                            ),
                            onClick = onOpenAppearance,
                            testTag = "settings_appearance_row"
                        )
                        SettingsToggleRow(
                            icon = Icons.Outlined.History,
                            title = tr("Histórico na tela inicial", "History on home screen"),
                            subtitle = tr("Mostrar páginas recentes ao abrir o início", "Show recent pages on the home screen"),
                            checked = settings.showRecentHistoryOnHome,
                            onToggle = { onSetShowRecentHistoryOnHome(!settings.showRecentHistoryOnHome) },
                            testTag = "settings_home_history_toggle"
                        )
                        SettingsToggleRow(
                            icon = Icons.Outlined.MotionPhotosOff,
                            title = tr("Desativar animações", "Disable animations"),
                            subtitle = tr("Transições instantâneas e máxima fluidez", "Instant transitions and maximum smoothness"),
                            checked = settings.reduceAnimations,
                            onToggle = { onSetReduceAnimations(!settings.reduceAnimations) },
                            testTag = "settings_disable_animations_toggle"
                        )
                    }
                }
            }

            // Privacidade e segurança
            item {
                val privGlass = com.example.ui.components.rememberVelaGlassStyle(fallbackColor = cardColor)
                SettingsSectionHeader(tr("Privacidade e segurança", "Privacy & security"))
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = privGlass.containerColor,
                    border = privGlass.borderStroke,
                    modifier = Modifier
                        .fillMaxWidth()
                        .velaBlockShadow(shape = RoundedCornerShape(24.dp), elevation = 8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .then(
                                if (privGlass.fillBrush != null) Modifier.background(privGlass.fillBrush, RoundedCornerShape(24.dp))
                                else Modifier
                            )
                            .padding(vertical = 4.dp)
                    ) {
                        SettingsToggleRow(
                            icon = Icons.Outlined.Security,
                            title = tr("Bloqueador de anúncios", "Ad blocker"),
                            subtitle = if (settings.blockTrackers) {
                                tr(
                                    "EasyList + EasyPrivacy • $sessionBlockedAds na sessão",
                                    "EasyList + EasyPrivacy • $sessionBlockedAds this session"
                                )
                            } else {
                                tr("Desativado", "Disabled")
                            },
                            checked = settings.blockTrackers,
                            onToggle = { onSetBlockTrackers(!settings.blockTrackers) },
                            testTag = "settings_adblock_toggle"
                        )
                        SettingsRow(
                            icon = Icons.Outlined.Security,
                            title = tr("Privacidade e filtros", "Privacy & filters"),
                            subtitle = tr(
                                "Listas, atualização automática, sites liberados e cookies",
                                "Lists, auto-update, allowlisted sites & cookies"
                            ),
                            onClick = onOpenPrivacy,
                            testTag = "settings_privacy_row"
                        )
                    }
                }
            }

            // Preferências
            item {
                val prefGlass = com.example.ui.components.rememberVelaGlassStyle(fallbackColor = cardColor)
                SettingsSectionHeader(tr("Preferências", "Preferences"))
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = prefGlass.containerColor,
                    border = prefGlass.borderStroke,
                    modifier = Modifier
                        .fillMaxWidth()
                        .velaBlockShadow(shape = RoundedCornerShape(24.dp), elevation = 8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .then(
                                if (prefGlass.fillBrush != null) Modifier.background(prefGlass.fillBrush, RoundedCornerShape(24.dp))
                                else Modifier
                            )
                            .padding(vertical = 4.dp)
                    ) {
                        SettingsRow(
                            icon = Icons.Outlined.Download,
                            title = "Downloads",
                            subtitle = tr("Pasta Downloads/Vela", "Folder Downloads/Vela"),
                            onClick = onOpenDownloads
                        )
                        SettingsRow(
                            icon = Icons.Outlined.Translate,
                            title = tr("Idioma do app", "App language"),
                            subtitle = AppLanguage.fromTag(settings.languageTag).nativeName,
                            onClick = { showLanguageDialog = true },
                            testTag = "settings_language_row"
                        )
                        SettingsToggleRow(
                            icon = Icons.Outlined.Notifications,
                            title = tr("Notificações", "Notifications"),
                            subtitle = tr("Downloads e sites permitidos", "Downloads and allowed sites"),
                            checked = settings.notificationsEnabled,
                            onToggle = { onSetNotificationsEnabled(!settings.notificationsEnabled) }
                        )
                        SettingsToggleRow(
                            icon = Icons.Outlined.AccessibilityNew,
                            title = tr("Acessibilidade", "Accessibility"),
                            subtitle = tr("Forçar zoom em qualquer página", "Force zoom on any page"),
                            checked = settings.forceZoom,
                            onToggle = { onSetForceZoom(!settings.forceZoom) }
                        )
                        HapticStrengthRow(
                            strengthPercent = settings.hapticStrengthPercent,
                            onChange = onSetHapticStrength
                        )
                        SettingsRow(
                            icon = Icons.Outlined.OpenInBrowser,
                            title = tr("Navegador padrão", "Default browser"),
                            subtitle = tr("Configurar nos ajustes do Android", "Set in Android settings"),
                            onClick = onOpenDefaultBrowserSettings
                        )
                    }
                }
            }

            // Sobre
            item {
                val aboutGlass = com.example.ui.components.rememberVelaGlassStyle(fallbackColor = cardColor)
                SettingsSectionHeader(tr("Sobre", "About"))
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = aboutGlass.containerColor,
                    border = aboutGlass.borderStroke,
                    modifier = Modifier
                        .fillMaxWidth()
                        .velaBlockShadow(shape = RoundedCornerShape(24.dp), elevation = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .then(
                                if (aboutGlass.fillBrush != null) Modifier.background(aboutGlass.fillBrush, RoundedCornerShape(24.dp))
                                else Modifier
                            )
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VelaBadge(size = 46.dp)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = tr("Vela Navegador v1.1", "Vela Browser v1.1"),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = tr(
                                    "Leve, moderno e focado em privacidade",
                                    "Light, modern and privacy-focused"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = tr(
                        "Desenvolvido por Gustavo Araujo S.",
                        "Developed by Gustavo Araujo S."
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .testTag("settings_developer_credit")
                )
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
        }
    }

    if (showEngineDialog) {
        AlertDialog(
            onDismissRequest = { showEngineDialog = false },
            title = { Text(tr("Buscador padrão", "Default search engine")) },
            text = {
                Column {
                    SearchEngine.entries.forEach { engine ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onSelectSearchEngine(engine)
                                    showEngineDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = engine == settings.searchEngine,
                                onClick = {
                                    onSelectSearchEngine(engine)
                                    showEngineDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(engine.displayName, style = MaterialTheme.typography.bodyLarge)
                                Text(engine.localizedDescription(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showEngineDialog = false }) { Text(tr("Fechar", "Close")) }
            }
        )
    }

    if (showHomeDialog) {
        var mode by remember { mutableStateOf(settings.homePageMode) }
        var customUrl by remember { mutableStateOf(settings.customHomeUrl) }
        AlertDialog(
            onDismissRequest = { showHomeDialog = false },
            title = { Text(tr("Página inicial", "Home page")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { mode = HomePageMode.VELA_HOME },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = mode == HomePageMode.VELA_HOME, onClick = { mode = HomePageMode.VELA_HOME })
                        Text(tr("Início do Vela", "Vela Home"))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { mode = HomePageMode.CUSTOM_URL },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = mode == HomePageMode.CUSTOM_URL, onClick = { mode = HomePageMode.CUSTOM_URL })
                        Text(tr("Endereço personalizado", "Custom address"))
                    }
                    if (mode == HomePageMode.CUSTOM_URL) {
                        OutlinedTextField(
                            value = customUrl,
                            onValueChange = { customUrl = it },
                            label = { Text("https://...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSetHomePage(mode, customUrl)
                    showHomeDialog = false
                }) { Text(tr("Salvar", "Save")) }
            },
            dismissButton = {
                TextButton(onClick = { showHomeDialog = false }) { Text(tr("Cancelar", "Cancel")) }
            }
        )
    }

    if (showLanguageDialog) {
        val currentLang = AppLanguage.fromTag(settings.languageTag)
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text(tr("Idioma do app", "App language")) },
            text = {
                Column {
                    AppLanguage.entries.forEach { lang ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onSetLanguage(lang.tag)
                                    showLanguageDialog = false
                                }
                                .padding(vertical = 8.dp)
                                .testTag("language_option_${lang.tag}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = currentLang == lang,
                                onClick = {
                                    onSetLanguage(lang.tag)
                                    showLanguageDialog = false
                                }
                            )
                            Text(lang.nativeName)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) { Text(tr("Fechar", "Close")) }
            }
        )
    }
}

@Composable
private fun SettingsSectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String = ""
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit,
    testTag: String = ""
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            imageVector = if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = if (checked) tr("Ativado", "Enabled") else tr("Desativado", "Disabled"),
            tint = if (checked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
private fun HapticStrengthRow(
    strengthPercent: Int,
    onChange: (Int) -> Unit
) {
    var localPercent by remember { mutableIntStateOf(strengthPercent) }
    LaunchedEffect(strengthPercent) {
        localPercent = strengthPercent
    }
    val supported = remember { VelaHaptics.isSupported() }
    val levelLabel = when {
        !supported -> tr("Indisponível neste aparelho", "Unavailable on this device")
        localPercent == 0 -> tr("Desativada", "Disabled")
        localPercent <= 35 -> tr("Suave • $localPercent%", "Light • $localPercent%")
        localPercent <= 70 -> tr("Média • $localPercent%", "Medium • $localPercent%")
        else -> tr("Forte • $localPercent%", "Strong • $localPercent%")
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Vibration,
                contentDescription = null,
                tint = if (localPercent > 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr("Sensação tátil", "Haptic feedback"),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = levelLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "0%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = localPercent.toFloat(),
                onValueChange = { raw ->
                    val snapped = ((raw / 10f).roundToInt() * 10).coerceIn(0, 100)
                    if (snapped != localPercent) {
                        localPercent = snapped
                        onChange(snapped)
                        if (snapped > 0) VelaHaptics.click(snapped)
                    }
                },
                valueRange = 0f..100f,
                steps = 9,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
                    .testTag("settings_haptic_slider")
            )
            Text(
                text = "100%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
