package com.example.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BrowserTab
import com.example.data.PermissionDecision
import com.example.data.SitePermissions
import com.example.data.UrlUtils
import com.example.data.UserSettings
import com.example.ui.components.ThemeToggleButton
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.tr
import com.example.ui.theme.VelaBrandMint
import com.example.ui.theme.VelaBrandNavy
import com.example.ui.theme.VelaRoseIcon
import com.example.ui.theme.VelaRoseSoft

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteSecuritySheet(
    tab: BrowserTab,
    settings: UserSettings,
    permissions: SitePermissions,
    sessionBlockedAds: Long,
    isSiteAllowlisted: Boolean,
    onToggleAllowlistSite: (String) -> Unit,
    onDismiss: () -> Unit,
    onToggleTheme: () -> Unit,
    onUpdatePermission: (String, (SitePermissions) -> SitePermissions) -> Unit,
    onClearSiteData: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val homeFallback = tr("Início do Vela", "Vela Home")
    val domain = UrlUtils.extractDomain(tab.url).ifBlank { homeFallback }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (tab.isSecure) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.errorContainer
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (tab.isSecure) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                        contentDescription = null,
                        tint = if (tab.isSecure) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = domain,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (tab.isSecure) tr("Conexão segura (HTTPS)", "Secure connection (HTTPS)") else tr("Conexão não criptografada", "Unencrypted connection"),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (tab.isSecure) MaterialTheme.colorScheme.secondary
                        else MaterialTheme.colorScheme.error
                    )
                }
                ThemeToggleButton(themeMode = settings.themeMode, onToggle = onToggleTheme)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Real protection card
            val protBg = MaterialTheme.colorScheme.primaryContainer
            val protText = MaterialTheme.colorScheme.onPrimaryContainer
            val protAccent = MaterialTheme.colorScheme.secondaryContainer
            val protBadgeBg = androidx.compose.ui.graphics.lerp(protBg, MaterialTheme.colorScheme.secondary, 0.35f)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = protBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = protAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = when {
                                !settings.blockTrackers -> tr("Proteção pausada", "Protection paused")
                                isSiteAllowlisted -> tr("Anúncios permitidos neste site", "Ads allowed on this site")
                                else -> tr("Proteção Vela ativa", "Vela protection active")
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = protText,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = CircleShape,
                            color = protBadgeBg
                        ) {
                            Text(
                                text = tr(
                                    "${tab.blockedTrackersOnPage} pág • $sessionBlockedAds sessão",
                                    "${tab.blockedTrackersOnPage} page • $sessionBlockedAds session"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = protAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    val certText = when {
                        tab.isSecure && !tab.certIssuer.isNullOrBlank() ->
                            tr(
                                "Certificado válido emitido por ${tab.certIssuer}. ",
                                "Valid certificate issued by ${tab.certIssuer}. "
                            )
                        tab.isSecure ->
                            tr("Conexão HTTPS ativa. ", "Active HTTPS connection. ")
                        else ->
                            tr("Este endereço não utiliza HTTPS. ", "This address does not use HTTPS. ")
                    } + when {
                        !settings.blockTrackers -> tr(
                            "O bloqueador de anúncios está desativado nas configurações.",
                            "Ad blocker is turned off in settings."
                        )
                        isSiteAllowlisted -> tr(
                            "Este domínio está na lista de permissões.",
                            "This domain is in the allowlist."
                        )
                        else -> tr(
                            "Anúncios, pop-ups e rastreadores são bloqueados antes do carregamento (EasyList + EasyPrivacy).",
                            "Ads, pop-ups, and trackers are blocked before loading (EasyList + EasyPrivacy)."
                        )
                    }
                    Text(
                        text = certText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = protText.copy(alpha = 0.85f)
                    )
                    if (tab.url.isNotBlank() && domain.contains('.')) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            onClick = { onToggleAllowlistSite(domain) },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.24f)
                        ) {
                            Text(
                                text = if (isSiteAllowlisted) tr("Reativar bloqueio neste site", "Re-enable blocking on this site") else tr("Permitir anúncios neste site", "Allow ads on this site"),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = protText,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = tr("Permissões deste site", "Site permissions"),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    SitePermRow(
                        icon = Icons.Outlined.LocationOn,
                        label = tr("Localização", "Location"),
                        decision = permissions.location,
                        onToggle = {
                            onUpdatePermission(domain) { p ->
                                p.copy(location = nextDecision(p.location))
                            }
                        }
                    )
                    SitePermRow(
                        icon = Icons.Outlined.Videocam,
                        label = tr("Câmera", "Camera"),
                        decision = permissions.camera,
                        onToggle = {
                            onUpdatePermission(domain) { p ->
                                p.copy(camera = nextDecision(p.camera))
                            }
                        }
                    )
                    SitePermRow(
                        icon = Icons.Outlined.Mic,
                        label = tr("Microfone", "Microphone"),
                        decision = permissions.microphone,
                        onToggle = {
                            onUpdatePermission(domain) { p ->
                                p.copy(microphone = nextDecision(p.microphone))
                            }
                        }
                    )
                    SitePermRow(
                        icon = Icons.Outlined.Notifications,
                        label = tr("Notificações", "Notifications"),
                        decision = permissions.notifications,
                        onToggle = {
                            onUpdatePermission(domain) { p ->
                                p.copy(notifications = nextDecision(p.notifications))
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("Cookies e armazenamento", "Cookies and storage"),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = tr("Remove cookies e dados locais do WebView", "Removes cookies and local WebView data"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    onClick = onClearSiteData,
                    shape = CircleShape,
                    color = VelaRoseSoft
                ) {
                    Text(
                        text = tr("Limpar dados", "Clear data"),
                        style = MaterialTheme.typography.labelLarge,
                        color = VelaRoseIcon,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun SitePermRow(
    icon: ImageVector,
    label: String,
    decision: PermissionDecision,
    onToggle: () -> Unit
) {
    val allowed = decision == PermissionDecision.ALLOW
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (allowed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            val decisionText = decision.localizedLabel()
            Text(text = label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = decisionText,
                style = MaterialTheme.typography.bodySmall,
                color = if (allowed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = if (allowed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = decision.localizedLabel(),
            tint = if (allowed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(24.dp)
        )
    }
}

private fun nextDecision(current: PermissionDecision): PermissionDecision =
    if (current == PermissionDecision.ALLOW) PermissionDecision.BLOCK else PermissionDecision.ALLOW
