package com.mewori.app.feature.dailypage.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.mewori.app.R
import com.mewori.app.ui.theme.MeworiThemeTokens

@Composable
fun BlackCatCornerSticker(
    modifier: Modifier = Modifier,
) {
    val drawableRes = if (MeworiThemeTokens.isDarkTheme) {
        R.drawable.sticker_black_cat_dark
    } else {
        R.drawable.sticker_black_cat
    }

    Image(
        painter = painterResource(id = drawableRes),
        contentDescription = null,
        modifier = modifier.size(width = 96.dp, height = 110.dp),
    )
}
