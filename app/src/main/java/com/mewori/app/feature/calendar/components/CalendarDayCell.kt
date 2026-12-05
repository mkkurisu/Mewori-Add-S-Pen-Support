package com.mewori.app.feature.calendar.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mewori.app.domain.model.CalendarDay
import com.mewori.app.ui.theme.MeworiThemeTokens

@Composable
fun CalendarDayCell(
    day: CalendarDay,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MeworiThemeTokens.colors
    val shape = MaterialTheme.shapes.small

    val backgroundColor = when {
        day.isToday -> colors.sakuraSoft
        else -> Color.Transparent
    }

    val textColor = when {
        day.isToday -> colors.sakuraDeep
        day.isCurrentMonth -> colors.inkPrimary
        else -> colors.inkMuted.copy(alpha = 0.55f)
    }

    val borderModifier = if (day.isToday) {
        Modifier.border(width = 1.5.dp, color = colors.sakuraPink, shape = shape)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .aspectRatio(0.92f)
            .padding(2.dp)
            .clip(shape)
            .background(backgroundColor)
            .then(borderModifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = day.date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium,
                ),
                color = textColor,
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.height(6.dp),
            ) {
                if (day.hasContent) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(
                                if (day.isCurrentMonth) colors.sakuraDeep else colors.sakuraPink.copy(alpha = 0.5f),
                            ),
                    )
                }
                if (day.hasSpecialDay) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(colors.sparkleGold),
                    )
                }
            }
        }
    }
}
