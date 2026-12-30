package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.UserSettings
import com.example.ui.components.ThemeToggleButton
import com.example.ui.components.pressScale
import com.example.ui.components.velaBlockShadow
import com.example.ui.components.velaInteractiveShadow
import com.example.ui.i18n.VelaLang
import com.example.ui.i18n.tr
import com.example.ui.theme.RedHatMono
import kotlinx.coroutines.delay

private const val VELA_PIX_KEY = "916c5a78-6f92-48ca-84fc-4673826d7edd"

@Composable
fun DonateScreen(
    settings: UserSettings,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var keyCopied by remember { mutableStateOf(false) }

    LaunchedEffect(keyCopied) {
        if (keyCopied) {
            delay(2500L)
            keyCopied = false
        }
    }

    val copyPixKey = {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard?.setPrimaryClip(ClipData.newPlainText(VelaLang.tr("Chave Pix Vela", "Vela Pix key"), VELA_PIX_KEY))
        keyCopied = true
        Toast.makeText(context, VelaLang.tr("Chave Pix copiada", "Pix key copied"), Toast.LENGTH_SHORT).show()
    }

    val screenTones = com.example.ui.theme.rememberVelaScreenTones()
    val screenBg = screenTones.screenBackground
    val cardColor = screenTones.cardBackground
    val innerKeyBg = screenTones.innerWell

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar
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
                        .pressScale(backInteraction, 0.90f)
                        .testTag("donate_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = tr("Voltar", "Back"),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                ThemeToggleButton(themeMode = settings.themeMode, onToggle = onToggleTheme)
                Spacer(modifier = Modifier.width(6.dp))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
                val badgeGradient = if (isDark) {
                    listOf(
                        MaterialTheme.colorScheme.secondary,
                        MaterialTheme.colorScheme.primary
                    )
                } else {
                    listOf(
                        MaterialTheme.colorScheme.secondary,
                        MaterialTheme.colorScheme.primaryContainer
                    )
                }
                val badgeIconColor = if (isDark) MaterialTheme.colorScheme.onSecondary else Color.White
                val badgeOrbColor = if (isDark) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.16f)
                val badgeShape = RoundedCornerShape(26.dp)
                val pulseTransition = rememberInfiniteTransition(label = "pix_icon_pulse")
                val iconPulse by pulseTransition.animateFloat(
                    initialValue = 1f,
                    targetValue = 1.09f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "pix_icon_scale"
                )

                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .velaBlockShadow(shape = badgeShape, elevation = 14.dp, intensity = 1.2f)
                        .clip(badgeShape)
                        .background(Brush.linearGradient(colors = badgeGradient))
                        .drawBehind {
                            drawCircle(
                                color = badgeOrbColor,
                                radius = size.height * 0.58f,
                                center = Offset(size.width * 0.85f, size.height * 0.12f)
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolunteerActivism,
                        contentDescription = null,
                        tint = badgeIconColor,
                        modifier = Modifier
                            .size(42.dp)
                            .graphicsLayer {
                                scaleX = iconPulse
                                scaleY = iconPulse
                            }
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = tr("Apoie o Vela", "Support Vela"),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = tr(
                        "O Vela é um projeto independente, feito sem anúncios ou venda de dados. Se quiser contribuir, use a chave Pix abaixo.",
                        "Vela is an independent project, built with no ads or data selling. If you would like to contribute, use the Pix key below."
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(28.dp))

                // Pix key card
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = cardColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .velaBlockShadow(shape = RoundedCornerShape(26.dp), elevation = 10.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.QrCode2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr("Chave Pix aleatória", "Random Pix key"),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = innerKeyBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SelectionContainer {
                                Text(
                                    text = VELA_PIX_KEY,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = RedHatMono,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 14.dp)
                                        .testTag("pix_key_text")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        val copyInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = copyPixKey,
                            interactionSource = copyInteraction,
                            shape = RoundedCornerShape(28.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (keyCopied) MaterialTheme.colorScheme.secondaryContainer
                                else MaterialTheme.colorScheme.primary,
                                contentColor = if (keyCopied) MaterialTheme.colorScheme.onSecondaryContainer
                                else MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .velaInteractiveShadow(
                                    interactionSource = copyInteraction,
                                    shape = RoundedCornerShape(28.dp),
                                    restElevation = 8.dp,
                                    pressedElevation = 2.dp
                                )
                                .pressScale(copyInteraction, 0.96f)
                                .testTag("copy_pix_key_button")
                        ) {
                            Icon(
                                imageVector = if (keyCopied) Icons.Rounded.Check else Icons.Outlined.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (keyCopied) tr("Chave copiada", "Key copied") else tr("Copiar chave", "Copy key"),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Instructions card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = cardColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .velaBlockShadow(shape = RoundedCornerShape(24.dp), elevation = 7.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.AccountBalance,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr("Como fazer o Pix", "How to send via Pix"),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        PixStepRow(number = "1", text = tr("Toque em \"Copiar chave\" acima.", "Tap \"Copy key\" above."))
                        PixStepRow(number = "2", text = tr("Abra o app do seu banco e acesse a área Pix.", "Open your banking app and go to Pix."))
                        PixStepRow(
                            number = "3",
                            text = tr(
                                "Escolha transferir por chave, cole a chave copiada, escolha o valor desejado e conclua o pagamento no app do banco.",
                                "Choose transfer by key, paste the copied key, pick the amount and complete the payment in your banking app."
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Honest transparency note (no automatic thank-you / no payment confirmation)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tr(
                            "O Vela não processa nem confirma pagamentos automaticamente. A doação é feita somente no aplicativo do seu banco.",
                            "Vela does not process or confirm payments automatically. Donations are made solely in your banking app."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun PixStepRow(number: String, text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}
