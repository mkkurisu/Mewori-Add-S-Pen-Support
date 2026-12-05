package com.mewori.app.feature.diary

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mewori.app.R
import com.mewori.app.core.util.AssetFontLoader
import com.mewori.app.feature.dailypage.components.MoodSelectorBar
import com.mewori.app.ui.theme.MeworiThemeTokens
import kotlinx.coroutines.delay
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryEntryScreen(
    onBackClick: () -> Unit,
    onOpenPlannerDay: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DiaryEntryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = MeworiThemeTokens.colors
    val context = LocalContext.current

    val formattedDate = remember(uiState.date) {
        uiState.date.format(DateTimeFormatter.ofPattern("d MMM yyyy, EEE", Locale.getDefault()))
    }
    val activeFontFamily = remember(uiState.defaultFontAssetName) {
        AssetFontLoader.resolveFontFamily(context, uiState.defaultFontAssetName)
    }

    val pageKey = uiState.epochDay
    var localTitle by remember(pageKey) { mutableStateOf(uiState.entry.title) }
    var localContent by remember(pageKey) { mutableStateOf(uiState.entry.content) }
    var localMood by remember(pageKey) { mutableStateOf(uiState.entry.mood) }
    var hasLocalEdits by remember(pageKey) { mutableStateOf(false) }

    LaunchedEffect(pageKey, uiState.entry, uiState.isLoading) {
        if (!hasLocalEdits && !uiState.isLoading) {
            localTitle = uiState.entry.title
            localContent = uiState.entry.content
            localMood = uiState.entry.mood
        }
    }

    val latestTitle by rememberUpdatedState(localTitle)
    val latestContent by rememberUpdatedState(localContent)
    val latestMood by rememberUpdatedState(localMood)
    val latestHasEdits by rememberUpdatedState(hasLocalEdits)

    LaunchedEffect(pageKey, localTitle, localContent, localMood) {
        if (!hasLocalEdits) return@LaunchedEffect
        delay(350L)
        viewModel.onSaveEntry(localTitle, localContent, localMood)
    }

    DisposableEffect(pageKey) {
        onDispose {
            if (latestHasEdits) {
                viewModel.onSaveEntry(latestTitle, latestContent, latestMood)
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.paperCream,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.cd_back),
                            tint = colors.inkPrimary,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::onPreviousDay) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = stringResource(id = R.string.cd_previous_day),
                            tint = colors.inkPrimary,
                        )
                    }
                    IconButton(onClick = viewModel::onNextDay) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = stringResource(id = R.string.cd_next_day),
                            tint = colors.inkPrimary,
                        )
                    }
                    if (uiState.hasPersistedEntry) {
                        IconButton(
                            onClick = {
                                hasLocalEdits = false
                                localTitle = ""
                                localContent = ""
                                localMood = null
                                viewModel.onDeleteEntry()
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(id = R.string.action_delete),
                                tint = colors.inkMuted,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.paperCream,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(id = R.string.diary_mood_prompt),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.inkSecondary,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                MoodSelectorBar(
                    selectedMoodId = localMood?.id,
                    onSelectMood = { mood ->
                        hasLocalEdits = true
                        localMood = mood
                        viewModel.onSaveEntry(localTitle, localContent, mood)
                    },
                    modifier = Modifier.padding(start = 0.dp),
                )
            }

            Surface(
                shape = MaterialTheme.shapes.large,
                color = colors.paperSurface,
                border = BorderStroke(1.dp, colors.paperLine),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (localTitle.isEmpty()) {
                            Text(
                                text = stringResource(id = R.string.diary_title_hint),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = activeFontFamily,
                                ),
                                color = colors.inkMuted,
                            )
                        }
                        BasicTextField(
                            value = localTitle,
                            onValueChange = {
                                hasLocalEdits = true
                                localTitle = it
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = activeFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.inkPrimary,
                            ),
                            cursorBrush = SolidColor(colors.sakuraDeep),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    HorizontalDivider(color = colors.paperLine)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp),
                    ) {
                        if (localContent.isEmpty()) {
                            Text(
                                text = stringResource(id = R.string.diary_content_hint),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = activeFontFamily,
                                ),
                                color = colors.inkMuted,
                            )
                        }
                        BasicTextField(
                            value = localContent,
                            onValueChange = {
                                hasLocalEdits = true
                                localContent = it
                            },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = activeFontFamily,
                                color = colors.inkPrimary,
                            ),
                            cursorBrush = SolidColor(colors.sakuraDeep),
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = { onOpenPlannerDay(uiState.epochDay) },
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, colors.sakuraPink),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EditNote,
                        contentDescription = null,
                        tint = colors.sakuraDeep,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = stringResource(id = R.string.diary_open_planner_day),
                        color = colors.sakuraDeep,
                    )
                }
            }
        }
    }
}
