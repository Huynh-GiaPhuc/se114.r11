package com.smartnote.app.ui

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.smartnote.app.data.local.database.SmartNoteDatabase
import com.smartnote.app.data.local.database.NoteBackup
import com.smartnote.app.data.repository.NoteRepositoryImpl
import com.smartnote.app.domain.model.Note
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import java.io.File
import javax.crypto.AEADBadTagException
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NoteRepositoryTest {
    private lateinit var database: SmartNoteDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, SmartNoteDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun repositorySupportsCrudSearchAndCategoryFilter() = runBlocking {
        val categoryId = database.categoryDao.insertCategory(
            com.smartnote.app.data.local.entity.CategoryEntity(0, "Công việc", "#6650a4", "ic_folder")
        )
        val repository = NoteRepositoryImpl(database.noteDao, database.categoryDao, database.attachmentDao)

        val noteId = repository.insertNote(
            Note(title = "Họp tuần", content = "Chuẩn bị báo cáo"),
            listOf(categoryId)
        )

        val inserted = repository.getNoteById(noteId).first()
        assertEquals("Họp tuần", inserted?.title)
        assertEquals(listOf(categoryId), inserted?.categories?.map { it.id })

        val found = repository.searchNotes("báo cáo", categoryId).first()
        assertEquals(1, found.size)
        assertEquals(noteId, found.first().id)

        repository.updateNote(inserted!!.copy(title = "Họp sprint", isPinned = true), listOf(categoryId))
        val updated = repository.searchNotes("Họp sprint", categoryId).first()
        assertEquals("Họp sprint", updated.single().title)
        assertTrue(updated.single().isPinned)

        repository.moveNoteToTrash(noteId)
        assertTrue(repository.getTrashedNotes().first().any { it.id == noteId })
        assertTrue(repository.getAllActiveNotes().first().none { it.id == noteId })

        repository.restoreNote(noteId)
        assertTrue(repository.getAllActiveNotes().first().any { it.id == noteId })

        repository.deleteNotePermanently(noteId)
        assertTrue(repository.getAllActiveNotes().first().none { it.id == noteId })
    }

    @Test
    fun backupRestoresTrashCategoriesAndPhotoAndRejectsWrongPassword() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File.createTempFile("safenote", ".safenote", context.cacheDir)
        val uri = Uri.fromFile(file)
        val backup = NoteBackup(context, database)
        val repository = NoteRepositoryImpl(database.noteDao, database.categoryDao, database.attachmentDao)
        val categoryId = database.categoryDao.insertCategory(
            com.smartnote.app.data.local.entity.CategoryEntity(0, "Học tập", "#6650a4", "ic_folder")
        )
        val photo = byteArrayOf(-1, -40, -1, -39)
        repository.saveWithPhotos(
            Note(title = "Bản ghi bí mật", content = "Nội dung sao lưu"),
            listOf(categoryId), listOf(photo), emptyList()
        )
        val noteId = repository.getAllActiveNotes().first().single().id
        repository.moveNoteToTrash(noteId)

        try {
            backup.exportTo(uri, "mật khẩu sao lưu")
            assertTrue(!file.readBytes().decodeToString().contains("Bản ghi bí mật"))
            repository.deleteNotePermanently(noteId)
            val newId = repository.insertNote(Note(title = "Ghi chú hiện tại", content = "Nội dung hiện tại"))

            try {
                backup.restoreFrom(uri, "mật khẩu không đúng")
                fail("Restore accepted an incorrect password")
            } catch (_: AEADBadTagException) {
                assertEquals("Ghi chú hiện tại", repository.getNoteById(newId).first()?.title)
            }

            backup.restoreFrom(uri, "mật khẩu sao lưu")
            assertTrue(repository.getAllActiveNotes().first().isEmpty())
            val restored = repository.getTrashedNotes().first().single()
            assertEquals(noteId, restored.id)
            assertEquals("Bản ghi bí mật", restored.title)
            assertEquals(listOf(categoryId), restored.categories.map { it.id })
            val restoredPhoto = repository.observePhotos(noteId).first().single()
            assertTrue(restoredPhoto.second.contentEquals(photo))
            repository.saveWithPhotos(restored, listOf(categoryId), emptyList(), listOf(restoredPhoto.first))
            assertTrue(repository.observePhotos(noteId).first().isEmpty())
        } finally {
            file.delete()
        }
    }
}
