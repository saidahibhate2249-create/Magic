package com.example.data

import kotlinx.coroutines.flow.Flow

class DraftRepository(private val dao: MagicBrewDao) {
    val allDrafts: Flow<List<DraftEntity>> = dao.getAllDrafts()
    val calendarItems: Flow<List<CalendarEntity>> = dao.getAllCalendarItems()

    suspend fun saveDraft(draft: DraftEntity): Long = dao.insertDraft(draft)

    suspend fun updateDraft(draft: DraftEntity) = dao.updateDraft(draft)

    suspend fun deleteDraft(id: Long) = dao.deleteDraftById(id)

    suspend fun toggleCalendarDay(id: Long, completed: Boolean) =
        dao.setCalendarCompleted(id, completed)

    suspend fun replaceCalendar(items: List<CalendarEntity>) {
        dao.clearCalendarItems()
        dao.insertCalendarItems(items)
    }
}
