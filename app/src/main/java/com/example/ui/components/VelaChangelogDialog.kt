package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

import com.example.ui.i18n.tr

private data class UpdateNoteItem(
    val titlePt: String,
    val titleEn: String,
    val detailPt: String,
    val detailEn: String
)

private val VelaUpdateNotes = listOf(
    UpdateNoteItem(
        titlePt = "Troca de tema sem fechar o app",
        titleEn = "Switch themes without closing the app",
        detailPt = "O aplicativo permanece aberto ao mudar a cor; o ícone inicial é atualizado em segundo plano quando você sai do Vela.",
        detailEn = "The app stays open when you change colors; the launcher icon updates in the background when you leave Vela."
    ),
    UpdateNoteItem(
        titlePt = "Modo claro aprimorado",
        titleEn = "Enhanced light mode",
        detailPt = "Fundo com contraste mais forte, cartões brancos destacados e divisões mais nítidas em todos os temas.",
        detailEn = "Stronger background contrast, elevated white cards, and crisper dividers across every theme."
    ),
    UpdateNoteItem(
        titlePt = "Toques recortados e mais rápidos",
        titleEn = "Crisper, faster taps",
        detailPt = "O efeito de clique segue exatamente o formato arredondado de cada botão e o tempo de resposta foi acelerado.",
        detailEn = "Tap ripples follow each button's exact rounded shape with faster response times."
    ),
    UpdateNoteItem(
        titlePt = "Fim dos flashes e telas pretas",
        titleEn = "No more flashes or black screens",
        detailPt = "Fundo do navegador WebView sincronizado com o tema, transições mais suaves e recuperação automática se a página travar.",
        detailEn = "WebView background synced with your theme, smoother transitions, and automatic recovery if a page freezes."
    ),
    UpdateNoteItem(
        titlePt = "Pesquisa na tela inicial renovada",
        titleEn = "Redesigned home search",
        detailPt = "A mesma barra sobe junto com o teclado, o fundo escurece para destacar as sugestões redondas e o topo ganha um efeito suave de desvanecer.",
        detailEn = "The same bar rises with the keyboard, the backdrop dims to highlight rounded suggestions, and the top fades smoothly."
    ),
    UpdateNoteItem(
        titlePt = "Degradê de sombra atrás do dock",
        titleEn = "Gradient shadow behind the dock",
        detailPt = "Sombra em degradê discreto sempre que o dock de pesquisa estiver visível, tanto embaixo quanto no topo.",
        detailEn = "Subtle gradient shadow whenever the search dock is visible, at the bottom or top."
    ),
    UpdateNoteItem(
        titlePt = "Gestos no dock de navegação",
        titleEn = "Navigation dock gestures",
        detailPt = "Puxe o dock para cima para abrir o menu do Vela, puxe para baixo para fechar e arraste o destaque pelos 5 botões para navegar.",
        detailEn = "Pull the dock up to open the Vela menu, pull down to close, and tap across the 5 buttons to navigate."
    ),
    UpdateNoteItem(
        titlePt = "Sensação tátil real configurável",
        titleEn = "Configurable real haptic feedback",
        detailPt = "Vibração compatível com motores modernos e tradicionais em todos os cliques, com controle de intensidade de 0% a 100% nas Configurações.",
        detailEn = "Vibration compatible with modern and standard motors on every tap, with 0% to 100% intensity control in Settings."
    ),
    UpdateNoteItem(
        titlePt = "Voltar deslizando nas Configurações",
        titleEn = "Swipe back in Settings",
        detailPt = "Arraste para a direita na tela de Configurações para retornar rapidamente à tela anterior.",
        detailEn = "Swipe right in Settings to quickly return to the previous screen."
    ),
    UpdateNoteItem(
        titlePt = "Sugestões e recentes mais limpos",
        titleEn = "Cleaner suggestions and recents",
        detailPt = "Remoção de textos como \"Google Search\", \"google.com\" e nomes ou domínios de outros buscadores padrão.",
        detailEn = "Removed clutter like \"Google Search\", \"google.com\", and default search engine domains."
    ),
    UpdateNoteItem(
        titlePt = "Limpar cache e histórico na tela inicial",
        titleEn = "Cache clearing and home history",
        detailPt = "Botão para limpar o cache real na tela inicial e opção nas Configurações para mostrar ou ocultar o histórico no início.",
        detailEn = "Quick cache clear button on the home screen and a Settings toggle to show or hide recent pages."
    ),
    UpdateNoteItem(
        titlePt = "Novos temas e navegação contínua",
        titleEn = "New themes and seamless navigation",
        detailPt = "Temas de cores (Rosa, Lavanda, Coral e Sálvia), menu mais compacto e setas de voltar/avançar funcionando mesmo na tela inicial.",
        detailEn = "Color themes (Rose, Lavender, Coral, and Sage), compact menu, and back/forward arrows working even from the home screen."
    )
)

@Composable
fun VelaChangelogDialog(
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .testTag("changelog_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Novidades da atualização", "What's new"),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = tr("Confira tudo o que foi melhorado no Vela", "See everything improved in Vela"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VelaUpdateNotes.forEach { note ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tr(note.titlePt, note.titleEn),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = tr(note.detailPt, note.detailEn),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onDismiss,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("changelog_dismiss_button")
                ) {
                    Text(
                        text = tr("Entendi", "Got it"),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}
