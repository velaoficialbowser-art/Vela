package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.AppIconManager
import com.example.data.UserSettings
import com.example.ui.components.pressScale
import com.example.ui.components.velaBlockShadow
import com.example.ui.components.velaInteractiveShadow
import com.example.ui.i18n.localizedName
import com.example.ui.i18n.tr
import com.example.ui.theme.AccentColorVariant
import com.example.ui.theme.ThemeMode

@Composable
fun AppearanceScreen(
    settings: UserSettings,
    onBack: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAccentVariant: (AccentColorVariant) -> Unit,
    onSetTextZoom: (Int) -> Unit
) {
    BackHandler { onBack() }

    val screenTones = com.example.ui.theme.rememberVelaScreenTones()
    val screenBg = screenTones.screenBackground
    val cardColor = screenTones.cardBackground

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBg)
            .statusBarsPadding()
            .navigationBarsPadding()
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
                    .then(
                        if (com.example.ui.theme.LocalIsGlassTheme.current) {
                            Modifier.background(
                                Color.White.copy(alpha = if (screenTones.isDark) 0.12f else 0.55f),
                                CircleShape
                            )
                        } else Modifier
                    )
                    .pressScale(backInteraction, 0.90f)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = tr("Voltar", "Back"),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = tr("Aparência", "Appearance"),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text(
                text = tr("Tema do navegador", "Browser theme"),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ThemeChoiceCard(
                    icon = Icons.Outlined.LightMode,
                    label = tr("Claro", "Light"),
                    selected = settings.themeMode == ThemeMode.LIGHT,
                    onClick = { onSetThemeMode(ThemeMode.LIGHT) },
                    modifier = Modifier.weight(1f)
                )
                ThemeChoiceCard(
                    icon = Icons.Outlined.DarkMode,
                    label = tr("Escuro", "Dark"),
                    selected = settings.themeMode == ThemeMode.DARK,
                    onClick = { onSetThemeMode(ThemeMode.DARK) },
                    modifier = Modifier.weight(1f)
                )
                ThemeChoiceCard(
                    icon = Icons.Outlined.Contrast,
                    label = tr("Sistema", "System"),
                    selected = settings.themeMode == ThemeMode.SYSTEM,
                    onClick = { onSetThemeMode(ThemeMode.SYSTEM) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(30.dp))

            Text(
                text = tr("Paleta de cores", "Color palette"),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AccentColorVariant.entries
                    .filter { it != AccentColorVariant.GRAPHITE }
                    .forEach { variant ->
                        ColorVariantCard(
                            variant = variant,
                            selected = settings.accentVariant == variant,
                            onClick = { onSetAccentVariant(variant) },
                            modifier = Modifier.weight(1f)
                        )
                    }
            }

            Spacer(modifier = Modifier.height(12.dp))

            GraphiteDarkThemeCard(
                selected = settings.accentVariant == AccentColorVariant.GRAPHITE,
                onClick = { onSetAccentVariant(AccentColorVariant.GRAPHITE) }
            )

            Spacer(modifier = Modifier.height(30.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr("Tamanho do texto", "Text size"),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${settings.textZoomPercent}%",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            val zoomCardShape = RoundedCornerShape(24.dp)
            val zoomGlass = com.example.ui.components.rememberVelaGlassStyle(
                fallbackColor = cardColor,
                isHighlighted = false
            )
            Surface(
                shape = zoomCardShape,
                color = zoomGlass.containerColor,
                border = zoomGlass.borderStroke,
                modifier = Modifier
                    .fillMaxWidth()
                    .velaBlockShadow(shape = zoomCardShape, elevation = 9.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = tr(
                            "Exemplo de leitura nas páginas da web com o navegador Vela.",
                            "Sample reading text on web pages with the Vela browser."
                        ),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = (16f * (settings.textZoomPercent / 100f)).sp,
                            lineHeight = (23f * (settings.textZoomPercent / 100f)).sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Slider(
                        value = settings.textZoomPercent.toFloat(),
                        onValueChange = { onSetTextZoom(it.toInt()) },
                        valueRange = 75f..150f,
                        steps = 14,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.secondary,
                            activeTrackColor = MaterialTheme.colorScheme.secondary
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(tr("Menor", "Smaller"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(tr("Padrão", "Default"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(tr("Maior", "Larger"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeChoiceCard(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val unselectedColor = com.example.ui.theme.rememberVelaScreenTones().cardBackground
    val glass = com.example.ui.components.rememberVelaGlassStyle(
        fallbackColor = if (selected) MaterialTheme.colorScheme.secondaryContainer else unselectedColor,
        isHighlighted = selected
    )
    val shape = RoundedCornerShape(22.dp)
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        shape = shape,
        color = glass.containerColor,
        border = if (glass.isActive) glass.borderStroke else if (selected) {
            androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.secondary)
        } else null,
        interactionSource = interaction,
        modifier = modifier
            .velaInteractiveShadow(
                interactionSource = interaction,
                shape = shape,
                restElevation = if (selected) 10.dp else 6.dp,
                pressedElevation = 2.dp
            )
            .pressScale(interaction, 0.95f)
    ) {
        Column(
            modifier = Modifier
                .then(
                    if (glass.fillBrush != null) Modifier.background(glass.fillBrush, shape)
                    else Modifier
                )
                .padding(vertical = 18.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ColorVariantCard(
    variant: AccentColorVariant,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val swatch = Color(variant.swatchHex)
    val accentCheck = when (variant) {
        AccentColorVariant.LAVENDER -> Color(0xFF5D4C96)
        AccentColorVariant.ROSE -> Color(0xFF9C4166)
        AccentColorVariant.SAGE -> Color(0xFF3E6B47)
        AccentColorVariant.CORAL -> Color(0xFFB04335)
        AccentColorVariant.GRAPHITE -> Color(0xFFE6E6E6)
    }
    val unselectedColor = com.example.ui.theme.rememberVelaScreenTones().cardBackground
    val glass = com.example.ui.components.rememberVelaGlassStyle(
        fallbackColor = if (selected) MaterialTheme.colorScheme.secondaryContainer else unselectedColor,
        isHighlighted = selected
    )
    val shape = RoundedCornerShape(22.dp)
    val interaction = remember { MutableInteractionSource() }

    Surface(
        onClick = onClick,
        shape = shape,
        color = glass.containerColor,
        border = if (glass.isActive) glass.borderStroke else if (selected) {
            androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.secondary)
        } else null,
        interactionSource = interaction,
        modifier = modifier
            .velaInteractiveShadow(
                interactionSource = interaction,
                shape = shape,
                restElevation = if (selected) 10.dp else 6.dp,
                pressedElevation = 2.dp
            )
            .pressScale(interaction, 0.94f)
            .testTag("color_variant_${variant.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .then(
                    if (glass.fillBrush != null) Modifier.background(glass.fillBrush, shape)
                    else Modifier
                )
                .padding(vertical = 14.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(swatch)
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) accentCheck else accentCheck.copy(alpha = 0.25f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = tr("Selecionada", "Selected"),
                        tint = accentCheck,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = variant.localizedName(),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun GraphiteDarkThemeCard(
    selected: Boolean,
    onClick: () -> Unit
) {
    val cardColor = com.example.ui.theme.rememberVelaScreenTones().cardBackground
    val glass = com.example.ui.components.rememberVelaGlassStyle(
        fallbackColor = if (selected) Color(0xFF2A2A2A) else cardColor,
        isHighlighted = selected
    )
    val shape = RoundedCornerShape(22.dp)
    val interaction = remember { MutableInteractionSource() }
    val swatches = listOf(
        com.example.ui.theme.GraphiteSurfaceDark,
        com.example.ui.theme.GraphiteSurfaceContainerDark,
        com.example.ui.theme.GraphiteSurfaceHighDark
    )

    Surface(
        onClick = onClick,
        shape = shape,
        color = glass.containerColor,
        border = if (glass.isActive) {
            glass.borderStroke
        } else if (selected) {
            androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.secondary)
        } else {
            androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        },
        interactionSource = interaction,
        modifier = Modifier
            .fillMaxWidth()
            .velaInteractiveShadow(
                interactionSource = interaction,
                shape = shape,
                restElevation = if (selected) 10.dp else 6.dp,
                pressedElevation = 2.dp
            )
            .pressScale(interaction, 0.96f)
            .testTag("color_variant_graphite")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (glass.fillBrush != null) Modifier.background(glass.fillBrush, shape)
                    else Modifier
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                swatches.forEach { swatchColor ->
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(swatchColor)
                            .border(
                                width = 1.dp,
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(9.dp)
                            )
                    )
                }
            }
            Spacer(modifier = Modifier.size(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = AccentColorVariant.GRAPHITE.localizedName(),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) Color(0xFFF2F2F2) else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = tr("Tema escuro", "Dark theme"),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) Color(0xFFB8B8B8) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF393939)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = tr("Selecionada", "Selected"),
                        tint = Color(0xFFF2F2F2),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

