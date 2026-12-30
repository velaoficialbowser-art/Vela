package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.SearchEngine
import com.example.data.UserSettings
import com.example.ui.components.VelaBadge
import com.example.ui.components.pressScale
import com.example.ui.components.velaInteractiveShadow
import com.example.ui.i18n.localizedDescription
import com.example.ui.i18n.localizedName
import com.example.ui.i18n.tr
import com.example.ui.theme.AccentColorVariant
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    settings: UserSettings,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAccentVariant: (AccentColorVariant) -> Unit,
    onSelectSearchEngine: (SearchEngine) -> Unit,
    onComplete: () -> Unit
) {
    val totalSteps = 2
    val pagerState = rememberPagerState(pageCount = { totalSteps })
    val scope = rememberCoroutineScope()
    val ctaInteraction = remember { MutableInteractionSource() }

    val screenTones = com.example.ui.theme.rememberVelaScreenTones()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(screenTones.screenBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VelaBadge(size = 40.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = tr(
                    "Etapa ${pagerState.currentPage + 1} de $totalSteps",
                    "Step ${pagerState.currentPage + 1} of $totalSteps"
                ),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onComplete,
                modifier = Modifier.testTag("onboarding_skip_button")
            ) {
                Text(
                    text = tr("Pular", "Skip"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 2-segment progress indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            repeat(totalSteps) { index ->
                val active = index <= pagerState.currentPage
                val barColor by animateColorAsState(
                    targetValue = if (active) MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.surfaceContainerHighest,
                    animationSpec = tween(250),
                    label = "step_bar_$index"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(barColor)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            when (page) {
                0 -> OnboardingColorThemeStep(
                    themeMode = settings.themeMode,
                    accentVariant = settings.accentVariant,
                    onSetThemeMode = onSetThemeMode,
                    onSetAccentVariant = onSetAccentVariant
                )
                else -> OnboardingSearchEngineStep(
                    selected = settings.searchEngine,
                    onSelect = onSelectSearchEngine
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Bottom CTA button
        Button(
            onClick = {
                if (pagerState.currentPage < totalSteps - 1) {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                } else {
                    onComplete()
                }
            },
            interactionSource = ctaInteraction,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .pressScale(ctaInteraction, 0.96f)
                .testTag("onboarding_continue_button")
        ) {
            Text(
                text = if (pagerState.currentPage < totalSteps - 1) {
                    tr("Continuar", "Continue")
                } else {
                    tr("Começar a navegar", "Start browsing")
                },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun OnboardingHeader(icon: ImageVector, title: String, subtitle: String) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(26.dp)
        )
    }
    Spacer(modifier = Modifier.height(18.dp))
    Text(
        text = title,
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onSurface
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun OnboardingColorThemeStep(
    themeMode: ThemeMode,
    accentVariant: AccentColorVariant,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAccentVariant: (AccentColorVariant) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 12.dp)
    ) {
        OnboardingHeader(
            icon = Icons.Outlined.Palette,
            title = tr("Escolha o tema de cor", "Choose your color theme"),
            subtitle = tr(
                "O modo escuro já vem ativo por padrão com o tema Rosa. Personalize como preferir — você pode mudar depois nos ajustes.",
                "Dark mode is enabled by default with the Rose theme. Customize it as you like — you can change it later in settings."
            )
        )

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = tr("Aparência", "Appearance"),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OnboardingModeCard(
                icon = Icons.Outlined.DarkMode,
                label = tr("Escuro", "Dark"),
                selected = themeMode == ThemeMode.DARK,
                onClick = { onSetThemeMode(ThemeMode.DARK) },
                modifier = Modifier.weight(1f),
                testTag = "onboarding_mode_dark"
            )
            OnboardingModeCard(
                icon = Icons.Outlined.LightMode,
                label = tr("Claro", "Light"),
                selected = themeMode == ThemeMode.LIGHT,
                onClick = { onSetThemeMode(ThemeMode.LIGHT) },
                modifier = Modifier.weight(1f),
                testTag = "onboarding_mode_light"
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = tr("Cor do Vela", "Vela accent color"),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AccentColorVariant.entries
                .filter { it != AccentColorVariant.GRAPHITE }
                .forEach { variant ->
                    OnboardingColorSwatch(
                        variant = variant,
                        selected = accentVariant == variant,
                        onClick = { onSetAccentVariant(variant) },
                        modifier = Modifier.weight(1f)
                    )
                }
        }

        Spacer(modifier = Modifier.height(10.dp))

        val graphiteSelected = accentVariant == AccentColorVariant.GRAPHITE
        val graphiteInteraction = remember { MutableInteractionSource() }
        val graphiteShape = RoundedCornerShape(18.dp)
        val screenTones = com.example.ui.theme.rememberVelaScreenTones()
        Surface(
            onClick = { onSetAccentVariant(AccentColorVariant.GRAPHITE) },
            shape = graphiteShape,
            color = if (graphiteSelected) Color(0xFF2A2A2A) else screenTones.cardBackground,
            border = if (graphiteSelected) {
                androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.secondary)
            } else {
                androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            },
            interactionSource = graphiteInteraction,
            modifier = Modifier
                .fillMaxWidth()
                .velaInteractiveShadow(
                    interactionSource = graphiteInteraction,
                    shape = graphiteShape,
                    restElevation = if (graphiteSelected) 8.dp else 4.dp,
                    pressedElevation = 1.dp
                )
                .pressScale(graphiteInteraction, 0.96f)
                .testTag("onboarding_color_graphite")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf(
                        com.example.ui.theme.GraphiteSurfaceDark,
                        com.example.ui.theme.GraphiteSurfaceContainerDark,
                        com.example.ui.theme.GraphiteSurfaceHighDark
                    ).forEach { swatchColor ->
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(swatchColor)
                                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AccentColorVariant.GRAPHITE.localizedName(),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (graphiteSelected) Color(0xFFF2F2F2) else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = tr("Tema escuro", "Dark theme"),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (graphiteSelected) Color(0xFFB8B8B8) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (graphiteSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = tr("Selecionado", "Selected"),
                        tint = Color(0xFFF2F2F2),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingModeCard(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    val screenTones = com.example.ui.theme.rememberVelaScreenTones()
    val modeGlass = com.example.ui.components.rememberVelaGlassStyle(
        fallbackColor = if (selected) MaterialTheme.colorScheme.secondaryContainer else screenTones.cardBackground,
        isHighlighted = selected
    )
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = modeGlass.containerColor,
        border = if (modeGlass.isActive) modeGlass.borderStroke else if (selected) {
            androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.secondary)
        } else null,
        interactionSource = interaction,
        modifier = modifier
            .height(58.dp)
            .pressScale(interaction, 0.96f)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (modeGlass.fillBrush != null) Modifier.background(modeGlass.fillBrush, RoundedCornerShape(20.dp))
                    else Modifier
                )
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun OnboardingColorSwatch(
    variant: AccentColorVariant,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val screenTones = com.example.ui.theme.rememberVelaScreenTones()
    val interaction = remember { MutableInteractionSource() }
    val swatchColor = Color(variant.swatchHex)
    val cardShape = RoundedCornerShape(18.dp)
    Surface(
        onClick = onClick,
        shape = cardShape,
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else screenTones.cardBackground,
        border = if (selected) {
            androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.secondary)
        } else null,
        interactionSource = interaction,
        modifier = modifier
            .velaInteractiveShadow(
                interactionSource = interaction,
                shape = cardShape,
                restElevation = if (selected) 8.dp else 4.dp,
                pressedElevation = 1.dp
            )
            .pressScale(interaction, 0.94f)
            .testTag("onboarding_color_${variant.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
                    .border(1.dp, Color.Black.copy(alpha = 0.12f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = tr("Selecionado", "Selected"),
                        tint = if (variant == AccentColorVariant.GRAPHITE) Color(0xFFF2F2F2) else Color(0xFF1A1216),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = variant.localizedName(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun OnboardingSearchEngineStep(
    selected: SearchEngine,
    onSelect: (SearchEngine) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 12.dp)
    ) {
        OnboardingHeader(
            icon = Icons.Outlined.Public,
            title = tr("Buscador padrão", "Default search engine"),
            subtitle = tr(
                "Escolha qual site fará suas pesquisas na barra de endereço.",
                "Choose which service runs your searches from the address bar."
            )
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Concise summary explaining what a default search engine is
        val screenTones = com.example.ui.theme.rememberVelaScreenTones()
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = screenTones.cardBackground,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = tr(
                        "O buscador padrão é o serviço usado automaticamente sempre que você digita palavras ou perguntas na barra de pesquisa em vez de um endereço de site. Você pode trocá-lo a qualquer momento nos ajustes.",
                        "Your default search engine is used automatically whenever you type words or questions into the search bar instead of a website address. You can change it anytime in settings."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        SearchEngine.entries.forEach { engine ->
            val isSelected = engine == selected
            val icon = when (engine) {
                SearchEngine.DUCKDUCKGO -> Icons.Outlined.Shield
                SearchEngine.GOOGLE -> Icons.Outlined.Search
                SearchEngine.STARTPAGE -> Icons.Outlined.Lock
                SearchEngine.ECOSIA -> Icons.Outlined.Eco
            }
            val interaction = remember { MutableInteractionSource() }
            Surface(
                onClick = { onSelect(engine) },
                shape = RoundedCornerShape(24.dp),
                color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer
                else screenTones.cardBackground,
                interactionSource = interaction,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .then(
                        if (isSelected) Modifier.border(
                            2.dp,
                            MaterialTheme.colorScheme.secondary,
                            RoundedCornerShape(24.dp)
                        ) else Modifier
                    )
                    .pressScale(interaction, 0.97f)
                    .testTag("engine_option_${engine.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(screenTones.iconWell),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isSelected) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = engine.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer
                            else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = engine.localizedDescription(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}
