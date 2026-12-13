package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkspaceDao {

    @Query("SELECT * FROM reminders ORDER BY isCompleted ASC, createdAt DESC")
    fun observeReminders(): Flow<List<ReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: ReminderEntity): Long

    @Query("UPDATE reminders SET isCompleted = :completed WHERE id = :id")
    suspend fun setReminderCompleted(id: Long, completed: Boolean)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteReminderById(id: Long): Int

    @Query("DELETE FROM reminders WHERE LOWER(title) LIKE '%' || LOWER(:keyword) || '%'")
    suspend fun deleteRemindersMatching(keyword: String): Int

    @Query("SELECT * FROM events ORDER BY createdAt DESC")
    fun observeEvents(): Flow<List<EventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: EventEntity): Long

    @Query("DELETE FROM events WHERE id = :id")
    suspend fun deleteEventById(id: Long): Int

    @Query("DELETE FROM events WHERE LOWER(title) LIKE '%' || LOWER(:keyword) || '%'")
    suspend fun deleteEventsMatching(keyword: String): Int

    @Query("SELECT * FROM notes ORDER BY createdAt DESC")
    fun observeNotes(): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity): Long

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNoteById(id: Long): Int

    @Query("DELETE FROM notes WHERE LOWER(title) LIKE '%' || LOWER(:keyword) || '%' OR LOWER(content) LIKE '%' || LOWER(:keyword) || '%'")
    suspend fun deleteNotesMatching(keyword: String): Int

    @Query("SELECT * FROM draft_messages ORDER BY createdAt DESC")
    fun observeDrafts(): Flow<List<DraftMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDraft(draft: DraftMessageEntity): Long

    @Query("UPDATE draft_messages SET status = :status WHERE id = :id")
    suspend fun updateDraftStatus(id: Long, status: String)

    @Query("DELETE FROM draft_messages WHERE id = :id")
    suspend fun deleteDraftById(id: Long): Int

    @Query("DELETE FROM draft_messages WHERE LOWER(recipient) LIKE '%' || LOWER(:keyword) || '%' OR LOWER(content) LIKE '%' || LOWER(:keyword) || '%'")
    suspend fun deleteDraftsMatching(keyword: String): Int

    @Query("SELECT * FROM saved_contacts ORDER BY updatedAt DESC")
    fun observeSavedContacts(): Flow<List<SavedContactEntity>>

    @Query("SELECT * FROM saved_contacts WHERE LOWER(alias) = LOWER(:query) OR LOWER(displayName) = LOWER(:query) LIMIT 1")
    suspend fun findExactContact(query: String): SavedContactEntity?

    @Query("SELECT * FROM saved_contacts WHERE LOWER(alias) LIKE '%' || LOWER(:query) || '%' OR LOWER(displayName) LIKE '%' || LOWER(:query) || '%' LIMIT 1")
    suspend fun findFuzzyContact(query: String): SavedContactEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedContact(contact: SavedContactEntity): Long
}
