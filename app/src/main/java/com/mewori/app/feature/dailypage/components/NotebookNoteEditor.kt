package com.mewori.app.feature.dailypage.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mewori.app.ui.theme.MeworiThemeTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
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
    ruledLineSpacing: Dp = 36.dp,
) {
    val colors = MeworiThemeTokens.colors
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val bringIntoViewRequester = remember { BringIntoViewRequester() }

    var fieldValue by remember(pageKey) {
        mutableStateOf(TextFieldValue(text = persistedText, selection = TextRange(persistedText.length)))
    }
    var lastSavedText by remember(pageKey) { mutableStateOf(persistedText) }
    var hasLocalEdits by remember(pageKey) { mutableStateOf(false) }
    var debouncedPreviewText by remember(pageKey) { mutableStateOf(persistedText) }
    var lastLayoutResult by remember(pageKey) { mutableStateOf<TextLayoutResult?>(null) }

    LaunchedEffect(pageKey, persistedText, isLoaded) {
        if (!hasLocalEdits && fieldValue.text != persistedText) {
            fieldValue = TextFieldValue(text = persistedText, selection = TextRange(persistedText.length))
            lastSavedText = persistedText
            debouncedPreviewText = persistedText
        }
    }

    val latestOnPersist by rememberUpdatedState(onPersistText)
    val latestLocalText by rememberUpdatedState(fieldValue.text)
    val latestSavedText by rememberUpdatedState(lastSavedText)

    LaunchedEffect(pageKey, fieldValue.text) {
        if (!hasLocalEdits) return@LaunchedEffect
        delay(350L)
        if (fieldValue.text != lastSavedText) {
            lastSavedText = fieldValue.text
            latestOnPersist(fieldValue.text)
        }
    }

    LaunchedEffect(pageKey, fieldValue.text) {
        if (fieldValue.text == debouncedPreviewText) return@LaunchedEffect
        delay(600L)
        debouncedPreviewText = fieldValue.text
    }

    DisposableEffect(pageKey) {
        onDispose {
            if (latestLocalText != latestSavedText) {
                latestOnPersist(latestLocalText)
            }
        }
    }

    val ruledLineHeightSp = with(density) { ruledLineSpacing.toSp() }
    val extraBottomPx = with(density) { 72.dp.toPx() }
    val alignedTextStyle = MaterialTheme.typography.bodyLarge.copy(
        fontFamily = activeFontFamily,
        lineHeight = ruledLineHeightSp,
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Bottom,
            trim = LineHeightStyle.Trim.None,
        ),
    )

    fun bringCursorIntoView(layout: TextLayoutResult, value: TextFieldValue) {
        val offset = value.selection.end.coerceIn(0, value.text.length)
        val cursorRect = runCatching { layout.getCursorRect(offset) }.getOrNull() ?: return
        val padded = Rect(
            left = cursorRect.left,
            top = cursorRect.top,
            right = cursorRect.right,
            bottom = cursorRect.bottom + extraBottomPx,
        )
        scope.launch {
            bringIntoViewRequester.bringIntoView(padded)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 52.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
        ) {
            if (fieldValue.text.isEmpty()) {
                Text(
                    text = hintText,
                    style = alignedTextStyle,
                    color = colors.inkMuted,
                )
            }
            BasicTextField(
                value = fieldValue,
                onValueChange = { updated ->
                    hasLocalEdits = true
                    fieldValue = updated
                    lastLayoutResult?.let { layout ->
                        if (updated.text.length <= layout.layoutInput.text.length) {
                            bringCursorIntoView(layout, updated)
                        }
                    }
                },
                onTextLayout = { layout ->
                    lastLayoutResult = layout
                    if (hasLocalEdits) {
                        bringCursorIntoView(layout, fieldValue)
                    }
                },
                enabled = enabled,
                textStyle = alignedTextStyle.copy(color = colors.inkPrimary),
                cursorBrush = SolidColor(colors.sakuraDeep),
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(bringIntoViewRequester),
            )
        }

        LinkPreviewCards(
            noteText = debouncedPreviewText,
            allowNetworkFetch = linkPreviewsEnabled,
        )
    }
}
