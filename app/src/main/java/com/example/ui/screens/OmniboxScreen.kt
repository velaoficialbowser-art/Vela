package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.example.data.BrowserTab
import com.example.data.HistoryEntity
import com.example.data.UserSettings
import com.example.ui.components.VelaStackedSuggestionsList
import com.example.ui.components.VelaTopSearchPill
import com.example.ui.components.buildVelaSuggestionItems
import com.example.ui.components.rememberVelaSearchOverlayColors
import com.example.ui.i18n.isEnglishUi
import com.example.ui.i18n.tr

@Composable
fun OmniboxScreen(
    initialText: String,
    isIncognito: Boolean,
    settings: UserSettings,
    history: List<HistoryEntity>,
    tabs: List<BrowserTab>,
    searchSuggestions: List<String>,
    onQueryChange: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onSubmit: (String) -> Unit,
    onSwitchToTab: (String) -> Unit,
    onVoiceSearch: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val overlayColors = rememberVelaSearchOverlayColors(isDark = isDark)

    var input by remember(initialText) {
        mutableStateOf(
            TextFieldValue(
                text = initialText,
                selection = TextRange(0, initialText.length)
            )
        )
    }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        visible = true
        withFrameNanos { }
        runCatching { focusRequester.requestFocus() }
        keyboardController?.show()
    }

    val isEnglish = isEnglishUi()
    val trimmedQuery = input.text.trim()
    val suggestionItems = remember(trimmedQuery, isIncognito, history, searchSuggestions, tabs, isEnglish) {
        buildVelaSuggestionItems(
            trimmedQuery = trimmedQuery,
            isIncognito = isIncognito,
            history = history,
            searchSuggestions = searchSuggestions,
            openTabs = tabs
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(overlayColors.overlayBackground)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .imePadding()
                .padding(top = 10.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { }
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                VelaTopSearchPill(
                    value = input,
                    placeholder = tr("Pesquisar ou digitar endereço", "Search or enter address"),
                    isIncognito = isIncognito,
                    isDark = isDark,
                    containerColor = overlayColors.pillColor,
                    textColor = overlayColors.textColor,
                    subTextColor = overlayColors.subTextColor,
                    accentColor = overlayColors.accentColor,
                    borderColor = overlayColors.pillBorderColor,
                    focusRequester = focusRequester,
                    onValueChange = { next ->
                        input = next
                        onQueryChange(next.text)
                    },
                    onSubmit = { q ->
                        keyboardController?.hide()
                        onSubmit(q)
                    },
                    onVoiceSearch = {
                        keyboardController?.hide()
                        onVoiceSearch()
                    },
                    inputTestTag = "omnibox_input"
                )
            }

            if (visible && suggestionItems.isNotEmpty()) {
                VelaStackedSuggestionsList(
                    items = suggestionItems,
                    typedQuery = trimmedQuery,
                    isIncognito = isIncognito,
                    isDark = isDark,
                    textColor = overlayColors.textColor,
                    subTextColor = overlayColors.subTextColor,
                    accentColor = overlayColors.accentColor,
                    overlayColors = overlayColors,
                    revealReady = visible,
                    maxHeight = null,
                    onSubmitQuery = { q ->
                        keyboardController?.hide()
                        onSubmit(q)
                    },
                    onFillQuery = { filled ->
                        input = TextFieldValue(filled, TextRange(filled.length))
                        onQueryChange(filled)
                    },
                    onSwitchToTab = { tabId ->
                        keyboardController?.hide()
                        onSwitchToTab(tabId)
                    }
                )
            }
        }
    }
}
