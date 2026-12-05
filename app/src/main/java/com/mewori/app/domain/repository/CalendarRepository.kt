package com.mewori.app.domain.repository

import kotlinx.coroutines.flow.Flow

interface CalendarRepository {
    fun observeActiveEpochDays(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<Set<Long>>

    fun observeWeekStartsOnMonday(): Flow<Boolean>
}
