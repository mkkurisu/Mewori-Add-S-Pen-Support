package com.mewori.app.data.repository

import com.mewori.app.data.local.db.dao.TaskDao
import com.mewori.app.data.local.db.entity.TaskEntity
import com.mewori.app.domain.model.TaskItem
import com.mewori.app.domain.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepositoryImpl @Inject constructor(
    private val taskDao: TaskDao,
) : TaskRepository {

    override fun observeTasksForDay(epochDay: Long): Flow<List<TaskItem>> {
        return taskDao.observeByEpochDay(epochDay).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getTaskById(taskId: Long): TaskItem? {
        return taskDao.getById(taskId)?.toDomain()
    }

    override suspend fun getAllActiveAlarmTasks(): List<TaskItem> {
        return taskDao.getAllActiveAlarmTasks().map { it.toDomain() }
    }

    override suspend fun saveTask(task: TaskItem): Long {
        return taskDao.upsert(task.toEntity())
    }

    override suspend fun setTaskCompleted(taskId: Long, completed: Boolean) {
        taskDao.setCompleted(taskId = taskId, completed = completed)
    }

    override suspend fun deleteTask(taskId: Long) {
        taskDao.deleteById(taskId)
    }

    private fun TaskEntity.toDomain(): TaskItem = TaskItem(
        id = id,
        epochDay = epochDay,
        title = title,
        notes = notes,
        isCompleted = isCompleted,
        alarmEnabled = alarmEnabled,
        alarmHour = alarmHour,
        alarmMinute = alarmMinute,
        soundUri = soundUri,
        soundTitle = soundTitle,
        sortOrder = sortOrder,
        colorArgb = colorArgb,
        createdAtMillis = createdAtMillis,
    )

    private fun TaskItem.toEntity(): TaskEntity = TaskEntity(
        id = id,
        epochDay = epochDay,
        title = title,
        notes = notes,
        isCompleted = isCompleted,
        alarmEnabled = alarmEnabled,
        alarmHour = alarmHour,
        alarmMinute = alarmMinute,
        soundUri = soundUri,
        soundTitle = soundTitle,
        sortOrder = sortOrder,
        colorArgb = colorArgb,
        createdAtMillis = createdAtMillis,
    )
}
