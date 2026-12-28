package com.ra.tasky.features.tasks.di

import com.ra.tasky.core.database.repository.TaskRepository
import com.ra.tasky.features.tasks.service.TaskService

fun provideTaskService(repository: TaskRepository, afterCommit: suspend () -> Unit) =
    TaskService(repository, afterCommit)
