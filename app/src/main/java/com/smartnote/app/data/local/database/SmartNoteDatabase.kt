package com.smartnote.app.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.smartnote.app.data.local.entity.NotePhoto
import com.smartnote.app.data.local.entity.NoteTemplate
import com.smartnote.app.data.local.dao.TemplateDao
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
        NotePhoto::class,
        NoteTemplate::class
    ],
    version = 4,
    exportSchema = false
)
abstract class SmartNoteDatabase : RoomDatabase() {
    abstract val noteDao: NoteDao
    abstract val templateDao: TemplateDao
    abstract val categoryDao: CategoryDao
    abstract val attachmentDao: AttachmentDao

    companion object {
        const val DATABASE_NAME = "smart_note_db"
        private fun seedTemplate(db: SupportSQLiteDatabase) {
            db.execSQL("INSERT INTO note_templates(name,title,content,dated) VALUES(?,?,?,1)", arrayOf(
                "Mẫu buổi thực hành", "Buổi thực hành",
                "Họ tên – MSSV: \nMôn học – Nhóm: \n\n**1. Mục tiêu**\n\n**2. Dụng cụ và vật liệu**\n\n**3. Các bước thực hiện**\n\n**4. Kết quả và nhận xét**\n\n**5. Kết luận**\n"
            ))
        }
        val initialTemplates = object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) = seedTemplate(db)
        }
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE note_templates (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL, title TEXT NOT NULL, content TEXT NOT NULL, dated INTEGER NOT NULL
                )""")
                seedTemplate(db)
            }
        }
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
