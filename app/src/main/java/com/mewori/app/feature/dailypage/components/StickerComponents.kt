package com.mewori.app.feature.dailypage.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.mewori.app.R
import com.mewori.app.domain.model.PlacedSticker
import com.mewori.app.domain.model.StickerAsset
import com.mewori.app.domain.model.StickerCatalog
import com.mewori.app.ui.theme.MeworiThemeTokens
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StickerPickerSheet(
    onSelectSticker: (StickerAsset) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MeworiThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.paperSurface,
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(id = R.string.sticker_picker_title),
                style = MaterialTheme.typography.titleLarge,
                color = colors.inkPrimary,
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.height(240.dp),
            ) {
                items(
                    items = StickerCatalog.allStickers,
                    key = { it.id },
                ) { sticker ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = colors.paperElevated,
                        border = BorderStroke(1.dp, colors.paperLine),
                        modifier = Modifier.clickable {
                            onSelectSticker(sticker)
                            onDismiss()
                        },
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Image(
                                painter = painterResource(id = sticker.drawableRes),
                                contentDescription = stringResource(id = sticker.labelRes),
                                modifier = Modifier.size(56.dp),
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(id = sticker.labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StickerCanvasLayer(
    stickers: List<PlacedSticker>,
    isEditable: Boolean,
    onStickerTransformed: (PlacedSticker) -> Unit,
    onDeleteSticker: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (stickers.isEmpty()) return

    var selectedStickerId by remember { mutableStateOf<Long?>(null) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val containerW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val containerH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val baseSizeDp = 88.dp
        val halfBasePx = with(density) { (baseSizeDp / 2).toPx() }

        stickers.forEach { placed ->
            val asset = StickerCatalog.findById(placed.stickerId) ?: return@forEach
            val isSelected = isEditable && selectedStickerId == placed.id

            var normX by remember(placed.id, placed.normalizedX) { mutableFloatStateOf(placed.normalizedX) }
            var normY by remember(placed.id, placed.normalizedY) { mutableFloatStateOf(placed.normalizedY) }
            var scale by remember(placed.id, placed.scale) { mutableFloatStateOf(placed.scale) }
            var rotation by remember(placed.id, placed.rotationDegrees) {
                mutableFloatStateOf(placed.rotationDegrees)
            }

            val colors = MeworiThemeTokens.colors
            val offsetX = (normX * containerW - halfBasePx).roundToInt()
            val offsetY = (normY * containerH - halfBasePx).roundToInt()

            Box(
                modifier = Modifier
                    .offset { IntOffset(offsetX, offsetY) }
                    .size(baseSizeDp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        rotationZ = rotation
                    }
                    .then(
                        if (isSelected) {
                            Modifier.border(
                                width = 1.5.dp,
                                color = colors.sakuraDeep,
                                shape = MaterialTheme.shapes.small,
                            )
                        } else {
                            Modifier
                        },
                    )
                    .then(
                        if (isEditable) {
                            Modifier
                                .pointerInput(placed.id) {
                                    detectTapGestures(
                                        onTap = {
                                            selectedStickerId =
                                                if (selectedStickerId == placed.id) null else placed.id
                                        },
                                    )
                                }
                                .pointerInput(placed.id, containerW, containerH) {
                                    detectTransformGestures { _, pan, zoom, rotationChange ->
                                        selectedStickerId = placed.id
                                        normX = (normX + pan.x / containerW).coerceIn(0.05f, 0.95f)
                                        normY = (normY + pan.y / containerH).coerceIn(0.05f, 0.95f)
                                        scale = (scale * zoom).coerceIn(0.45f, 2.5f)
                                        rotation = (rotation + rotationChange) % 360f
                                        onStickerTransformed(
                                            placed.copy(
                                                normalizedX = normX,
                                                normalizedY = normY,
                                                scale = scale,
                                                rotationDegrees = rotation,
                                            ),
                                        )
                                    }
                                }
                        } else {
                            Modifier
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = asset.resolveDrawableRes(MeworiThemeTokens.isDarkTheme)),
                    contentDescription = stringResource(id = asset.labelRes),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp),
                )

                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(colors.alarmCoral)
                            .clickable {
                                selectedStickerId = null
                                onDeleteSticker(placed.id)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(id = R.string.cd_delete_sticker),
                            tint = colors.paperElevated,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
    }
}
