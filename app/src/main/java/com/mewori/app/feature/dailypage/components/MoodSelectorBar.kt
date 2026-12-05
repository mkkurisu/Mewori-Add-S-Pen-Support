package com.mewori.app.feature.dailypage.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mewori.app.domain.model.DailyMood
import com.mewori.app.ui.theme.MeworiThemeTokens

@Composable
fun MoodSelectorBar(
    selectedMoodId: String?,
    onSelectMood: (DailyMood?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MeworiThemeTokens.colors
    val selected = DailyMood.fromId(selectedMoodId)

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        contentPadding = PaddingValues(start = 52.dp, end = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(
            items = DailyMood.entries,
            key = { it.id },
        ) { mood ->
            val isSelected = selected == mood
            val moodColor = Color(mood.colorArgb)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isSelected) moodColor.copy(alpha = 0.35f) else colors.paperElevated,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) moodColor else colors.paperLine,
                ),
                modifier = Modifier.clickable {
                    onSelectMood(if (isSelected) null else mood)
                },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(text = mood.emoji, style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = stringResource(id = mood.labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) colors.inkPrimary else colors.inkSecondary,
                    )
                }
            }
        }
    }
}
