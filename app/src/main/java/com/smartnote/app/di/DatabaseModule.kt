package com.smartnote.app.di

import android.content.Context
import androidx.room.Room
import com.smartnote.app.data.local.dao.AttachmentDao
import com.smartnote.app.data.local.dao.CategoryDao
import com.smartnote.app.data.local.dao.NoteDao
import com.smartnote.app.data.local.database.SmartNoteDatabase
import com.smartnote.app.security.CryptoManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import net.sqlcipher.database.SQLiteDatabase
import net.sqlcipher.database.SupportFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideSmartNoteDatabase(
        @ApplicationContext context: Context,
        cryptoManager: CryptoManager
    ): SmartNoteDatabase {
        SQLiteDatabase.loadLibs(context)
        val passphraseBytes = cryptoManager.getOrCreateDatabasePassphrase()
        val factory = SupportFactory(passphraseBytes)

        return Room.databaseBuilder(
            context,
            SmartNoteDatabase::class.java,
            SmartNoteDatabase.DATABASE_NAME
        )
            .openHelperFactory(factory)
            .addCallback(SmartNoteDatabase.initialTemplates)
            .addMigrations(SmartNoteDatabase.MIGRATION_2_3, SmartNoteDatabase.MIGRATION_3_4)
            .fallbackToDestructiveMigration()
            .build()
    }

    @Provides
    fun provideTemplates(database: SmartNoteDatabase) = database.templateDao

    @Provides
    @Singleton
    fun provideNoteDao(database: SmartNoteDatabase): NoteDao {
        return database.noteDao
    }

    @Provides
    @Singleton
    fun provideCategoryDao(database: SmartNoteDatabase): CategoryDao {
        return database.categoryDao
    }

    @Provides
    @Singleton
    fun provideAttachmentDao(database: SmartNoteDatabase): AttachmentDao {
        return database.attachmentDao
    }
}
