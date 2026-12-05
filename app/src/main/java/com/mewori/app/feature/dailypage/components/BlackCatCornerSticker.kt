package com.mewori.app.feature.dailypage.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.mewori.app.R

@Composable
fun BlackCatCornerSticker(
    modifier: Modifier = Modifier,
) {
    Image(
        painter = painterResource(id = R.drawable.sticker_black_cat),
        contentDescription = null,
        modifier = modifier.size(width = 96.dp, height = 110.dp),
    )
}
