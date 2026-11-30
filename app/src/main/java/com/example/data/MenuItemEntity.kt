package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cafe_menu_items")
data class MenuItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String,
    val description: String = "",
    val price: String,
    val imageUrl: String = "",
    val sourceId: String = "",
    val isAvailable: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)
