package com.mewori.app.data.repository

import com.mewori.app.data.local.datastore.UserPreferencesDataStore
import com.mewori.app.data.local.db.dao.DailyPageDao
import com.mewori.app.data.local.db.dao.PageDrawingDao
import com.mewori.app.data.local.db.dao.VoiceNoteDao
import com.mewori.app.domain.repository.CalendarRepository
import com.mewori.app.domain.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CalendarRepositoryImpl @Inject constructor(
    private val dailyPageDao: DailyPageDao,
    private val taskRepository: TaskRepository,
    private val pageDrawingDao: PageDrawingDao,
    private val voiceNoteDao: VoiceNoteDao,
    private val userPreferencesDataStore: UserPreferencesDataStore,
) : CalendarRepository {

    override fun observeActiveEpochDays(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<Set<Long>> {
        return combine(
            dailyPageDao.observeEpochDaysWithNotes(startEpochDay, endEpochDay),
            taskRepository.observeActiveTaskEpochDays(startEpochDay, endEpochDay),
            pageDrawingDao.observeEpochDaysWithDrawings(startEpochDay, endEpochDay),
            voiceNoteDao.observeEpochDaysWithVoiceNotes(startEpochDay, endEpochDay),
        ) { noteDays, taskDays, drawingDays, voiceDays ->
            (noteDays + taskDays + drawingDays + voiceDays).toSet()
        }.distinctUntilChanged()
    }

    override fun observeWeekStartsOnMonday(): Flow<Boolean> {
        return userPreferencesDataStore.preferencesFlow
            .map { it.weekStartsOnMonday }
            .distinctUntilChanged()
    }
}
