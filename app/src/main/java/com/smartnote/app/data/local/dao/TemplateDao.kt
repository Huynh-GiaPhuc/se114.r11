package com.smartnote.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.smartnote.app.data.local.entity.NoteTemplate
import kotlinx.coroutines.flow.Flow

@Dao
interface TemplateDao {
    @Query("SELECT * FROM note_templates ORDER BY id DESC")
    fun observe(): Flow<List<NoteTemplate>>

    @Insert suspend fun add(template: NoteTemplate)
    @Update suspend fun edit(template: NoteTemplate): Int
    @Delete suspend fun delete(template: NoteTemplate): Int
}
