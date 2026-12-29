package com.smartnote.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.smartnote.app.data.local.entity.NoteCategoryCrossRef
import com.smartnote.app.data.local.entity.NoteEntity
import com.smartnote.app.data.local.entity.NoteWithDetails
import com.smartnote.app.data.local.entity.NotePhoto
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query("SELECT * FROM note_photos WHERE noteId = :noteId ORDER BY id")
    fun observePhotos(noteId: Long): Flow<List<NotePhoto>>

    @Insert
    suspend fun insertPhotos(photos: List<NotePhoto>)

    @Query("DELETE FROM note_photos WHERE noteId = :noteId AND id IN (:ids)")
    suspend fun removePhotos(noteId: Long, ids: List<Long>)

    @Query("UPDATE note_photos SET jpeg = :jpeg WHERE noteId = :noteId AND id = :photoId")
    suspend fun replacePhoto(noteId: Long, photoId: Long, jpeg: ByteArray): Int

    @Transaction
    suspend fun saveWithPhotos(note: NoteEntity, categoryIds: List<Long>, photos: List<ByteArray>, removed: List<Long>,
        edits: Map<Long, ByteArray>): Long {
        val id = if (note.id == 0L) insertNoteWithCategories(note, categoryIds) else {
            updateNoteWithCategories(note, categoryIds)
            note.id
        }
        if (removed.isNotEmpty()) removePhotos(id, removed)
        edits.forEach { (photoId, jpeg) ->
            if (photoId !in removed) check(replacePhoto(id, photoId, jpeg) == 1)
        }
        if (photos.isNotEmpty()) insertPhotos(photos.map { NotePhoto(noteId = id, jpeg = it) })
        return id
    }
    @Transaction
    @Query("SELECT * FROM notes WHERE isTrashed = 0 ORDER BY isPinned DESC, updatedAt DESC")
    fun getAllActiveNotesWithDetails(): Flow<List<NoteWithDetails>>

    @Transaction
    @Query("SELECT * FROM notes WHERE id = :id")
    fun getNoteByIdWithDetails(id: Long): Flow<NoteWithDetails?>

    @Transaction
    @Query("SELECT * FROM notes WHERE isPinned = 1 AND isTrashed = 0 ORDER BY updatedAt DESC")
    fun getPinnedNotesWithDetails(): Flow<List<NoteWithDetails>>

    @Transaction
    @Query("SELECT * FROM notes WHERE isTrashed = 1 ORDER BY trashedAt DESC")
    fun getTrashedNotesWithDetails(): Flow<List<NoteWithDetails>>

    @Transaction
    @Query("SELECT * FROM notes WHERE isTrashed = 0 AND (title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%') AND (:categoryId IS NULL OR EXISTS (SELECT 1 FROM note_category_cross_ref WHERE noteId = notes.id AND categoryId = :categoryId)) ORDER BY updatedAt DESC")
    fun searchNotesWithDetails(query: String, categoryId: Long? = null): Flow<List<NoteWithDetails>>

    @Transaction
    @Query("""
        SELECT notes.* FROM notes 
        INNER JOIN note_category_cross_ref ON notes.id = note_category_cross_ref.noteId 
        WHERE note_category_cross_ref.categoryId = :categoryId AND notes.isTrashed = 0 
        ORDER BY notes.isPinned DESC, notes.updatedAt DESC
    """)
    fun getNotesByCategoryWithDetails(categoryId: Long): Flow<List<NoteWithDetails>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity): Long

    @Update
    suspend fun updateNote(note: NoteEntity)

    @Delete
    suspend fun deleteNote(note: NoteEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNoteCategoryCrossRef(crossRef: NoteCategoryCrossRef)

    @Query("DELETE FROM note_category_cross_ref WHERE noteId = :noteId")
    suspend fun clearCategoriesForNote(noteId: Long)

    @Transaction
    suspend fun insertNoteWithCategories(note: NoteEntity, categoryIds: List<Long>): Long {
        val noteId = insertNote(note)
        categoryIds.distinct().forEach { categoryId ->
            insertNoteCategoryCrossRef(NoteCategoryCrossRef(noteId, categoryId))
        }
        return noteId
    }

    @Transaction
    suspend fun updateNoteWithCategories(note: NoteEntity, categoryIds: List<Long>) {
        updateNote(note)
        clearCategoriesForNote(note.id)
        categoryIds.distinct().forEach { categoryId ->
            insertNoteCategoryCrossRef(NoteCategoryCrossRef(note.id, categoryId))
        }
    }

    @Query("UPDATE notes SET isTrashed = 1, trashedAt = :trashedAt, updatedAt = :trashedAt WHERE id = :id")
    suspend fun moveNoteToTrash(id: Long, trashedAt: Long = System.currentTimeMillis())

    @Query("UPDATE notes SET isTrashed = 0, trashedAt = NULL, updatedAt = :restoredAt WHERE id = :id")
    suspend fun restoreNoteFromTrash(id: Long, restoredAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNotePermanently(id: Long)

    @Query("DELETE FROM notes WHERE isTrashed = 1")
    suspend fun emptyTrash()
}
