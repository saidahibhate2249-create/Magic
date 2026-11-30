package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "calendar_items")
data class CalendarEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayOrder: Int,
    val dayName: String,
    val categoryId: String,
    val campaignTitle: String,
    val formatLabel: String,
    val promoHook: String,
    val suggestedOffer: String,
    val bestTime: String,
    val isCompleted: Boolean = false
)
