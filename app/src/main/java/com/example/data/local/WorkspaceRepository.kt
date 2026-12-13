package com.example.data.local

import kotlinx.coroutines.flow.Flow

class WorkspaceRepository(private val dao: WorkspaceDao) {

    val reminders: Flow<List<ReminderEntity>> = dao.observeReminders()
    val events: Flow<List<EventEntity>> = dao.observeEvents()
    val notes: Flow<List<NoteEntity>> = dao.observeNotes()
    val drafts: Flow<List<DraftMessageEntity>> = dao.observeDrafts()
    val savedContacts: Flow<List<SavedContactEntity>> = dao.observeSavedContacts()

    suspend fun addReminder(title: String, dateTimeText: String): Long {
        val cleanTitle = title.ifBlank { "Untitled Reminder" }
        val cleanTime = dateTimeText.ifBlank { "Anytime" }
        return dao.insertReminder(ReminderEntity(title = cleanTitle, dateTimeText = cleanTime))
    }

    suspend fun toggleReminder(id: Long, completed: Boolean) {
        dao.setReminderCompleted(id, completed)
    }

    suspend fun deleteReminder(id: Long) {
        dao.deleteReminderById(id)
    }

    suspend fun addEvent(title: String, dateTimeText: String, target: String): Long {
        val cleanTitle = title.ifBlank { "New Event" }
        val cleanTime = dateTimeText.ifBlank { "Upcoming" }
        return dao.insertEvent(
            EventEntity(title = cleanTitle, dateTimeText = cleanTime, target = target)
        )
    }

    suspend fun deleteEvent(id: Long) {
        dao.deleteEventById(id)
    }

    suspend fun addNote(title: String, content: String): Long {
        val cleanTitle = title.ifBlank { "Quick Note" }
        val cleanContent = content.ifBlank { cleanTitle }
        return dao.insertNote(NoteEntity(title = cleanTitle, content = cleanContent))
    }

    suspend fun deleteNote(id: Long) {
        dao.deleteNoteById(id)
    }

    suspend fun saveDraft(
        recipient: String,
        phoneNumber: String,
        content: String,
        markAsSent: Boolean
    ): Long {
        val cleanRecipient = recipient.ifBlank { "Contact" }
        val cleanContent = content.ifBlank { "Hello" }
        return dao.insertDraft(
            DraftMessageEntity(
                recipient = cleanRecipient,
                phoneNumber = phoneNumber,
                content = cleanContent,
                status = if (markAsSent) "SENT" else "DRAFT"
            )
        )
    }

    suspend fun markDraftSent(id: Long) {
        dao.updateDraftStatus(id, "SENT")
    }

    suspend fun deleteDraft(id: Long) {
        dao.deleteDraftById(id)
    }

    suspend fun rememberContact(alias: String, displayName: String, phoneNumber: String) {
        val cleanPhone = phoneNumber.trim()
        if (cleanPhone.isEmpty()) return
        val cleanAlias = alias.trim().ifBlank { displayName.trim() }
        val cleanName = displayName.trim().ifBlank { cleanAlias }
        if (cleanAlias.isEmpty()) return
        dao.insertSavedContact(
            SavedContactEntity(
                alias = cleanAlias,
                displayName = cleanName,
                phoneNumber = cleanPhone
            )
        )
    }

    suspend fun resolvePhoneNumber(query: String): String {
        val clean = query.trim()
        if (clean.isEmpty()) return ""
        val exact = dao.findExactContact(clean)
        if (exact != null) return exact.phoneNumber
        val fuzzy = dao.findFuzzyContact(clean)
        return fuzzy?.phoneNumber.orEmpty()
    }

    suspend fun deleteMatchingItem(keyword: String, categoryHint: String): Int {
        val cleanKeyword = keyword.trim()
        if (cleanKeyword.isEmpty()) return 0
        val hint = categoryHint.lowercase()
        return when {
            "reminder" in hint -> dao.deleteRemindersMatching(cleanKeyword)
            "event" in hint || "meeting" in hint -> dao.deleteEventsMatching(cleanKeyword)
            "note" in hint -> dao.deleteNotesMatching(cleanKeyword)
            "draft" in hint || "message" in hint -> dao.deleteDraftsMatching(cleanKeyword)
            else -> {
                var removed = dao.deleteRemindersMatching(cleanKeyword)
                if (removed == 0) removed = dao.deleteEventsMatching(cleanKeyword)
                if (removed == 0) removed = dao.deleteNotesMatching(cleanKeyword)
                if (removed == 0) removed = dao.deleteDraftsMatching(cleanKeyword)
                removed
            }
        }
    }
}
