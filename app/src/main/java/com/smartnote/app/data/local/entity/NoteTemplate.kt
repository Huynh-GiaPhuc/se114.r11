package com.smartnote.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "note_templates")
data class NoteTemplate(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String = "",
    val title: String = "",
    val content: String = "",
    val dated: Boolean = false
)
