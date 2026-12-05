package com.mewori.app.feature.dailypage.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.mewori.app.ui.theme.MeworiThemeTokens
import kotlinx.coroutines.delay

@Composable
fun NotebookNoteEditor(
    pageKey: Any,
    persistedText: String,
    isLoaded: Boolean,
    hintText: String,
    activeFontFamily: FontFamily,
    enabled: Boolean,
    linkPreviewsEnabled: Boolean,
    onPersistText: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MeworiThemeTokens.colors

    var localText by remember(pageKey) { mutableStateOf(persistedText) }
    var lastSavedText by remember(pageKey) { mutableStateOf(persistedText) }
    var hasLocalEdits by remember(pageKey) { mutableStateOf(false) }
    var debouncedPreviewText by remember(pageKey) { mutableStateOf(persistedText) }

    LaunchedEffect(pageKey, persistedText, isLoaded) {
        if (!hasLocalEdits && localText != persistedText) {
            localText = persistedText
            lastSavedText = persistedText
            debouncedPreviewText = persistedText
        }
    }

    val latestOnPersist by rememberUpdatedState(onPersistText)
    val latestLocalText by rememberUpdatedState(localText)
    val latestSavedText by rememberUpdatedState(lastSavedText)

    LaunchedEffect(pageKey, localText) {
        if (!hasLocalEdits) return@LaunchedEffect
        delay(350L)
        if (localText != lastSavedText) {
            lastSavedText = localText
            latestOnPersist(localText)
        }
    }

    LaunchedEffect(pageKey, localText) {
        if (localText == debouncedPreviewText) return@LaunchedEffect
        delay(600L)
        debouncedPreviewText = localText
    }

    DisposableEffect(pageKey) {
        onDispose {
            if (latestLocalText != latestSavedText) {
                latestOnPersist(latestLocalText)
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 52.dp, end = 20.dp, top = 20.dp, bottom = 24.dp),
        ) {
            if (localText.isEmpty()) {
                Text(
                    text = hintText,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = activeFontFamily,
                    ),
                    color = colors.inkMuted,
                )
            }
            BasicTextField(
                value = localText,
                onValueChange = { updated ->
                    hasLocalEdits = true
                    localText = updated
                },
                enabled = enabled,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = activeFontFamily,
                    color = colors.inkPrimary,
                ),
                cursorBrush = SolidColor(colors.sakuraDeep),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        LinkPreviewCards(
            noteText = debouncedPreviewText,
            allowNetworkFetch = linkPreviewsEnabled,
        )
    }
}
