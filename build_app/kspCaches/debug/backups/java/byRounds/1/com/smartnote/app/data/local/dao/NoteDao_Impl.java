package com.smartnote.app.data.local.dao;

import android.database.Cursor;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.collection.LongSparseArray;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityDeletionOrUpdateAdapter;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomDatabaseKt;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.room.util.RelationUtil;
import androidx.room.util.StringUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.smartnote.app.data.local.entity.AttachmentEntity;
import com.smartnote.app.data.local.entity.CategoryEntity;
import com.smartnote.app.data.local.entity.NoteCategoryCrossRef;
import com.smartnote.app.data.local.entity.NoteEntity;
import com.smartnote.app.data.local.entity.NoteWithDetails;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Long;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.StringBuilder;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class NoteDao_Impl implements NoteDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<NoteEntity> __insertionAdapterOfNoteEntity;

  private final EntityInsertionAdapter<NoteCategoryCrossRef> __insertionAdapterOfNoteCategoryCrossRef;

  private final EntityDeletionOrUpdateAdapter<NoteEntity> __deletionAdapterOfNoteEntity;

  private final EntityDeletionOrUpdateAdapter<NoteEntity> __updateAdapterOfNoteEntity;

  private final SharedSQLiteStatement __preparedStmtOfClearCategoriesForNote;

  private final SharedSQLiteStatement __preparedStmtOfMoveNoteToTrash;

  private final SharedSQLiteStatement __preparedStmtOfRestoreNoteFromTrash;

  private final SharedSQLiteStatement __preparedStmtOfDeleteNotePermanently;

  private final SharedSQLiteStatement __preparedStmtOfEmptyTrash;

  public NoteDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfNoteEntity = new EntityInsertionAdapter<NoteEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `notes` (`id`,`title`,`content`,`colorHex`,`isPinned`,`isLocked`,`isTrashed`,`trashedAt`,`createdAt`,`updatedAt`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final NoteEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getTitle());
        statement.bindString(3, entity.getContent());
        statement.bindString(4, entity.getColorHex());
        final int _tmp = entity.isPinned() ? 1 : 0;
        statement.bindLong(5, _tmp);
        final int _tmp_1 = entity.isLocked() ? 1 : 0;
        statement.bindLong(6, _tmp_1);
        final int _tmp_2 = entity.isTrashed() ? 1 : 0;
        statement.bindLong(7, _tmp_2);
        if (entity.getTrashedAt() == null) {
          statement.bindNull(8);
        } else {
          statement.bindLong(8, entity.getTrashedAt());
        }
        statement.bindLong(9, entity.getCreatedAt());
        statement.bindLong(10, entity.getUpdatedAt());
      }
    };
    this.__insertionAdapterOfNoteCategoryCrossRef = new EntityInsertionAdapter<NoteCategoryCrossRef>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR IGNORE INTO `note_category_cross_ref` (`noteId`,`categoryId`) VALUES (?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final NoteCategoryCrossRef entity) {
        statement.bindLong(1, entity.getNoteId());
        statement.bindLong(2, entity.getCategoryId());
      }
    };
    this.__deletionAdapterOfNoteEntity = new EntityDeletionOrUpdateAdapter<NoteEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "DELETE FROM `notes` WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final NoteEntity entity) {
        statement.bindLong(1, entity.getId());
      }
    };
    this.__updateAdapterOfNoteEntity = new EntityDeletionOrUpdateAdapter<NoteEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `notes` SET `id` = ?,`title` = ?,`content` = ?,`colorHex` = ?,`isPinned` = ?,`isLocked` = ?,`isTrashed` = ?,`trashedAt` = ?,`createdAt` = ?,`updatedAt` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final NoteEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getTitle());
        statement.bindString(3, entity.getContent());
        statement.bindString(4, entity.getColorHex());
        final int _tmp = entity.isPinned() ? 1 : 0;
        statement.bindLong(5, _tmp);
        final int _tmp_1 = entity.isLocked() ? 1 : 0;
        statement.bindLong(6, _tmp_1);
        final int _tmp_2 = entity.isTrashed() ? 1 : 0;
        statement.bindLong(7, _tmp_2);
        if (entity.getTrashedAt() == null) {
          statement.bindNull(8);
        } else {
          statement.bindLong(8, entity.getTrashedAt());
        }
        statement.bindLong(9, entity.getCreatedAt());
        statement.bindLong(10, entity.getUpdatedAt());
        statement.bindLong(11, entity.getId());
      }
    };
    this.__preparedStmtOfClearCategoriesForNote = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM note_category_cross_ref WHERE noteId = ?";
        return _query;
      }
    };
    this.__preparedStmtOfMoveNoteToTrash = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE notes SET isTrashed = 1, trashedAt = ?, updatedAt = ? WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfRestoreNoteFromTrash = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE notes SET isTrashed = 0, trashedAt = NULL, updatedAt = ? WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfDeleteNotePermanently = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM notes WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfEmptyTrash = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM notes WHERE isTrashed = 1";
        return _query;
      }
    };
  }

  @Override
  public Object insertNote(final NoteEntity note, final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfNoteEntity.insertAndReturnId(note);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object insertNoteCategoryCrossRef(final NoteCategoryCrossRef crossRef,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfNoteCategoryCrossRef.insert(crossRef);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteNote(final NoteEntity note, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __deletionAdapterOfNoteEntity.handle(note);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object updateNote(final NoteEntity note, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfNoteEntity.handle(note);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object insertNoteWithCategories(final NoteEntity note, final List<Long> categoryIds,
      final Continuation<? super Long> $completion) {
    return RoomDatabaseKt.withTransaction(__db, (__cont) -> NoteDao.DefaultImpls.insertNoteWithCategories(NoteDao_Impl.this, note, categoryIds, __cont), $completion);
  }

  @Override
  public Object updateNoteWithCategories(final NoteEntity note, final List<Long> categoryIds,
      final Continuation<? super Unit> $completion) {
    return RoomDatabaseKt.withTransaction(__db, (__cont) -> NoteDao.DefaultImpls.updateNoteWithCategories(NoteDao_Impl.this, note, categoryIds, __cont), $completion);
  }

  @Override
  public Object clearCategoriesForNote(final long noteId,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfClearCategoriesForNote.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, noteId);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfClearCategoriesForNote.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object moveNoteToTrash(final long id, final long trashedAt,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfMoveNoteToTrash.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, trashedAt);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, trashedAt);
        _argIndex = 3;
        _stmt.bindLong(_argIndex, id);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfMoveNoteToTrash.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object restoreNoteFromTrash(final long id, final long restoredAt,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfRestoreNoteFromTrash.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, restoredAt);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, id);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfRestoreNoteFromTrash.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteNotePermanently(final long id, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteNotePermanently.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, id);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfDeleteNotePermanently.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object emptyTrash(final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfEmptyTrash.acquire();
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfEmptyTrash.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<NoteWithDetails>> getAllActiveNotesWithDetails() {
    final String _sql = "SELECT * FROM notes WHERE isTrashed = 0 ORDER BY isPinned DESC, updatedAt DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, true, new String[] {"note_category_cross_ref",
        "categories", "note_attachments", "notes"}, new Callable<List<NoteWithDetails>>() {
      @Override
      @NonNull
      public List<NoteWithDetails> call() throws Exception {
        __db.beginTransaction();
        try {
          final Cursor _cursor = DBUtil.query(__db, _statement, true, null);
          try {
            final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
            final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
            final int _cursorIndexOfContent = CursorUtil.getColumnIndexOrThrow(_cursor, "content");
            final int _cursorIndexOfColorHex = CursorUtil.getColumnIndexOrThrow(_cursor, "colorHex");
            final int _cursorIndexOfIsPinned = CursorUtil.getColumnIndexOrThrow(_cursor, "isPinned");
            final int _cursorIndexOfIsLocked = CursorUtil.getColumnIndexOrThrow(_cursor, "isLocked");
            final int _cursorIndexOfIsTrashed = CursorUtil.getColumnIndexOrThrow(_cursor, "isTrashed");
            final int _cursorIndexOfTrashedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "trashedAt");
            final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
            final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
            final LongSparseArray<ArrayList<CategoryEntity>> _collectionCategories = new LongSparseArray<ArrayList<CategoryEntity>>();
            final LongSparseArray<ArrayList<AttachmentEntity>> _collectionAttachments = new LongSparseArray<ArrayList<AttachmentEntity>>();
            while (_cursor.moveToNext()) {
              final long _tmpKey;
              _tmpKey = _cursor.getLong(_cursorIndexOfId);
              if (!_collectionCategories.containsKey(_tmpKey)) {
                _collectionCategories.put(_tmpKey, new ArrayList<CategoryEntity>());
              }
              final long _tmpKey_1;
              _tmpKey_1 = _cursor.getLong(_cursorIndexOfId);
              if (!_collectionAttachments.containsKey(_tmpKey_1)) {
                _collectionAttachments.put(_tmpKey_1, new ArrayList<AttachmentEntity>());
              }
            }
            _cursor.moveToPosition(-1);
            __fetchRelationshipcategoriesAscomSmartnoteAppDataLocalEntityCategoryEntity(_collectionCategories);
            __fetchRelationshipnoteAttachmentsAscomSmartnoteAppDataLocalEntityAttachmentEntity(_collectionAttachments);
            final List<NoteWithDetails> _result = new ArrayList<NoteWithDetails>(_cursor.getCount());
            while (_cursor.moveToNext()) {
              final NoteWithDetails _item;
              final NoteEntity _tmpNote;
              final long _tmpId;
              _tmpId = _cursor.getLong(_cursorIndexOfId);
              final String _tmpTitle;
              _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
              final String _tmpContent;
              _tmpContent = _cursor.getString(_cursorIndexOfContent);
              final String _tmpColorHex;
              _tmpColorHex = _cursor.getString(_cursorIndexOfColorHex);
              final boolean _tmpIsPinned;
              final int _tmp;
              _tmp = _cursor.getInt(_cursorIndexOfIsPinned);
              _tmpIsPinned = _tmp != 0;
              final boolean _tmpIsLocked;
              final int _tmp_1;
              _tmp_1 = _cursor.getInt(_cursorIndexOfIsLocked);
              _tmpIsLocked = _tmp_1 != 0;
              final boolean _tmpIsTrashed;
              final int _tmp_2;
              _tmp_2 = _cursor.getInt(_cursorIndexOfIsTrashed);
              _tmpIsTrashed = _tmp_2 != 0;
              final Long _tmpTrashedAt;
              if (_cursor.isNull(_cursorIndexOfTrashedAt)) {
                _tmpTrashedAt = null;
              } else {
                _tmpTrashedAt = _cursor.getLong(_cursorIndexOfTrashedAt);
              }
              final long _tmpCreatedAt;
              _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
              final long _tmpUpdatedAt;
              _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
              _tmpNote = new NoteEntity(_tmpId,_tmpTitle,_tmpContent,_tmpColorHex,_tmpIsPinned,_tmpIsLocked,_tmpIsTrashed,_tmpTrashedAt,_tmpCreatedAt,_tmpUpdatedAt);
              final ArrayList<CategoryEntity> _tmpCategoriesCollection;
              final long _tmpKey_2;
              _tmpKey_2 = _cursor.getLong(_cursorIndexOfId);
              _tmpCategoriesCollection = _collectionCategories.get(_tmpKey_2);
              final ArrayList<AttachmentEntity> _tmpAttachmentsCollection;
              final long _tmpKey_3;
              _tmpKey_3 = _cursor.getLong(_cursorIndexOfId);
              _tmpAttachmentsCollection = _collectionAttachments.get(_tmpKey_3);
              _item = new NoteWithDetails(_tmpNote,_tmpCategoriesCollection,_tmpAttachmentsCollection);
              _result.add(_item);
            }
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            _cursor.close();
          }
        } finally {
          __db.endTransaction();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Flow<NoteWithDetails> getNoteByIdWithDetails(final long id) {
    final String _sql = "SELECT * FROM notes WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, id);
    return CoroutinesRoom.createFlow(__db, true, new String[] {"note_category_cross_ref",
        "categories", "note_attachments", "notes"}, new Callable<NoteWithDetails>() {
      @Override
      @Nullable
      public NoteWithDetails call() throws Exception {
        __db.beginTransaction();
        try {
          final Cursor _cursor = DBUtil.query(__db, _statement, true, null);
          try {
            final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
            final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
            final int _cursorIndexOfContent = CursorUtil.getColumnIndexOrThrow(_cursor, "content");
            final int _cursorIndexOfColorHex = CursorUtil.getColumnIndexOrThrow(_cursor, "colorHex");
            final int _cursorIndexOfIsPinned = CursorUtil.getColumnIndexOrThrow(_cursor, "isPinned");
            final int _cursorIndexOfIsLocked = CursorUtil.getColumnIndexOrThrow(_cursor, "isLocked");
            final int _cursorIndexOfIsTrashed = CursorUtil.getColumnIndexOrThrow(_cursor, "isTrashed");
            final int _cursorIndexOfTrashedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "trashedAt");
            final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
            final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
            final LongSparseArray<ArrayList<CategoryEntity>> _collectionCategories = new LongSparseArray<ArrayList<CategoryEntity>>();
            final LongSparseArray<ArrayList<AttachmentEntity>> _collectionAttachments = new LongSparseArray<ArrayList<AttachmentEntity>>();
            while (_cursor.moveToNext()) {
              final long _tmpKey;
              _tmpKey = _cursor.getLong(_cursorIndexOfId);
              if (!_collectionCategories.containsKey(_tmpKey)) {
                _collectionCategories.put(_tmpKey, new ArrayList<CategoryEntity>());
              }
              final long _tmpKey_1;
              _tmpKey_1 = _cursor.getLong(_cursorIndexOfId);
              if (!_collectionAttachments.containsKey(_tmpKey_1)) {
                _collectionAttachments.put(_tmpKey_1, new ArrayList<AttachmentEntity>());
              }
            }
            _cursor.moveToPosition(-1);
            __fetchRelationshipcategoriesAscomSmartnoteAppDataLocalEntityCategoryEntity(_collectionCategories);
            __fetchRelationshipnoteAttachmentsAscomSmartnoteAppDataLocalEntityAttachmentEntity(_collectionAttachments);
            final NoteWithDetails _result;
            if (_cursor.moveToFirst()) {
              final NoteEntity _tmpNote;
              final long _tmpId;
              _tmpId = _cursor.getLong(_cursorIndexOfId);
              final String _tmpTitle;
              _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
              final String _tmpContent;
              _tmpContent = _cursor.getString(_cursorIndexOfContent);
              final String _tmpColorHex;
              _tmpColorHex = _cursor.getString(_cursorIndexOfColorHex);
              final boolean _tmpIsPinned;
              final int _tmp;
              _tmp = _cursor.getInt(_cursorIndexOfIsPinned);
              _tmpIsPinned = _tmp != 0;
              final boolean _tmpIsLocked;
              final int _tmp_1;
              _tmp_1 = _cursor.getInt(_cursorIndexOfIsLocked);
              _tmpIsLocked = _tmp_1 != 0;
              final boolean _tmpIsTrashed;
              final int _tmp_2;
              _tmp_2 = _cursor.getInt(_cursorIndexOfIsTrashed);
              _tmpIsTrashed = _tmp_2 != 0;
              final Long _tmpTrashedAt;
              if (_cursor.isNull(_cursorIndexOfTrashedAt)) {
                _tmpTrashedAt = null;
              } else {
                _tmpTrashedAt = _cursor.getLong(_cursorIndexOfTrashedAt);
              }
              final long _tmpCreatedAt;
              _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
              final long _tmpUpdatedAt;
              _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
              _tmpNote = new NoteEntity(_tmpId,_tmpTitle,_tmpContent,_tmpColorHex,_tmpIsPinned,_tmpIsLocked,_tmpIsTrashed,_tmpTrashedAt,_tmpCreatedAt,_tmpUpdatedAt);
              final ArrayList<CategoryEntity> _tmpCategoriesCollection;
              final long _tmpKey_2;
              _tmpKey_2 = _cursor.getLong(_cursorIndexOfId);
              _tmpCategoriesCollection = _collectionCategories.get(_tmpKey_2);
              final ArrayList<AttachmentEntity> _tmpAttachmentsCollection;
              final long _tmpKey_3;
              _tmpKey_3 = _cursor.getLong(_cursorIndexOfId);
              _tmpAttachmentsCollection = _collectionAttachments.get(_tmpKey_3);
              _result = new NoteWithDetails(_tmpNote,_tmpCategoriesCollection,_tmpAttachmentsCollection);
            } else {
              _result = null;
            }
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            _cursor.close();
          }
        } finally {
          __db.endTransaction();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Flow<List<NoteWithDetails>> getPinnedNotesWithDetails() {
    final String _sql = "SELECT * FROM notes WHERE isPinned = 1 AND isTrashed = 0 ORDER BY updatedAt DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, true, new String[] {"note_category_cross_ref",
        "categories", "note_attachments", "notes"}, new Callable<List<NoteWithDetails>>() {
      @Override
      @NonNull
      public List<NoteWithDetails> call() throws Exception {
        __db.beginTransaction();
        try {
          final Cursor _cursor = DBUtil.query(__db, _statement, true, null);
          try {
            final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
            final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
            final int _cursorIndexOfContent = CursorUtil.getColumnIndexOrThrow(_cursor, "content");
            final int _cursorIndexOfColorHex = CursorUtil.getColumnIndexOrThrow(_cursor, "colorHex");
            final int _cursorIndexOfIsPinned = CursorUtil.getColumnIndexOrThrow(_cursor, "isPinned");
            final int _cursorIndexOfIsLocked = CursorUtil.getColumnIndexOrThrow(_cursor, "isLocked");
            final int _cursorIndexOfIsTrashed = CursorUtil.getColumnIndexOrThrow(_cursor, "isTrashed");
            final int _cursorIndexOfTrashedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "trashedAt");
            final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
            final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
            final LongSparseArray<ArrayList<CategoryEntity>> _collectionCategories = new LongSparseArray<ArrayList<CategoryEntity>>();
            final LongSparseArray<ArrayList<AttachmentEntity>> _collectionAttachments = new LongSparseArray<ArrayList<AttachmentEntity>>();
            while (_cursor.moveToNext()) {
              final long _tmpKey;
              _tmpKey = _cursor.getLong(_cursorIndexOfId);
              if (!_collectionCategories.containsKey(_tmpKey)) {
                _collectionCategories.put(_tmpKey, new ArrayList<CategoryEntity>());
              }
              final long _tmpKey_1;
              _tmpKey_1 = _cursor.getLong(_cursorIndexOfId);
              if (!_collectionAttachments.containsKey(_tmpKey_1)) {
                _collectionAttachments.put(_tmpKey_1, new ArrayList<AttachmentEntity>());
              }
            }
            _cursor.moveToPosition(-1);
            __fetchRelationshipcategoriesAscomSmartnoteAppDataLocalEntityCategoryEntity(_collectionCategories);
            __fetchRelationshipnoteAttachmentsAscomSmartnoteAppDataLocalEntityAttachmentEntity(_collectionAttachments);
            final List<NoteWithDetails> _result = new ArrayList<NoteWithDetails>(_cursor.getCount());
            while (_cursor.moveToNext()) {
              final NoteWithDetails _item;
              final NoteEntity _tmpNote;
              final long _tmpId;
              _tmpId = _cursor.getLong(_cursorIndexOfId);
              final String _tmpTitle;
              _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
              final String _tmpContent;
              _tmpContent = _cursor.getString(_cursorIndexOfContent);
              final String _tmpColorHex;
              _tmpColorHex = _cursor.getString(_cursorIndexOfColorHex);
              final boolean _tmpIsPinned;
              final int _tmp;
              _tmp = _cursor.getInt(_cursorIndexOfIsPinned);
              _tmpIsPinned = _tmp != 0;
              final boolean _tmpIsLocked;
              final int _tmp_1;
              _tmp_1 = _cursor.getInt(_cursorIndexOfIsLocked);
              _tmpIsLocked = _tmp_1 != 0;
              final boolean _tmpIsTrashed;
              final int _tmp_2;
              _tmp_2 = _cursor.getInt(_cursorIndexOfIsTrashed);
              _tmpIsTrashed = _tmp_2 != 0;
              final Long _tmpTrashedAt;
              if (_cursor.isNull(_cursorIndexOfTrashedAt)) {
                _tmpTrashedAt = null;
              } else {
                _tmpTrashedAt = _cursor.getLong(_cursorIndexOfTrashedAt);
              }
              final long _tmpCreatedAt;
              _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
              final long _tmpUpdatedAt;
              _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
              _tmpNote = new NoteEntity(_tmpId,_tmpTitle,_tmpContent,_tmpColorHex,_tmpIsPinned,_tmpIsLocked,_tmpIsTrashed,_tmpTrashedAt,_tmpCreatedAt,_tmpUpdatedAt);
              final ArrayList<CategoryEntity> _tmpCategoriesCollection;
              final long _tmpKey_2;
              _tmpKey_2 = _cursor.getLong(_cursorIndexOfId);
              _tmpCategoriesCollection = _collectionCategories.get(_tmpKey_2);
              final ArrayList<AttachmentEntity> _tmpAttachmentsCollection;
              final long _tmpKey_3;
              _tmpKey_3 = _cursor.getLong(_cursorIndexOfId);
              _tmpAttachmentsCollection = _collectionAttachments.get(_tmpKey_3);
              _item = new NoteWithDetails(_tmpNote,_tmpCategoriesCollection,_tmpAttachmentsCollection);
              _result.add(_item);
            }
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            _cursor.close();
          }
        } finally {
          __db.endTransaction();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Flow<List<NoteWithDetails>> getTrashedNotesWithDetails() {
    final String _sql = "SELECT * FROM notes WHERE isTrashed = 1 ORDER BY trashedAt DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, true, new String[] {"note_category_cross_ref",
        "categories", "note_attachments", "notes"}, new Callable<List<NoteWithDetails>>() {
      @Override
      @NonNull
      public List<NoteWithDetails> call() throws Exception {
        __db.beginTransaction();
        try {
          final Cursor _cursor = DBUtil.query(__db, _statement, true, null);
          try {
            final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
            final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
            final int _cursorIndexOfContent = CursorUtil.getColumnIndexOrThrow(_cursor, "content");
            final int _cursorIndexOfColorHex = CursorUtil.getColumnIndexOrThrow(_cursor, "colorHex");
            final int _cursorIndexOfIsPinned = CursorUtil.getColumnIndexOrThrow(_cursor, "isPinned");
            final int _cursorIndexOfIsLocked = CursorUtil.getColumnIndexOrThrow(_cursor, "isLocked");
            final int _cursorIndexOfIsTrashed = CursorUtil.getColumnIndexOrThrow(_cursor, "isTrashed");
            final int _cursorIndexOfTrashedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "trashedAt");
            final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
            final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
            final LongSparseArray<ArrayList<CategoryEntity>> _collectionCategories = new LongSparseArray<ArrayList<CategoryEntity>>();
            final LongSparseArray<ArrayList<AttachmentEntity>> _collectionAttachments = new LongSparseArray<ArrayList<AttachmentEntity>>();
            while (_cursor.moveToNext()) {
              final long _tmpKey;
              _tmpKey = _cursor.getLong(_cursorIndexOfId);
              if (!_collectionCategories.containsKey(_tmpKey)) {
                _collectionCategories.put(_tmpKey, new ArrayList<CategoryEntity>());
              }
              final long _tmpKey_1;
              _tmpKey_1 = _cursor.getLong(_cursorIndexOfId);
              if (!_collectionAttachments.containsKey(_tmpKey_1)) {
                _collectionAttachments.put(_tmpKey_1, new ArrayList<AttachmentEntity>());
              }
            }
            _cursor.moveToPosition(-1);
            __fetchRelationshipcategoriesAscomSmartnoteAppDataLocalEntityCategoryEntity(_collectionCategories);
            __fetchRelationshipnoteAttachmentsAscomSmartnoteAppDataLocalEntityAttachmentEntity(_collectionAttachments);
            final List<NoteWithDetails> _result = new ArrayList<NoteWithDetails>(_cursor.getCount());
            while (_cursor.moveToNext()) {
              final NoteWithDetails _item;
              final NoteEntity _tmpNote;
              final long _tmpId;
              _tmpId = _cursor.getLong(_cursorIndexOfId);
              final String _tmpTitle;
              _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
              final String _tmpContent;
              _tmpContent = _cursor.getString(_cursorIndexOfContent);
              final String _tmpColorHex;
              _tmpColorHex = _cursor.getString(_cursorIndexOfColorHex);
              final boolean _tmpIsPinned;
              final int _tmp;
              _tmp = _cursor.getInt(_cursorIndexOfIsPinned);
              _tmpIsPinned = _tmp != 0;
              final boolean _tmpIsLocked;
              final int _tmp_1;
              _tmp_1 = _cursor.getInt(_cursorIndexOfIsLocked);
              _tmpIsLocked = _tmp_1 != 0;
              final boolean _tmpIsTrashed;
              final int _tmp_2;
              _tmp_2 = _cursor.getInt(_cursorIndexOfIsTrashed);
              _tmpIsTrashed = _tmp_2 != 0;
              final Long _tmpTrashedAt;
              if (_cursor.isNull(_cursorIndexOfTrashedAt)) {
                _tmpTrashedAt = null;
              } else {
                _tmpTrashedAt = _cursor.getLong(_cursorIndexOfTrashedAt);
              }
              final long _tmpCreatedAt;
              _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
              final long _tmpUpdatedAt;
              _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
              _tmpNote = new NoteEntity(_tmpId,_tmpTitle,_tmpContent,_tmpColorHex,_tmpIsPinned,_tmpIsLocked,_tmpIsTrashed,_tmpTrashedAt,_tmpCreatedAt,_tmpUpdatedAt);
              final ArrayList<CategoryEntity> _tmpCategoriesCollection;
              final long _tmpKey_2;
              _tmpKey_2 = _cursor.getLong(_cursorIndexOfId);
              _tmpCategoriesCollection = _collectionCategories.get(_tmpKey_2);
              final ArrayList<AttachmentEntity> _tmpAttachmentsCollection;
              final long _tmpKey_3;
              _tmpKey_3 = _cursor.getLong(_cursorIndexOfId);
              _tmpAttachmentsCollection = _collectionAttachments.get(_tmpKey_3);
              _item = new NoteWithDetails(_tmpNote,_tmpCategoriesCollection,_tmpAttachmentsCollection);
              _result.add(_item);
            }
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            _cursor.close();
          }
        } finally {
          __db.endTransaction();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Flow<List<NoteWithDetails>> searchNotesWithDetails(final String query,
      final Long categoryId) {
    final String _sql = "SELECT * FROM notes WHERE isTrashed = 0 AND (title LIKE '%' || ? || '%' OR content LIKE '%' || ? || '%') AND (? IS NULL OR EXISTS (SELECT 1 FROM note_category_cross_ref WHERE noteId = notes.id AND categoryId = ?)) ORDER BY updatedAt DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 4);
    int _argIndex = 1;
    _statement.bindString(_argIndex, query);
    _argIndex = 2;
    _statement.bindString(_argIndex, query);
    _argIndex = 3;
    if (categoryId == null) {
      _statement.bindNull(_argIndex);
    } else {
      _statement.bindLong(_argIndex, categoryId);
    }
    _argIndex = 4;
    if (categoryId == null) {
      _statement.bindNull(_argIndex);
    } else {
      _statement.bindLong(_argIndex, categoryId);
    }
    return CoroutinesRoom.createFlow(__db, true, new String[] {"note_category_cross_ref",
        "categories", "note_attachments", "notes"}, new Callable<List<NoteWithDetails>>() {
      @Override
      @NonNull
      public List<NoteWithDetails> call() throws Exception {
        __db.beginTransaction();
        try {
          final Cursor _cursor = DBUtil.query(__db, _statement, true, null);
          try {
            final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
            final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
            final int _cursorIndexOfContent = CursorUtil.getColumnIndexOrThrow(_cursor, "content");
            final int _cursorIndexOfColorHex = CursorUtil.getColumnIndexOrThrow(_cursor, "colorHex");
            final int _cursorIndexOfIsPinned = CursorUtil.getColumnIndexOrThrow(_cursor, "isPinned");
            final int _cursorIndexOfIsLocked = CursorUtil.getColumnIndexOrThrow(_cursor, "isLocked");
            final int _cursorIndexOfIsTrashed = CursorUtil.getColumnIndexOrThrow(_cursor, "isTrashed");
            final int _cursorIndexOfTrashedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "trashedAt");
            final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
            final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
            final LongSparseArray<ArrayList<CategoryEntity>> _collectionCategories = new LongSparseArray<ArrayList<CategoryEntity>>();
            final LongSparseArray<ArrayList<AttachmentEntity>> _collectionAttachments = new LongSparseArray<ArrayList<AttachmentEntity>>();
            while (_cursor.moveToNext()) {
              final long _tmpKey;
              _tmpKey = _cursor.getLong(_cursorIndexOfId);
              if (!_collectionCategories.containsKey(_tmpKey)) {
                _collectionCategories.put(_tmpKey, new ArrayList<CategoryEntity>());
              }
              final long _tmpKey_1;
              _tmpKey_1 = _cursor.getLong(_cursorIndexOfId);
              if (!_collectionAttachments.containsKey(_tmpKey_1)) {
                _collectionAttachments.put(_tmpKey_1, new ArrayList<AttachmentEntity>());
              }
            }
            _cursor.moveToPosition(-1);
            __fetchRelationshipcategoriesAscomSmartnoteAppDataLocalEntityCategoryEntity(_collectionCategories);
            __fetchRelationshipnoteAttachmentsAscomSmartnoteAppDataLocalEntityAttachmentEntity(_collectionAttachments);
            final List<NoteWithDetails> _result = new ArrayList<NoteWithDetails>(_cursor.getCount());
            while (_cursor.moveToNext()) {
              final NoteWithDetails _item;
              final NoteEntity _tmpNote;
              final long _tmpId;
              _tmpId = _cursor.getLong(_cursorIndexOfId);
              final String _tmpTitle;
              _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
              final String _tmpContent;
              _tmpContent = _cursor.getString(_cursorIndexOfContent);
              final String _tmpColorHex;
              _tmpColorHex = _cursor.getString(_cursorIndexOfColorHex);
              final boolean _tmpIsPinned;
              final int _tmp;
              _tmp = _cursor.getInt(_cursorIndexOfIsPinned);
              _tmpIsPinned = _tmp != 0;
              final boolean _tmpIsLocked;
              final int _tmp_1;
              _tmp_1 = _cursor.getInt(_cursorIndexOfIsLocked);
              _tmpIsLocked = _tmp_1 != 0;
              final boolean _tmpIsTrashed;
              final int _tmp_2;
              _tmp_2 = _cursor.getInt(_cursorIndexOfIsTrashed);
              _tmpIsTrashed = _tmp_2 != 0;
              final Long _tmpTrashedAt;
              if (_cursor.isNull(_cursorIndexOfTrashedAt)) {
                _tmpTrashedAt = null;
              } else {
                _tmpTrashedAt = _cursor.getLong(_cursorIndexOfTrashedAt);
              }
              final long _tmpCreatedAt;
              _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
              final long _tmpUpdatedAt;
              _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
              _tmpNote = new NoteEntity(_tmpId,_tmpTitle,_tmpContent,_tmpColorHex,_tmpIsPinned,_tmpIsLocked,_tmpIsTrashed,_tmpTrashedAt,_tmpCreatedAt,_tmpUpdatedAt);
              final ArrayList<CategoryEntity> _tmpCategoriesCollection;
              final long _tmpKey_2;
              _tmpKey_2 = _cursor.getLong(_cursorIndexOfId);
              _tmpCategoriesCollection = _collectionCategories.get(_tmpKey_2);
              final ArrayList<AttachmentEntity> _tmpAttachmentsCollection;
              final long _tmpKey_3;
              _tmpKey_3 = _cursor.getLong(_cursorIndexOfId);
              _tmpAttachmentsCollection = _collectionAttachments.get(_tmpKey_3);
              _item = new NoteWithDetails(_tmpNote,_tmpCategoriesCollection,_tmpAttachmentsCollection);
              _result.add(_item);
            }
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            _cursor.close();
          }
        } finally {
          __db.endTransaction();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Flow<List<NoteWithDetails>> getNotesByCategoryWithDetails(final long categoryId) {
    final String _sql = "\n"
            + "        SELECT notes.* FROM notes \n"
            + "        INNER JOIN note_category_cross_ref ON notes.id = note_category_cross_ref.noteId \n"
            + "        WHERE note_category_cross_ref.categoryId = ? AND notes.isTrashed = 0 \n"
            + "        ORDER BY notes.isPinned DESC, notes.updatedAt DESC\n"
            + "    ";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, categoryId);
    return CoroutinesRoom.createFlow(__db, true, new String[] {"note_category_cross_ref",
        "categories", "note_attachments", "notes"}, new Callable<List<NoteWithDetails>>() {
      @Override
      @NonNull
      public List<NoteWithDetails> call() throws Exception {
        __db.beginTransaction();
        try {
          final Cursor _cursor = DBUtil.query(__db, _statement, true, null);
          try {
            final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
            final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
            final int _cursorIndexOfContent = CursorUtil.getColumnIndexOrThrow(_cursor, "content");
            final int _cursorIndexOfColorHex = CursorUtil.getColumnIndexOrThrow(_cursor, "colorHex");
            final int _cursorIndexOfIsPinned = CursorUtil.getColumnIndexOrThrow(_cursor, "isPinned");
            final int _cursorIndexOfIsLocked = CursorUtil.getColumnIndexOrThrow(_cursor, "isLocked");
            final int _cursorIndexOfIsTrashed = CursorUtil.getColumnIndexOrThrow(_cursor, "isTrashed");
            final int _cursorIndexOfTrashedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "trashedAt");
            final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
            final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
            final LongSparseArray<ArrayList<CategoryEntity>> _collectionCategories = new LongSparseArray<ArrayList<CategoryEntity>>();
            final LongSparseArray<ArrayList<AttachmentEntity>> _collectionAttachments = new LongSparseArray<ArrayList<AttachmentEntity>>();
            while (_cursor.moveToNext()) {
              final long _tmpKey;
              _tmpKey = _cursor.getLong(_cursorIndexOfId);
              if (!_collectionCategories.containsKey(_tmpKey)) {
                _collectionCategories.put(_tmpKey, new ArrayList<CategoryEntity>());
              }
              final long _tmpKey_1;
              _tmpKey_1 = _cursor.getLong(_cursorIndexOfId);
              if (!_collectionAttachments.containsKey(_tmpKey_1)) {
                _collectionAttachments.put(_tmpKey_1, new ArrayList<AttachmentEntity>());
              }
            }
            _cursor.moveToPosition(-1);
            __fetchRelationshipcategoriesAscomSmartnoteAppDataLocalEntityCategoryEntity(_collectionCategories);
            __fetchRelationshipnoteAttachmentsAscomSmartnoteAppDataLocalEntityAttachmentEntity(_collectionAttachments);
            final List<NoteWithDetails> _result = new ArrayList<NoteWithDetails>(_cursor.getCount());
            while (_cursor.moveToNext()) {
              final NoteWithDetails _item;
              final NoteEntity _tmpNote;
              final long _tmpId;
              _tmpId = _cursor.getLong(_cursorIndexOfId);
              final String _tmpTitle;
              _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
              final String _tmpContent;
              _tmpContent = _cursor.getString(_cursorIndexOfContent);
              final String _tmpColorHex;
              _tmpColorHex = _cursor.getString(_cursorIndexOfColorHex);
              final boolean _tmpIsPinned;
              final int _tmp;
              _tmp = _cursor.getInt(_cursorIndexOfIsPinned);
              _tmpIsPinned = _tmp != 0;
              final boolean _tmpIsLocked;
              final int _tmp_1;
              _tmp_1 = _cursor.getInt(_cursorIndexOfIsLocked);
              _tmpIsLocked = _tmp_1 != 0;
              final boolean _tmpIsTrashed;
              final int _tmp_2;
              _tmp_2 = _cursor.getInt(_cursorIndexOfIsTrashed);
              _tmpIsTrashed = _tmp_2 != 0;
              final Long _tmpTrashedAt;
              if (_cursor.isNull(_cursorIndexOfTrashedAt)) {
                _tmpTrashedAt = null;
              } else {
                _tmpTrashedAt = _cursor.getLong(_cursorIndexOfTrashedAt);
              }
              final long _tmpCreatedAt;
              _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
              final long _tmpUpdatedAt;
              _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
              _tmpNote = new NoteEntity(_tmpId,_tmpTitle,_tmpContent,_tmpColorHex,_tmpIsPinned,_tmpIsLocked,_tmpIsTrashed,_tmpTrashedAt,_tmpCreatedAt,_tmpUpdatedAt);
              final ArrayList<CategoryEntity> _tmpCategoriesCollection;
              final long _tmpKey_2;
              _tmpKey_2 = _cursor.getLong(_cursorIndexOfId);
              _tmpCategoriesCollection = _collectionCategories.get(_tmpKey_2);
              final ArrayList<AttachmentEntity> _tmpAttachmentsCollection;
              final long _tmpKey_3;
              _tmpKey_3 = _cursor.getLong(_cursorIndexOfId);
              _tmpAttachmentsCollection = _collectionAttachments.get(_tmpKey_3);
              _item = new NoteWithDetails(_tmpNote,_tmpCategoriesCollection,_tmpAttachmentsCollection);
              _result.add(_item);
            }
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            _cursor.close();
          }
        } finally {
          __db.endTransaction();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }

  private void __fetchRelationshipcategoriesAscomSmartnoteAppDataLocalEntityCategoryEntity(
      @NonNull final LongSparseArray<ArrayList<CategoryEntity>> _map) {
    if (_map.isEmpty()) {
      return;
    }
    if (_map.size() > RoomDatabase.MAX_BIND_PARAMETER_CNT) {
      RelationUtil.recursiveFetchLongSparseArray(_map, true, (map) -> {
        __fetchRelationshipcategoriesAscomSmartnoteAppDataLocalEntityCategoryEntity(map);
        return Unit.INSTANCE;
      });
      return;
    }
    final StringBuilder _stringBuilder = StringUtil.newStringBuilder();
    _stringBuilder.append("SELECT `categories`.`id` AS `id`,`categories`.`name` AS `name`,`categories`.`colorHex` AS `colorHex`,`categories`.`iconName` AS `iconName`,_junction.`noteId` FROM `note_category_cross_ref` AS _junction INNER JOIN `categories` ON (_junction.`categoryId` = `categories`.`id`) WHERE _junction.`noteId` IN (");
    final int _inputSize = _map.size();
    StringUtil.appendPlaceholders(_stringBuilder, _inputSize);
    _stringBuilder.append(")");
    final String _sql = _stringBuilder.toString();
    final int _argCount = 0 + _inputSize;
    final RoomSQLiteQuery _stmt = RoomSQLiteQuery.acquire(_sql, _argCount);
    int _argIndex = 1;
    for (int i = 0; i < _map.size(); i++) {
      final long _item = _map.keyAt(i);
      _stmt.bindLong(_argIndex, _item);
      _argIndex++;
    }
    final Cursor _cursor = DBUtil.query(__db, _stmt, false, null);
    try {
      // _junction.noteId;
      final int _itemKeyIndex = 4;
      if (_itemKeyIndex == -1) {
        return;
      }
      final int _cursorIndexOfId = 0;
      final int _cursorIndexOfName = 1;
      final int _cursorIndexOfColorHex = 2;
      final int _cursorIndexOfIconName = 3;
      while (_cursor.moveToNext()) {
        final long _tmpKey;
        _tmpKey = _cursor.getLong(_itemKeyIndex);
        final ArrayList<CategoryEntity> _tmpRelation = _map.get(_tmpKey);
        if (_tmpRelation != null) {
          final CategoryEntity _item_1;
          final long _tmpId;
          _tmpId = _cursor.getLong(_cursorIndexOfId);
          final String _tmpName;
          _tmpName = _cursor.getString(_cursorIndexOfName);
          final String _tmpColorHex;
          _tmpColorHex = _cursor.getString(_cursorIndexOfColorHex);
          final String _tmpIconName;
          _tmpIconName = _cursor.getString(_cursorIndexOfIconName);
          _item_1 = new CategoryEntity(_tmpId,_tmpName,_tmpColorHex,_tmpIconName);
          _tmpRelation.add(_item_1);
        }
      }
    } finally {
      _cursor.close();
    }
  }

  private void __fetchRelationshipnoteAttachmentsAscomSmartnoteAppDataLocalEntityAttachmentEntity(
      @NonNull final LongSparseArray<ArrayList<AttachmentEntity>> _map) {
    if (_map.isEmpty()) {
      return;
    }
    if (_map.size() > RoomDatabase.MAX_BIND_PARAMETER_CNT) {
      RelationUtil.recursiveFetchLongSparseArray(_map, true, (map) -> {
        __fetchRelationshipnoteAttachmentsAscomSmartnoteAppDataLocalEntityAttachmentEntity(map);
        return Unit.INSTANCE;
      });
      return;
    }
    final StringBuilder _stringBuilder = StringUtil.newStringBuilder();
    _stringBuilder.append("SELECT `id`,`noteId`,`filePath`,`fileType`,`createdAt` FROM `note_attachments` WHERE `noteId` IN (");
    final int _inputSize = _map.size();
    StringUtil.appendPlaceholders(_stringBuilder, _inputSize);
    _stringBuilder.append(")");
    final String _sql = _stringBuilder.toString();
    final int _argCount = 0 + _inputSize;
    final RoomSQLiteQuery _stmt = RoomSQLiteQuery.acquire(_sql, _argCount);
    int _argIndex = 1;
    for (int i = 0; i < _map.size(); i++) {
      final long _item = _map.keyAt(i);
      _stmt.bindLong(_argIndex, _item);
      _argIndex++;
    }
    final Cursor _cursor = DBUtil.query(__db, _stmt, false, null);
    try {
      final int _itemKeyIndex = CursorUtil.getColumnIndex(_cursor, "noteId");
      if (_itemKeyIndex == -1) {
        return;
      }
      final int _cursorIndexOfId = 0;
      final int _cursorIndexOfNoteId = 1;
      final int _cursorIndexOfFilePath = 2;
      final int _cursorIndexOfFileType = 3;
      final int _cursorIndexOfCreatedAt = 4;
      while (_cursor.moveToNext()) {
        final long _tmpKey;
        _tmpKey = _cursor.getLong(_itemKeyIndex);
        final ArrayList<AttachmentEntity> _tmpRelation = _map.get(_tmpKey);
        if (_tmpRelation != null) {
          final AttachmentEntity _item_1;
          final long _tmpId;
          _tmpId = _cursor.getLong(_cursorIndexOfId);
          final long _tmpNoteId;
          _tmpNoteId = _cursor.getLong(_cursorIndexOfNoteId);
          final String _tmpFilePath;
          _tmpFilePath = _cursor.getString(_cursorIndexOfFilePath);
          final String _tmpFileType;
          _tmpFileType = _cursor.getString(_cursorIndexOfFileType);
          final long _tmpCreatedAt;
          _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
          _item_1 = new AttachmentEntity(_tmpId,_tmpNoteId,_tmpFilePath,_tmpFileType,_tmpCreatedAt);
          _tmpRelation.add(_item_1);
        }
      }
    } finally {
      _cursor.close();
    }
  }
}
