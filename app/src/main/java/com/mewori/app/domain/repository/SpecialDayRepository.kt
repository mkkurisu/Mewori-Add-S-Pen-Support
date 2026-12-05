package com.mewori.app.domain.repository

import com.mewori.app.domain.model.SpecialDay
import kotlinx.coroutines.flow.Flow

interface SpecialDayRepository {
    fun observeForDay(epochDay: Long): Flow<List<SpecialDay>>
    fun observeUpcoming(fromEpochDay: Long, limit: Int = 5): Flow<List<SpecialDay>>
    fun observeSpecialEpochDays(startEpochDay: Long, endEpochDay: Long): Flow<Set<Long>>
    suspend fun getAllActiveReminders(): List<SpecialDay>
    suspend fun getById(id: Long): SpecialDay?
    suspend fun save(specialDay: SpecialDay): Long
    suspend fun delete(id: Long)
}
