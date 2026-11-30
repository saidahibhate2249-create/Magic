package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MagicBrewDao {
    @Query("SELECT * FROM marketing_drafts ORDER BY createdAt DESC")
    fun getAllDrafts(): Flow<List<DraftEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDraft(draft: DraftEntity): Long

    @Update
    suspend fun updateDraft(draft: DraftEntity)

    @Query("DELETE FROM marketing_drafts WHERE id = :id")
    suspend fun deleteDraftById(id: Long)

    @Query("SELECT * FROM calendar_items ORDER BY dayOrder ASC")
    fun getAllCalendarItems(): Flow<List<CalendarEntity>>

    @Query("SELECT COUNT(*) FROM calendar_items")
    suspend fun getCalendarCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCalendarItems(items: List<CalendarEntity>)

    @Query("DELETE FROM calendar_items")
    suspend fun clearCalendarItems()

    @Query("UPDATE calendar_items SET isCompleted = :completed WHERE id = :id")
    suspend fun setCalendarCompleted(id: Long, completed: Boolean)

    // Real Cafe Menu CRUD & Admin Sync
    @Query("SELECT * FROM cafe_menu_items ORDER BY category ASC, name ASC")
    fun getAllMenuItems(): Flow<List<MenuItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMenuItem(item: MenuItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMenuItems(items: List<MenuItemEntity>)

    @Update
    suspend fun updateMenuItem(item: MenuItemEntity)

    @Query("DELETE FROM cafe_menu_items WHERE id = :id")
    suspend fun deleteMenuItemById(id: Long)

    @Query("DELETE FROM cafe_menu_items WHERE sourceId != ''")
    suspend fun clearSyncedMenuItems()

    @Transaction
    suspend fun replaceSyncedMenuItems(items: List<MenuItemEntity>) {
        clearSyncedMenuItems()
        if (items.isNotEmpty()) {
            insertMenuItems(items)
        }
    }

    @Query("DELETE FROM cafe_menu_items")
    suspend fun clearMenuItems()
}
