package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CookiePolicy
import com.example.data.UrlUtils
import com.example.data.UserSettings
import com.example.ui.components.ThemeToggleButton
import com.example.ui.components.pressScale
import com.example.ui.i18n.isEnglishUi
import com.example.ui.i18n.tr
import com.example.ui.theme.RedHatMono
import com.example.ui.theme.VelaRoseIcon
import com.example.ui.theme.VelaRoseSoft
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PrivacyScreen(
    settings: UserSettings,
    cacheSizeBytes: Long,
    sessionBlockedAds: Long,
    adBlockUpdating: Boolean,
    onRefreshCacheSize: () -> Unit,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onClearAllData: () -> Unit,
    onSetBlockTrackers: (Boolean) -> Unit,
    onSetAutoUpdateAdBlock: (Boolean) -> Unit,
    onRefreshAdBlockLists: () -> Unit,
    onAddAllowlistDomain: (String) -> Unit,
    onRemoveAllowlistDomain: (String) -> Unit,
    onSetHttpsOnly: (Boolean) -> Unit,
    onSetAppLock: (Boolean) -> Unit,
    onSetCookiePolicy: (CookiePolicy) -> Unit
) {
    BackHandler { onBack() }

    LaunchedEffect(Unit) { onRefreshCacheSize() }

    var showClearDialog by remember { mutableStateOf(false) }
    var showAddDomainDialog by remember { mutableStateOf(false) }
    var newDomainText by remember { mutableStateOf("") }

    val screenTones = com.example.ui.theme.rememberVelaScreenTones()
    val screenBg = screenTones.screenBackground
    val cardColor = screenTones.cardBackground

    val isEnglish = isEnglishUi()
    val lastUpdatedLabel = remember(settings.adBlockLastUpdatedMs, isEnglish) {
        if (settings.adBlockLastUpdatedMs <= 0L) {
            if (isEnglish) "Built-in filter lists active" else "Listas integradas ativas"
        } else {
            val locale = Locale.forLanguageTag(if (isEnglish) "en-US" else "pt-BR")
            val pattern = if (isEnglish) "MM/dd HH:mm" else "dd/MM HH:mm"
            val fmt = SimpleDateFormat(pattern, locale)
            if (isEnglish) "Updated on ${fmt.format(Date(settings.adBlockLastUpdatedMs))}"
            else "Atualizado em ${fmt.format(Date(settings.adBlockLastUpdatedMs))}"
        }
    }
    val sortedAllowlist = remember(settings.adBlockAllowlist) {
        settings.adBlockAllowlist.sorted()
    }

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
                modifier = Modifier.pressScale(backInteraction, 0.90f)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = tr("Voltar", "Back"),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = tr("Privacidade e segurança", "Privacy & security"),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            ThemeToggleButton(themeMode = settings.themeMode, onToggle = onToggleTheme)
            Spacer(modifier = Modifier.width(6.dp))
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Live AdBlock Session & Total Counter Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (settings.blockTrackers) {
                                    tr("Bloqueador EasyList + EasyPrivacy", "EasyList + EasyPrivacy blocker")
                                } else {
                                    tr("Bloqueador desativado", "Ad blocker disabled")
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = lastUpdatedLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AdBlockStatPill(
                            label = tr("Nesta sessão", "This session"),
                            value = sessionBlockedAds.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        AdBlockStatPill(
                            label = tr("Total", "Total"),
                            value = settings.totalBlockedTrackers.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        AdBlockStatPill(
                            label = tr("Regras", "Rules"),
                            value = formatRuleCount(settings.adBlockRulesCount),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Clear browsing data card with real cache size
            Surface(
                onClick = { showClearDialog = true },
                shape = RoundedCornerShape(24.dp),
                color = VelaRoseSoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteSweep,
                        contentDescription = null,
                        tint = VelaRoseIcon,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Limpar dados de navegação", "Clear browsing data"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = VelaRoseIcon
                        )
                        Text(
                            text = tr(
                                "Histórico, cookies e cache (${UrlUtils.formatBytes(cacheSizeBytes)})",
                                "History, cookies & cache (${UrlUtils.formatBytes(cacheSizeBytes)})"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = VelaRoseIcon.copy(alpha = 0.85f)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = VelaRoseIcon
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = tr("Bloqueio de anúncios e filtros", "Ad blocking & filters"),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cardColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    PrivacyCheckRow(
                        title = tr("Bloquear anúncios e rastreadores", "Block ads and trackers"),
                        subtitle = tr(
                            "Bloqueia banners, pop-ups e scripts antes de carregar",
                            "Blocks banners, pop-ups and scripts before they load"
                        ),
                        checked = settings.blockTrackers,
                        onToggle = { onSetBlockTrackers(!settings.blockTrackers) },
                        testTag = "privacy_adblock_toggle"
                    )
                    PrivacyCheckRow(
                        title = tr("Atualizar listas automaticamente", "Auto-update filter lists"),
                        subtitle = tr(
                            "Mantém EasyList e EasyPrivacy atualizadas a cada 24h",
                            "Keeps EasyList and EasyPrivacy updated every 24h"
                        ),
                        checked = settings.autoUpdateAdBlockLists,
                        onToggle = { onSetAutoUpdateAdBlock(!settings.autoUpdateAdBlockLists) },
                        testTag = "privacy_adblock_autoupdate_toggle"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = !adBlockUpdating, onClick = onRefreshAdBlockLists)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("privacy_adblock_update_now"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (adBlockUpdating) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (adBlockUpdating) {
                                    tr("Atualizando listas...", "Updating lists...")
                                } else {
                                    tr("Atualizar listas agora", "Update lists now")
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = tr(
                                    "Baixa filtros de rede de EasyList e EasyPrivacy",
                                    "Downloads EasyList and EasyPrivacy network filters"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr("Lista de permissões (sites liberados)", "Allowlist (allowed sites)"),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = {
                        newDomainText = ""
                        showAddDomainDialog = true
                    },
                    modifier = Modifier.testTag("privacy_allowlist_add_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(tr("Adicionar", "Add"))
                }
            }
            Spacer(modifier = Modifier.height(6.dp))

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cardColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (sortedAllowlist.isEmpty()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = tr("Nenhum site liberado", "No allowed sites"),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = tr(
                                "Adicione domínios onde você deseja permitir anúncios.",
                                "Add domains where you want to allow ads."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        sortedAllowlist.forEach { domain ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Public,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = domain,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = RedHatMono),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onRemoveAllowlistDomain(domain) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = tr(
                                            "Remover $domain da lista de permissões",
                                            "Remove $domain from allowlist"
                                        ),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = tr("Segurança da conexão", "Connection security"),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cardColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    PrivacyCheckRow(
                        title = tr("Modo somente HTTPS", "HTTPS-only mode"),
                        subtitle = tr("Converte e prioriza conexões criptografadas", "Upgrades and prioritizes encrypted connections"),
                        checked = settings.httpsOnly,
                        onToggle = { onSetHttpsOnly(!settings.httpsOnly) }
                    )
                    PrivacyCheckRow(
                        title = tr("Bloqueio do aplicativo", "App lock"),
                        subtitle = tr("Exigir biometria ou PIN ao abrir abas anônimas", "Require biometrics or PIN to open incognito tabs"),
                        checked = settings.appLockForIncognito,
                        onToggle = { onSetAppLock(!settings.appLockForIncognito) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "Cookies",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cardColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    CookieRadioRow(
                        label = tr("Bloquear cookies de terceiros", "Block third-party cookies"),
                        selected = settings.cookiePolicy == CookiePolicy.BLOCK_THIRD_PARTY,
                        onClick = { onSetCookiePolicy(CookiePolicy.BLOCK_THIRD_PARTY) }
                    )
                    CookieRadioRow(
                        label = tr("Bloquear todos os cookies", "Block all cookies"),
                        selected = settings.cookiePolicy == CookiePolicy.BLOCK_ALL,
                        onClick = { onSetCookiePolicy(CookiePolicy.BLOCK_ALL) }
                    )
                    CookieRadioRow(
                        label = tr("Permitir cookies", "Allow cookies"),
                        selected = settings.cookiePolicy == CookiePolicy.ALLOW_ALL,
                        onClick = { onSetCookiePolicy(CookiePolicy.ALLOW_ALL) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }

    if (showAddDomainDialog) {
        AlertDialog(
            onDismissRequest = { showAddDomainDialog = false },
            title = { Text(tr("Permitir anúncios em um site", "Allow ads on a site")) },
            text = {
                OutlinedTextField(
                    value = newDomainText,
                    onValueChange = { newDomainText = it },
                    label = { Text(tr("Domínio (ex: exemplo.com)", "Domain (e.g. example.com)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onAddAllowlistDomain(newDomainText)
                        showAddDomainDialog = false
                    }
                ) { Text(tr("Permitir", "Allow")) }
            },
            dismissButton = {
                TextButton(onClick = { showAddDomainDialog = false }) { Text(tr("Cancelar", "Cancel")) }
            }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(tr("Limpar dados de navegação?", "Clear browsing data?")) },
            text = {
                Text(
                    tr(
                        "Histórico, cookies, permissões de sites, cache e contador de rastreadores serão apagados.",
                        "History, cookies, site permissions, cache and tracker count will be deleted."
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onClearAllData()
                    showClearDialog = false
                }) { Text(tr("Limpar tudo", "Clear all"), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text(tr("Cancelar", "Cancel")) }
            }
        )
    }
}

@Composable
private fun AdBlockStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.28f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.80f),
                maxLines = 1
            )
        }
    }
}

private fun formatRuleCount(count: Int): String {
    return when {
        count <= 0 -> "Base"
        count >= 1000 -> String.format(Locale.US, "%.1fk", count / 1000f)
        else -> count.toString()
    }
}

@Composable
private fun PrivacyCheckRow(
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
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Icon(
            imageVector = if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = if (checked) tr("Ativado", "Enabled") else tr("Desativado", "Disabled"),
            tint = if (checked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
private fun CookieRadioRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = if (selected) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = if (selected) tr("Selecionado", "Selected") else tr("Não selecionado", "Not selected"),
            tint = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(24.dp)
        )
    }
}
