package com.mewori.app.data.repository

import com.mewori.app.data.local.db.dao.SpecialDayDao
import com.mewori.app.data.local.db.entity.SpecialDayEntity
import com.mewori.app.domain.model.SpecialDay
import com.mewori.app.domain.model.SpecialDayRepeat
import com.mewori.app.domain.repository.SpecialDayRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SpecialDayRepositoryImpl @Inject constructor(
    private val specialDayDao: SpecialDayDao,
) : SpecialDayRepository {

    override fun observeForDay(epochDay: Long): Flow<List<SpecialDay>> {
        val targetDate = LocalDate.ofEpochDay(epochDay)
        return specialDayDao.observeAll().map { entities ->
            entities
                .map { it.toDomain() }
                .filter { it.occursOn(targetDate) }
        }
    }

    override fun observeUpcoming(fromEpochDay: Long, limit: Int): Flow<List<SpecialDay>> {
        val fromDate = LocalDate.ofEpochDay(fromEpochDay)
        return specialDayDao.observeAll().map { entities ->
            entities
                .map { it.toDomain() }
                .mapNotNull { special ->
                    val nextDate = special.nextOccurrenceOnOrAfter(fromDate) ?: return@mapNotNull null
                    special to nextDate
                }
                .sortedBy { (_, nextDate) -> nextDate.toEpochDay() }
                .take(limit)
                .map { (special, nextDate) ->
                    special.copy(epochDay = nextDate.toEpochDay())
                }
        }
    }

    override fun observeSpecialEpochDays(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<Set<Long>> {
        val startDate = LocalDate.ofEpochDay(startEpochDay)
        val endDate = LocalDate.ofEpochDay(endEpochDay)
        return specialDayDao.observeAll().map { entities ->
            val days = mutableSetOf<Long>()
            entities.forEach { entity ->
                val domain = entity.toDomain()
                domain.occurrencesInRange(startDate, endDate).forEach { date ->
                    days += date.toEpochDay()
                }
            }
            days.toSet()
        }.distinctUntilChanged()
    }

    override suspend fun getAllActiveReminders(): List<SpecialDay> {
        return specialDayDao.getAllActiveReminders().map { it.toDomain() }
    }

    override suspend fun getById(id: Long): SpecialDay? {
        return specialDayDao.getById(id)?.toDomain()
    }

    override suspend fun save(specialDay: SpecialDay): Long {
        return specialDayDao.upsert(specialDay.toEntity())
    }

    override suspend fun delete(id: Long) {
        specialDayDao.deleteById(id)
    }

    private fun SpecialDayEntity.toDomain(): SpecialDay = SpecialDay(
        id = id,
        epochDay = epochDay,
        title = title,
        categoryLabel = mapLegacyCategory(category),
        repeatRule = runCatching { SpecialDayRepeat.valueOf(repeatRule) }
            .getOrDefault(SpecialDayRepeat.NONE),
        remindMe = remindMe,
        remindDaysBefore = remindDaysBefore,
        remindHour = remindHour,
        remindMinute = remindMinute,
        createdAtMillis = createdAtMillis,
    )

    private fun SpecialDay.toEntity(): SpecialDayEntity = SpecialDayEntity(
        id = id,
        epochDay = epochDay,
        title = title,
        category = categoryLabel.trim().ifEmpty { "Özel Gün" },
        repeatRule = repeatRule.name,
        remindMe = remindMe,
        remindDaysBefore = remindDaysBefore,
        remindHour = remindHour,
        remindMinute = remindMinute,
        createdAtMillis = createdAtMillis,
    )

    private fun mapLegacyCategory(raw: String): String {
        return when (raw) {
            SpecialDayEntity.CATEGORY_BIRTHDAY -> "Doğum Günü"
            SpecialDayEntity.CATEGORY_VALENTINES -> "Sevgililer Günü"
            SpecialDayEntity.CATEGORY_ANNIVERSARY -> "Yıldönümü"
            SpecialDayEntity.CATEGORY_MEETING -> "Toplantı"
            SpecialDayEntity.CATEGORY_EXAM -> "Sınav"
            SpecialDayEntity.CATEGORY_OTHER -> "Özel Gün"
            else -> raw.ifBlank { "Özel Gün" }
        }
    }
}
