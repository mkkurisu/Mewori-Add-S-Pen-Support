package com.mewori.app.feature.dailypage.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.mewori.app.R

@Composable
fun BlackCatCornerSticker(
    modifier: Modifier = Modifier,
) {
    Image(
        painter = painterResource(id = R.drawable.sticker_cat_sakura),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(104.dp),
    )
}
