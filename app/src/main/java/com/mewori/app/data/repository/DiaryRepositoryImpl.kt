package com.mewori.app.data.repository

import com.mewori.app.data.local.db.dao.DiaryEntryDao
import com.mewori.app.data.local.db.dao.DiaryReferenceDao
import com.mewori.app.data.local.db.entity.DiaryEntryEntity
import com.mewori.app.data.local.db.entity.DiaryReferenceEntity
import com.mewori.app.domain.model.DailyMood
import com.mewori.app.domain.model.DiaryEntry
import com.mewori.app.domain.model.DiaryReference
import com.mewori.app.domain.model.DrawingStroke
import com.mewori.app.domain.repository.DailyPageRepository
import com.mewori.app.domain.repository.DiaryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DiaryRepositoryImpl @Inject constructor(
    private val diaryEntryDao: DiaryEntryDao,
    private val diaryReferenceDao: DiaryReferenceDao,
    private val dailyPageRepository: DailyPageRepository,
) : DiaryRepository {

    private val json = Json { ignoreUnknownKeys = true }

    override fun observeAllEntries(): Flow<List<DiaryEntry>> {
        return diaryEntryDao.observeAll().distinctUntilChanged().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun observeEntry(epochDay: Long): Flow<DiaryEntry?> {
        return diaryEntryDao.observeByEpochDay(epochDay).map { it?.toDomain() }
    }

    override fun observeOutgoingReferences(epochDay: Long): Flow<List<DiaryReference>> {
        return diaryReferenceDao.observeOutgoing(epochDay).map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun observeIncomingReferences(epochDay: Long): Flow<List<DiaryReference>> {
        return diaryReferenceDao.observeIncoming(epochDay).map { list ->
            list.map { it.toDomain() }
        }
    }

    override suspend fun addReference(
        sourceEpochDay: Long,
        targetEpochDay: Long,
        note: String,
    ): Long {
        if (sourceEpochDay == targetEpochDay) return -1L
        return diaryReferenceDao.insert(
            DiaryReferenceEntity(
                sourceEpochDay = sourceEpochDay,
                targetEpochDay = targetEpochDay,
                note = note.trim(),
            ),
        )
    }

    override suspend fun deleteReference(id: Long) {
        diaryReferenceDao.deleteById(id)
    }

    override suspend fun saveEntry(entry: DiaryEntry) {
        val now = System.currentTimeMillis()
        val existing = diaryEntryDao.getByEpochDay(entry.epochDay)
        val existingStrokes = existing?.strokesJson?.let(::decodeStrokes) ?: emptyList()
        if (entry.title.isBlank() && entry.content.isBlank() && entry.mood == null && existingStrokes.isEmpty()) {
            diaryEntryDao.deleteByEpochDay(entry.epochDay)
            dailyPageRepository.updateMood(entry.epochDay, null)
            return
        }
        diaryEntryDao.upsert(
            DiaryEntryEntity(
                epochDay = entry.epochDay,
                title = entry.title,
                content = entry.content,
                mood = entry.mood?.id,
                strokesJson = existing?.strokesJson ?: "[]",
                createdAtMillis = existing?.createdAtMillis ?: now,
                updatedAtMillis = now,
            ),
        )
        dailyPageRepository.updateMood(entry.epochDay, entry.mood?.id)
    }

    override suspend fun saveStrokes(epochDay: Long, strokes: List<DrawingStroke>) {
        val now = System.currentTimeMillis()
        val existing = diaryEntryDao.getByEpochDay(epochDay)
        if (existing == null && strokes.isEmpty()) return
        if (existing != null &&
            existing.title.isBlank() &&
            existing.content.isBlank() &&
            existing.mood == null &&
            strokes.isEmpty()
        ) {
            diaryEntryDao.deleteByEpochDay(epochDay)
            return
        }
        val encoded = if (strokes.isEmpty()) "[]" else json.encodeToString(strokes)
        diaryEntryDao.upsert(
            DiaryEntryEntity(
                epochDay = epochDay,
                title = existing?.title.orEmpty(),
                content = existing?.content.orEmpty(),
                mood = existing?.mood,
                strokesJson = encoded,
                createdAtMillis = existing?.createdAtMillis ?: now,
                updatedAtMillis = now,
            ),
        )
    }

    override suspend fun deleteEntry(epochDay: Long) {
        diaryEntryDao.deleteByEpochDay(epochDay)
        diaryReferenceDao.deleteForDay(epochDay)
        dailyPageRepository.updateMood(epochDay, null)
    }

    private fun decodeStrokes(raw: String): List<DrawingStroke> {
        if (raw.isBlank() || raw == "[]") return emptyList()
        return runCatching {
            json.decodeFromString<List<DrawingStroke>>(raw)
        }.getOrDefault(emptyList())
    }

    private fun DiaryEntryEntity.toDomain(): DiaryEntry {
        return DiaryEntry(
            epochDay = epochDay,
            title = title,
            content = content,
            mood = DailyMood.fromId(mood),
            strokes = decodeStrokes(strokesJson),
            createdAtMillis = createdAtMillis,
            updatedAtMillis = updatedAtMillis,
        )
    }

    private fun DiaryReferenceEntity.toDomain(): DiaryReference {
        return DiaryReference(
            id = id,
            sourceEpochDay = sourceEpochDay,
            targetEpochDay = targetEpochDay,
            note = note,
            createdAtMillis = createdAtMillis,
        )
    }
}
