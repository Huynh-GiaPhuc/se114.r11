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

    @Test
    fun editedImageKeepsPositionAndAppearsInPaginatedReport() = runBlocking {
        val repository = NoteRepositoryImpl(database.noteDao, database.categoryDao, database.attachmentDao)
        fun jpeg(color: Int): ByteArray {
            val image = android.graphics.Bitmap.createBitmap(64, 64, android.graphics.Bitmap.Config.ARGB_8888)
            image.eraseColor(color)
            return java.io.ByteArrayOutputStream().also {
                check(image.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, it))
            }.toByteArray()
        }
        val blue = jpeg(android.graphics.Color.BLUE)
        val red = jpeg(android.graphics.Color.RED)
        repository.saveWithPhotos(Note(title = "Thực hành", content = "Kết quả\n".repeat(110)),
            emptyList(), listOf(blue, blue), emptyList())
        val note = repository.getAllActiveNotes().first().single()
        val before = repository.observePhotos(note.id).first()
        repository.saveWithPhotos(note, emptyList(), emptyList(), emptyList(), mapOf(before.first().first to red))
        val after = repository.observePhotos(note.id).first()
        assertEquals(before.map { it.first }, after.map { it.first })
        assertTrue(after.first().second.contentEquals(red))
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File.createTempFile("lab", ".pdf", context.cacheDir)
        try {
            file.outputStream().use { writeReport(it, note, after.map { pair -> pair.second }) }
            val fd = android.os.ParcelFileDescriptor.open(file, android.os.ParcelFileDescriptor.MODE_READ_ONLY)
            android.graphics.pdf.PdfRenderer(fd).use { pdf ->
                assertTrue(pdf.pageCount >= 4)
                listOf(0, 1).forEach { index ->
                    pdf.openPage(pdf.pageCount - 2 + index).use { page ->
                        val pixels = android.graphics.Bitmap.createBitmap(page.width, page.height, android.graphics.Bitmap.Config.ARGB_8888)
                        page.render(pixels, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        val rgb = pixels.getPixel(290, 420)
                        assertEquals(index == 0, android.graphics.Color.red(rgb) > android.graphics.Color.blue(rgb))
                    }
                }
            }
        } finally {
            file.delete()
        }
    }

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
