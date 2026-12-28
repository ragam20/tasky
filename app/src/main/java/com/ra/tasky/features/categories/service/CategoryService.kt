package com.ra.tasky.features.categories.service

import com.ra.tasky.core.database.entity.CategoryEntity
import com.ra.tasky.core.database.repository.TaskRepository
import com.ra.tasky.features.tasks.model.Category
import java.util.Locale

class CategoryService(private val repository: TaskRepository) {
    suspend fun seed() = repository.write {
        addCategory(CategoryEntity("personal", "Personal", "personal", 0xFF63DCC7.toInt(), "person"))
        addCategory(CategoryEntity("work", "Work", "work", 0xFF8BA7FF.toInt(), "work"))
    }

    suspend fun create(category: Category): Boolean {
        val name = category.name.trim()
        val key = name.lowercase(Locale.ROOT)
        if (key.isBlank() || key in setOf("pribadi", "kerja")) return false
        val entity = CategoryEntity(category.id, name, key, category.color, category.icon)
        return repository.write { addCategory(entity) != -1L }
    }
}
