package com.smartnote.app.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.smartnote.app.data.local.entity.NotePhoto
import com.smartnote.app.data.local.dao.AttachmentDao
import com.smartnote.app.data.local.dao.CategoryDao
import com.smartnote.app.data.local.dao.NoteDao
import com.smartnote.app.data.local.entity.AttachmentEntity
import com.smartnote.app.data.local.entity.CategoryEntity
import com.smartnote.app.data.local.entity.NoteCategoryCrossRef
import com.smartnote.app.data.local.entity.NoteEntity

@Database(
    entities = [
        NoteEntity::class,
        CategoryEntity::class,
        NoteCategoryCrossRef::class,
        AttachmentEntity::class,
        NotePhoto::class
    ],
    version = 3,
    exportSchema = false
)
abstract class SmartNoteDatabase : RoomDatabase() {
    abstract val noteDao: NoteDao
    abstract val categoryDao: CategoryDao
    abstract val attachmentDao: AttachmentDao

    companion object {
        const val DATABASE_NAME = "smart_note_db"
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE note_photos (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        noteId INTEGER NOT NULL,
                        jpeg BLOB NOT NULL,
                        FOREIGN KEY(noteId) REFERENCES notes(id) ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX index_note_photos_noteId ON note_photos(noteId)")
            }
        }
    }
}
