package com.mewori.app.domain.repository

import com.mewori.app.domain.model.TaskItem
import kotlinx.coroutines.flow.Flow

interface TaskRepository {
    fun observeTasksForDay(epochDay: Long): Flow<List<TaskItem>>
    suspend fun getTaskById(taskId: Long): TaskItem?
    suspend fun getAllActiveAlarmTasks(): List<TaskItem>
    suspend fun saveTask(task: TaskItem): Long
    suspend fun setTaskCompleted(taskId: Long, completed: Boolean)
    suspend fun deleteTask(taskId: Long)
}
