package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "marketing_drafts")
data class DraftEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val toolType: String,
    val categoryId: String,
    val productName: String,
    val price: String,
    val offer: String,
    val languageCode: String,
    val content: String,
    val secondaryContent: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
