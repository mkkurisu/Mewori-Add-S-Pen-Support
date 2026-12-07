package com.mewori.app.core.spen

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Typeface
import android.os.Build
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.widget.TextViewCompat
import androidx.core.widget.doAfterTextChanged
import com.mewori.app.core.util.AssetFontLoader

/**
 * Controls Android 14+ View-level auto-handwriting on the root ComposeView.
 * Disabling it during direct-ink handwriting prevents Samsung One UI from drawing a false
 * blue handwriting-to-text cursor line over the notebook canvas.
 */
@Composable
fun ConfigureAutoHandwriting(enabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, enabled) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            view.isAutoHandwritingEnabled = enabled
        }
        onDispose {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                view.isAutoHandwritingEnabled = true
            }
        }
    }
}

private class EditTextBridgeState(
    var isProgrammaticUpdate: Boolean = false,
)

/**
 * Native [EditText] wrapped in [AndroidView] so Samsung One UI "S Pen to text" (Direct Writing)
 * and Android 14+ Stylus Handwriting attach reliably across Notebook, Diary, Search, and Tasks.
 */
@SuppressLint("ClickableViewAccessibility")
@Composable
fun StylusEditableTextField(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String = "",
    textColor: Color,
    hintColor: Color,
    textSizeSp: Float = 16f,
    lineHeightDp: Dp? = null,
    fontAssetName: String? = null,
    bold: Boolean = false,
    singleLine: Boolean = false,
    imeAction: Int = EditorInfo.IME_ACTION_NONE,
    enabled: Boolean = true,
    minHeight: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val bridge = remember { EditTextBridgeState() }
    val lineHeightPx = lineHeightDp?.let { with(density) { it.roundToPx() } }
    val minHeightPx = with(density) { minHeight.roundToPx() }
    val textArgb = textColor.toArgb()
    val hintArgb = hintColor.toArgb()

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            EditText(ctx).apply {
                background = null
                setPadding(0, 0, 0, 0)
                includeFontPadding = false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    isAutoHandwritingEnabled = true
                }
                gravity = if (singleLine) {
                    Gravity.CENTER_VERTICAL or Gravity.START
                } else {
                    Gravity.TOP or Gravity.START
                }
                inputType = if (singleLine) {
                    InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                } else {
                    InputType.TYPE_CLASS_TEXT or
                        InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                        InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                }
                setHorizontallyScrolling(singleLine)
                maxLines = if (singleLine) 1 else Int.MAX_VALUE
                imeOptions = imeAction or EditorInfo.IME_FLAG_NO_EXTRACT_UI
                setTextSize(TypedValue.COMPLEX_UNIT_SP, textSizeSp)

                setOnTouchListener { v, event ->
                    if (event.pointerCount > 0 && event.getToolType(0) == MotionEvent.TOOL_TYPE_STYLUS) {
                        v.parent?.requestDisallowInterceptTouchEvent(true)
                    }
                    false
                }

                setOnEditorActionListener { v, actionId, _ ->
                    if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                        val imm = ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                        imm?.hideSoftInputFromWindow(v.windowToken, 0)
                        v.clearFocus()
                        true
                    } else {
                        false
                    }
                }

                doAfterTextChanged { editable ->
                    if (!bridge.isProgrammaticUpdate) {
                        currentOnValueChange(editable?.toString().orEmpty())
                    }
                }
            }
        },
        update = { editText ->
            editText.isEnabled = enabled
            editText.isFocusable = enabled
            editText.isFocusableInTouchMode = enabled
            editText.setTextColor(textArgb)
            editText.setHintTextColor(hintArgb)
            if (editText.hint?.toString() != hint) {
                editText.hint = hint
            }
            if (minHeightPx > 0) {
                editText.minHeight = minHeightPx
            }
            if (lineHeightPx != null) {
                TextViewCompat.setLineHeight(editText, lineHeightPx)
            }
            val baseTypeface = AssetFontLoader.resolveTypeface(editText.context, fontAssetName)
            val resolvedTypeface = if (bold) {
                Typeface.create(baseTypeface, Typeface.BOLD)
            } else {
                baseTypeface
            }
            if (editText.typeface != resolvedTypeface) {
                editText.typeface = resolvedTypeface
            }
            val currentText = editText.text?.toString().orEmpty()
            if (currentText != value) {
                bridge.isProgrammaticUpdate = true
                editText.setText(value)
                editText.setSelection(value.length.coerceAtMost(editText.text?.length ?: 0))
                bridge.isProgrammaticUpdate = false
            }
        },
    )
}
