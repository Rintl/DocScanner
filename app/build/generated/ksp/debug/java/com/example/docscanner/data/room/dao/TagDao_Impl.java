package com.example.docscanner.data.room.dao;

import android.database.Cursor;
import android.os.CancellationSignal;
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
import com.example.docscanner.data.room.converter.Converters;
import com.example.docscanner.data.room.entity.DocumentEntity;
import data.entity.DocumentTagCrossRef;
import com.example.docscanner.data.room.entity.TagEntity;
import com.example.docscanner.data.room.relation.TagWithDocuments;
import java.lang.Boolean;
import java.lang.Class;
import java.lang.Double;
import java.lang.Exception;
import java.lang.Integer;
import java.lang.Long;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.StringBuilder;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class TagDao_Impl implements TagDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<TagEntity> __insertionAdapterOfTagEntity;

  private final Converters __converters = new Converters();

  private final EntityInsertionAdapter<DocumentTagCrossRef> __insertionAdapterOfDocumentTagCrossRef;

  private final EntityDeletionOrUpdateAdapter<TagEntity> __deletionAdapterOfTagEntity;

  private final EntityDeletionOrUpdateAdapter<DocumentTagCrossRef> __deletionAdapterOfDocumentTagCrossRef;

  private final EntityDeletionOrUpdateAdapter<TagEntity> __updateAdapterOfTagEntity;

  private final SharedSQLiteStatement __preparedStmtOfRemoveAllTagsFromDocument;

  private final SharedSQLiteStatement __preparedStmtOfIncrementTagUsage;

  private final SharedSQLiteStatement __preparedStmtOfUpdateTagColor;

  public TagDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfTagEntity = new EntityInsertionAdapter<TagEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR IGNORE INTO `tags` (`id`,`name`,`color`,`usage_count`,`is_system`,`created_at`) VALUES (nullif(?, 0),?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final TagEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getName());
        statement.bindString(3, entity.getColor());
        statement.bindLong(4, entity.getUsageCount());
        final int _tmp = __converters.fromBoolean(entity.isSystem());
        statement.bindLong(5, _tmp);
        statement.bindLong(6, entity.getCreatedAt());
      }
    };
    this.__insertionAdapterOfDocumentTagCrossRef = new EntityInsertionAdapter<DocumentTagCrossRef>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `document_tag_cross_ref` (`document_id`,`tag_id`,`added_at`) VALUES (?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final DocumentTagCrossRef entity) {
        statement.bindLong(1, entity.getDocumentId());
        statement.bindLong(2, entity.getTagId());
        statement.bindLong(3, entity.getAddedAt());
      }
    };
    this.__deletionAdapterOfTagEntity = new EntityDeletionOrUpdateAdapter<TagEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "DELETE FROM `tags` WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final TagEntity entity) {
        statement.bindLong(1, entity.getId());
      }
    };
    this.__deletionAdapterOfDocumentTagCrossRef = new EntityDeletionOrUpdateAdapter<DocumentTagCrossRef>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "DELETE FROM `document_tag_cross_ref` WHERE `document_id` = ? AND `tag_id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final DocumentTagCrossRef entity) {
        statement.bindLong(1, entity.getDocumentId());
        statement.bindLong(2, entity.getTagId());
      }
    };
    this.__updateAdapterOfTagEntity = new EntityDeletionOrUpdateAdapter<TagEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `tags` SET `id` = ?,`name` = ?,`color` = ?,`usage_count` = ?,`is_system` = ?,`created_at` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final TagEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getName());
        statement.bindString(3, entity.getColor());
        statement.bindLong(4, entity.getUsageCount());
        final int _tmp = __converters.fromBoolean(entity.isSystem());
        statement.bindLong(5, _tmp);
        statement.bindLong(6, entity.getCreatedAt());
        statement.bindLong(7, entity.getId());
      }
    };
    this.__preparedStmtOfRemoveAllTagsFromDocument = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM document_tag_cross_ref WHERE document_id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfIncrementTagUsage = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE tags SET usage_count = usage_count + 1 WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfUpdateTagColor = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE tags SET color = ? WHERE id = ?";
        return _query;
      }
    };
  }

  @Override
  public Object insertTag(final TagEntity tag, final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfTagEntity.insertAndReturnId(tag);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object addTagToDocument(final DocumentTagCrossRef documentTagCrossRef,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfDocumentTagCrossRef.insert(documentTagCrossRef);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteTag(final TagEntity tag, final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        int _total = 0;
        __db.beginTransaction();
        try {
          _total += __deletionAdapterOfTagEntity.handle(tag);
          __db.setTransactionSuccessful();
          return _total;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object removeTagFromDocument(final DocumentTagCrossRef documentTagCrossRef,
      final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        int _total = 0;
        __db.beginTransaction();
        try {
          _total += __deletionAdapterOfDocumentTagCrossRef.handle(documentTagCrossRef);
          __db.setTransactionSuccessful();
          return _total;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object updateTag(final TagEntity tag, final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        int _total = 0;
        __db.beginTransaction();
        try {
          _total += __updateAdapterOfTagEntity.handle(tag);
          __db.setTransactionSuccessful();
          return _total;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object createTagsFromKeywords(final long documentId, final String keywords,
      final Continuation<? super Unit> $completion) {
    return RoomDatabaseKt.withTransaction(__db, (__cont) -> TagDao.DefaultImpls.createTagsFromKeywords(TagDao_Impl.this, documentId, keywords, __cont), $completion);
  }

  @Override
  public Object removeAllTagsFromDocument(final long documentId,
      final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfRemoveAllTagsFromDocument.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, documentId);
        try {
          __db.beginTransaction();
          try {
            final Integer _result = _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfRemoveAllTagsFromDocument.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object incrementTagUsage(final long tagId,
      final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfIncrementTagUsage.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, tagId);
        try {
          __db.beginTransaction();
          try {
            final Integer _result = _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfIncrementTagUsage.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object updateTagColor(final long tagId, final String color,
      final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfUpdateTagColor.acquire();
        int _argIndex = 1;
        _stmt.bindString(_argIndex, color);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, tagId);
        try {
          __db.beginTransaction();
          try {
            final Integer _result = _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfUpdateTagColor.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<TagEntity>> getAllTags() {
    final String _sql = "SELECT `tags`.`id` AS `id`, `tags`.`name` AS `name`, `tags`.`color` AS `color`, `tags`.`usage_count` AS `usage_count`, `tags`.`is_system` AS `is_system`, `tags`.`created_at` AS `created_at` FROM tags ORDER BY name ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"tags"}, new Callable<List<TagEntity>>() {
      @Override
      @NonNull
      public List<TagEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = 0;
          final int _cursorIndexOfName = 1;
          final int _cursorIndexOfColor = 2;
          final int _cursorIndexOfUsageCount = 3;
          final int _cursorIndexOfIsSystem = 4;
          final int _cursorIndexOfCreatedAt = 5;
          final List<TagEntity> _result = new ArrayList<TagEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final TagEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpColor;
            _tmpColor = _cursor.getString(_cursorIndexOfColor);
            final int _tmpUsageCount;
            _tmpUsageCount = _cursor.getInt(_cursorIndexOfUsageCount);
            final boolean _tmpIsSystem;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsSystem);
            _tmpIsSystem = __converters.toBoolean(_tmp);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            _item = new TagEntity(_tmpId,_tmpName,_tmpColor,_tmpUsageCount,_tmpIsSystem,_tmpCreatedAt);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Flow<List<TagEntity>> getPopularTags(final int limit) {
    final String _sql = "SELECT * FROM tags ORDER BY usage_count DESC LIMIT ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, limit);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"tags"}, new Callable<List<TagEntity>>() {
      @Override
      @NonNull
      public List<TagEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfColor = CursorUtil.getColumnIndexOrThrow(_cursor, "color");
          final int _cursorIndexOfUsageCount = CursorUtil.getColumnIndexOrThrow(_cursor, "usage_count");
          final int _cursorIndexOfIsSystem = CursorUtil.getColumnIndexOrThrow(_cursor, "is_system");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "created_at");
          final List<TagEntity> _result = new ArrayList<TagEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final TagEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpColor;
            _tmpColor = _cursor.getString(_cursorIndexOfColor);
            final int _tmpUsageCount;
            _tmpUsageCount = _cursor.getInt(_cursorIndexOfUsageCount);
            final boolean _tmpIsSystem;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsSystem);
            _tmpIsSystem = __converters.toBoolean(_tmp);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            _item = new TagEntity(_tmpId,_tmpName,_tmpColor,_tmpUsageCount,_tmpIsSystem,_tmpCreatedAt);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object getTagById(final long tagId, final Continuation<? super TagEntity> $completion) {
    final String _sql = "SELECT * FROM tags WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, tagId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<TagEntity>() {
      @Override
      @Nullable
      public TagEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfColor = CursorUtil.getColumnIndexOrThrow(_cursor, "color");
          final int _cursorIndexOfUsageCount = CursorUtil.getColumnIndexOrThrow(_cursor, "usage_count");
          final int _cursorIndexOfIsSystem = CursorUtil.getColumnIndexOrThrow(_cursor, "is_system");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "created_at");
          final TagEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpColor;
            _tmpColor = _cursor.getString(_cursorIndexOfColor);
            final int _tmpUsageCount;
            _tmpUsageCount = _cursor.getInt(_cursorIndexOfUsageCount);
            final boolean _tmpIsSystem;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsSystem);
            _tmpIsSystem = __converters.toBoolean(_tmp);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            _result = new TagEntity(_tmpId,_tmpName,_tmpColor,_tmpUsageCount,_tmpIsSystem,_tmpCreatedAt);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getTagByName(final String name, final Continuation<? super TagEntity> $completion) {
    final String _sql = "SELECT * FROM tags WHERE name = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, name);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<TagEntity>() {
      @Override
      @Nullable
      public TagEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfColor = CursorUtil.getColumnIndexOrThrow(_cursor, "color");
          final int _cursorIndexOfUsageCount = CursorUtil.getColumnIndexOrThrow(_cursor, "usage_count");
          final int _cursorIndexOfIsSystem = CursorUtil.getColumnIndexOrThrow(_cursor, "is_system");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "created_at");
          final TagEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpColor;
            _tmpColor = _cursor.getString(_cursorIndexOfColor);
            final int _tmpUsageCount;
            _tmpUsageCount = _cursor.getInt(_cursorIndexOfUsageCount);
            final boolean _tmpIsSystem;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsSystem);
            _tmpIsSystem = __converters.toBoolean(_tmp);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            _result = new TagEntity(_tmpId,_tmpName,_tmpColor,_tmpUsageCount,_tmpIsSystem,_tmpCreatedAt);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<TagEntity>> getTagsForDocument(final long documentId) {
    final String _sql = "\n"
            + "        SELECT t.* FROM tags t\n"
            + "        JOIN document_tag_cross_ref dt ON t.id = dt.tag_id\n"
            + "        WHERE dt.document_id = ?\n"
            + "        ORDER BY t.name ASC\n"
            + "        ";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, documentId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"tags",
        "document_tag_cross_ref"}, new Callable<List<TagEntity>>() {
      @Override
      @NonNull
      public List<TagEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfColor = CursorUtil.getColumnIndexOrThrow(_cursor, "color");
          final int _cursorIndexOfUsageCount = CursorUtil.getColumnIndexOrThrow(_cursor, "usage_count");
          final int _cursorIndexOfIsSystem = CursorUtil.getColumnIndexOrThrow(_cursor, "is_system");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "created_at");
          final List<TagEntity> _result = new ArrayList<TagEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final TagEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpColor;
            _tmpColor = _cursor.getString(_cursorIndexOfColor);
            final int _tmpUsageCount;
            _tmpUsageCount = _cursor.getInt(_cursorIndexOfUsageCount);
            final boolean _tmpIsSystem;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsSystem);
            _tmpIsSystem = __converters.toBoolean(_tmp);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            _item = new TagEntity(_tmpId,_tmpName,_tmpColor,_tmpUsageCount,_tmpIsSystem,_tmpCreatedAt);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object getTagWithDocuments(final long tagId,
      final Continuation<? super TagWithDocuments> $completion) {
    final String _sql = "SELECT * FROM tags WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, tagId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, true, _cancellationSignal, new Callable<TagWithDocuments>() {
      @Override
      @Nullable
      public TagWithDocuments call() throws Exception {
        __db.beginTransaction();
        try {
          final Cursor _cursor = DBUtil.query(__db, _statement, true, null);
          try {
            final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
            final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
            final int _cursorIndexOfColor = CursorUtil.getColumnIndexOrThrow(_cursor, "color");
            final int _cursorIndexOfUsageCount = CursorUtil.getColumnIndexOrThrow(_cursor, "usage_count");
            final int _cursorIndexOfIsSystem = CursorUtil.getColumnIndexOrThrow(_cursor, "is_system");
            final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "created_at");
            final LongSparseArray<ArrayList<DocumentEntity>> _collectionDocuments = new LongSparseArray<ArrayList<DocumentEntity>>();
            while (_cursor.moveToNext()) {
              final long _tmpKey;
              _tmpKey = _cursor.getLong(_cursorIndexOfId);
              if (!_collectionDocuments.containsKey(_tmpKey)) {
                _collectionDocuments.put(_tmpKey, new ArrayList<DocumentEntity>());
              }
            }
            _cursor.moveToPosition(-1);
            __fetchRelationshipdocumentsAscomExampleDocscannerDataRoomEntityDocumentEntity(_collectionDocuments);
            final TagWithDocuments _result;
            if (_cursor.moveToFirst()) {
              final TagEntity _tmpTag;
              final long _tmpId;
              _tmpId = _cursor.getLong(_cursorIndexOfId);
              final String _tmpName;
              _tmpName = _cursor.getString(_cursorIndexOfName);
              final String _tmpColor;
              _tmpColor = _cursor.getString(_cursorIndexOfColor);
              final int _tmpUsageCount;
              _tmpUsageCount = _cursor.getInt(_cursorIndexOfUsageCount);
              final boolean _tmpIsSystem;
              final int _tmp;
              _tmp = _cursor.getInt(_cursorIndexOfIsSystem);
              _tmpIsSystem = __converters.toBoolean(_tmp);
              final long _tmpCreatedAt;
              _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
              _tmpTag = new TagEntity(_tmpId,_tmpName,_tmpColor,_tmpUsageCount,_tmpIsSystem,_tmpCreatedAt);
              final ArrayList<DocumentEntity> _tmpDocumentsCollection;
              final long _tmpKey_1;
              _tmpKey_1 = _cursor.getLong(_cursorIndexOfId);
              _tmpDocumentsCollection = _collectionDocuments.get(_tmpKey_1);
              _result = new TagWithDocuments(_tmpTag,_tmpDocumentsCollection);
            } else {
              _result = null;
            }
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            _cursor.close();
            _statement.release();
          }
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<DocumentEntity>> getDocumentsWithTag(final long tagId) {
    final String _sql = "\n"
            + "        SELECT d.* FROM documents d\n"
            + "        JOIN document_tag_cross_ref dt ON d.id = dt.document_id\n"
            + "        WHERE dt.tag_id = ? AND d.is_archived = 0\n"
            + "        ORDER BY d.date_modified DESC\n"
            + "        ";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, tagId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"documents",
        "document_tag_cross_ref"}, new Callable<List<DocumentEntity>>() {
      @Override
      @NonNull
      public List<DocumentEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfCategoryId = CursorUtil.getColumnIndexOrThrow(_cursor, "category_id");
          final int _cursorIndexOfTextContent = CursorUtil.getColumnIndexOrThrow(_cursor, "text_content");
          final int _cursorIndexOfImagePath = CursorUtil.getColumnIndexOrThrow(_cursor, "image_path");
          final int _cursorIndexOfDateCreated = CursorUtil.getColumnIndexOrThrow(_cursor, "date_created");
          final int _cursorIndexOfDateModified = CursorUtil.getColumnIndexOrThrow(_cursor, "date_modified");
          final int _cursorIndexOfKeywords = CursorUtil.getColumnIndexOrThrow(_cursor, "keywords");
          final int _cursorIndexOfIsFavorite = CursorUtil.getColumnIndexOrThrow(_cursor, "is_favorite");
          final int _cursorIndexOfIsArchived = CursorUtil.getColumnIndexOrThrow(_cursor, "is_archived");
          final int _cursorIndexOfOcrConfidence = CursorUtil.getColumnIndexOrThrow(_cursor, "ocr_confidence");
          final int _cursorIndexOfOcrLanguage = CursorUtil.getColumnIndexOrThrow(_cursor, "ocr_language");
          final int _cursorIndexOfFileSize = CursorUtil.getColumnIndexOrThrow(_cursor, "file_size");
          final int _cursorIndexOfThumbnailPath = CursorUtil.getColumnIndexOrThrow(_cursor, "thumbnail_path");
          final int _cursorIndexOfUuid = CursorUtil.getColumnIndexOrThrow(_cursor, "uuid");
          final int _cursorIndexOfDocumentNumber = CursorUtil.getColumnIndexOrThrow(_cursor, "document_number");
          final int _cursorIndexOfDocumentDate = CursorUtil.getColumnIndexOrThrow(_cursor, "document_date");
          final int _cursorIndexOfAmount = CursorUtil.getColumnIndexOrThrow(_cursor, "amount");
          final int _cursorIndexOfVendorName = CursorUtil.getColumnIndexOrThrow(_cursor, "vendor_name");
          final int _cursorIndexOfCurrency = CursorUtil.getColumnIndexOrThrow(_cursor, "currency");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfSyncStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "sync_status");
          final int _cursorIndexOfValidationStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "validation_status");
          final List<DocumentEntity> _result = new ArrayList<DocumentEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final DocumentEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final long _tmpCategoryId;
            _tmpCategoryId = _cursor.getLong(_cursorIndexOfCategoryId);
            final String _tmpTextContent;
            _tmpTextContent = _cursor.getString(_cursorIndexOfTextContent);
            final String _tmpImagePath;
            _tmpImagePath = _cursor.getString(_cursorIndexOfImagePath);
            final Date _tmpDateCreated;
            final Date _tmpDateModified;
            final String _tmpKeywords;
            _tmpKeywords = _cursor.getString(_cursorIndexOfKeywords);
            final boolean _tmpIsFavorite;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsFavorite);
            _tmpIsFavorite = __converters.toBoolean(_tmp);
            final boolean _tmpIsArchived;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsArchived);
            _tmpIsArchived = __converters.toBoolean(_tmp_1);
            final float _tmpOcrConfidence;
            _tmpOcrConfidence = _cursor.getFloat(_cursorIndexOfOcrConfidence);
            final String _tmpOcrLanguage;
            _tmpOcrLanguage = _cursor.getString(_cursorIndexOfOcrLanguage);
            final long _tmpFileSize;
            _tmpFileSize = _cursor.getLong(_cursorIndexOfFileSize);
            final String _tmpThumbnailPath;
            _tmpThumbnailPath = _cursor.getString(_cursorIndexOfThumbnailPath);
            final String _tmpUuid;
            _tmpUuid = _cursor.getString(_cursorIndexOfUuid);
            final String _tmpDocumentNumber;
            if (_cursor.isNull(_cursorIndexOfDocumentNumber)) {
              _tmpDocumentNumber = null;
            } else {
              _tmpDocumentNumber = _cursor.getString(_cursorIndexOfDocumentNumber);
            }
            final Date _tmpDocumentDate;
            final Double _tmpAmount;
            if (_cursor.isNull(_cursorIndexOfAmount)) {
              _tmpAmount = null;
            } else {
              _tmpAmount = _cursor.getDouble(_cursorIndexOfAmount);
            }
            final String _tmpVendorName;
            if (_cursor.isNull(_cursorIndexOfVendorName)) {
              _tmpVendorName = null;
            } else {
              _tmpVendorName = _cursor.getString(_cursorIndexOfVendorName);
            }
            final String _tmpCurrency;
            if (_cursor.isNull(_cursorIndexOfCurrency)) {
              _tmpCurrency = null;
            } else {
              _tmpCurrency = _cursor.getString(_cursorIndexOfCurrency);
            }
            final String _tmpStatus;
            if (_cursor.isNull(_cursorIndexOfStatus)) {
              _tmpStatus = null;
            } else {
              _tmpStatus = _cursor.getString(_cursorIndexOfStatus);
            }
            final int _tmpSyncStatus;
            _tmpSyncStatus = _cursor.getInt(_cursorIndexOfSyncStatus);
            final int _tmpValidationStatus;
            _tmpValidationStatus = _cursor.getInt(_cursorIndexOfValidationStatus);
            _item = new DocumentEntity(_tmpId,_tmpTitle,_tmpCategoryId,_tmpTextContent,_tmpImagePath,_tmpDateCreated,_tmpDateModified,_tmpKeywords,_tmpIsFavorite,_tmpIsArchived,_tmpOcrConfidence,_tmpOcrLanguage,_tmpFileSize,_tmpThumbnailPath,_tmpUuid,_tmpDocumentNumber,_tmpDocumentDate,_tmpAmount,_tmpVendorName,_tmpCurrency,_tmpStatus,_tmpSyncStatus,_tmpValidationStatus);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object isTagExists(final String name, final Continuation<? super Boolean> $completion) {
    final String _sql = "SELECT EXISTS(SELECT 1 FROM tags WHERE name = ? LIMIT 1)";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, name);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<Boolean>() {
      @Override
      @NonNull
      public Boolean call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final Boolean _result;
          if (_cursor.moveToFirst()) {
            final int _tmp;
            _tmp = _cursor.getInt(0);
            _result = __converters.toBoolean(_tmp);
          } else {
            _result = false;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getTagUsageCount(final long tagId,
      final Continuation<? super Integer> $completion) {
    final String _sql = "SELECT COUNT(*) FROM document_tag_cross_ref WHERE tag_id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, tagId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final Integer _result;
          if (_cursor.moveToFirst()) {
            final int _tmp;
            _tmp = _cursor.getInt(0);
            _result = _tmp;
          } else {
            _result = 0;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }

  private void __fetchRelationshipdocumentsAscomExampleDocscannerDataRoomEntityDocumentEntity(
      @NonNull final LongSparseArray<ArrayList<DocumentEntity>> _map) {
    if (_map.isEmpty()) {
      return;
    }
    if (_map.size() > RoomDatabase.MAX_BIND_PARAMETER_CNT) {
      RelationUtil.recursiveFetchLongSparseArray(_map, true, (map) -> {
        __fetchRelationshipdocumentsAscomExampleDocscannerDataRoomEntityDocumentEntity(map);
        return Unit.INSTANCE;
      });
      return;
    }
    final StringBuilder _stringBuilder = StringUtil.newStringBuilder();
    _stringBuilder.append("SELECT `documents`.`id` AS `id`,`documents`.`title` AS `title`,`documents`.`category_id` AS `category_id`,`documents`.`text_content` AS `text_content`,`documents`.`image_path` AS `image_path`,`documents`.`date_created` AS `date_created`,`documents`.`date_modified` AS `date_modified`,`documents`.`keywords` AS `keywords`,`documents`.`is_favorite` AS `is_favorite`,`documents`.`is_archived` AS `is_archived`,`documents`.`ocr_confidence` AS `ocr_confidence`,`documents`.`ocr_language` AS `ocr_language`,`documents`.`file_size` AS `file_size`,`documents`.`thumbnail_path` AS `thumbnail_path`,`documents`.`uuid` AS `uuid`,`documents`.`document_number` AS `document_number`,`documents`.`document_date` AS `document_date`,`documents`.`amount` AS `amount`,`documents`.`vendor_name` AS `vendor_name`,`documents`.`currency` AS `currency`,`documents`.`status` AS `status`,`documents`.`sync_status` AS `sync_status`,`documents`.`validation_status` AS `validation_status`,_junction.`tag_id` FROM `document_tag_cross_ref` AS _junction INNER JOIN `documents` ON (_junction.`document_id` = `documents`.`id`) WHERE _junction.`tag_id` IN (");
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
      // _junction.tag_id;
      final int _itemKeyIndex = 23;
      if (_itemKeyIndex == -1) {
        return;
      }
      final int _cursorIndexOfId = 0;
      final int _cursorIndexOfTitle = 1;
      final int _cursorIndexOfCategoryId = 2;
      final int _cursorIndexOfTextContent = 3;
      final int _cursorIndexOfImagePath = 4;
      final int _cursorIndexOfDateCreated = 5;
      final int _cursorIndexOfDateModified = 6;
      final int _cursorIndexOfKeywords = 7;
      final int _cursorIndexOfIsFavorite = 8;
      final int _cursorIndexOfIsArchived = 9;
      final int _cursorIndexOfOcrConfidence = 10;
      final int _cursorIndexOfOcrLanguage = 11;
      final int _cursorIndexOfFileSize = 12;
      final int _cursorIndexOfThumbnailPath = 13;
      final int _cursorIndexOfUuid = 14;
      final int _cursorIndexOfDocumentNumber = 15;
      final int _cursorIndexOfDocumentDate = 16;
      final int _cursorIndexOfAmount = 17;
      final int _cursorIndexOfVendorName = 18;
      final int _cursorIndexOfCurrency = 19;
      final int _cursorIndexOfStatus = 20;
      final int _cursorIndexOfSyncStatus = 21;
      final int _cursorIndexOfValidationStatus = 22;
      while (_cursor.moveToNext()) {
        final long _tmpKey;
        _tmpKey = _cursor.getLong(_itemKeyIndex);
        final ArrayList<DocumentEntity> _tmpRelation = _map.get(_tmpKey);
        if (_tmpRelation != null) {
          final DocumentEntity _item_1;
          final long _tmpId;
          _tmpId = _cursor.getLong(_cursorIndexOfId);
          final String _tmpTitle;
          _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
          final long _tmpCategoryId;
          _tmpCategoryId = _cursor.getLong(_cursorIndexOfCategoryId);
          final String _tmpTextContent;
          _tmpTextContent = _cursor.getString(_cursorIndexOfTextContent);
          final String _tmpImagePath;
          _tmpImagePath = _cursor.getString(_cursorIndexOfImagePath);
          final Date _tmpDateCreated;
          final Date _tmpDateModified;
          final String _tmpKeywords;
          _tmpKeywords = _cursor.getString(_cursorIndexOfKeywords);
          final boolean _tmpIsFavorite;
          final int _tmp;
          _tmp = _cursor.getInt(_cursorIndexOfIsFavorite);
          _tmpIsFavorite = __converters.toBoolean(_tmp);
          final boolean _tmpIsArchived;
          final int _tmp_1;
          _tmp_1 = _cursor.getInt(_cursorIndexOfIsArchived);
          _tmpIsArchived = __converters.toBoolean(_tmp_1);
          final float _tmpOcrConfidence;
          _tmpOcrConfidence = _cursor.getFloat(_cursorIndexOfOcrConfidence);
          final String _tmpOcrLanguage;
          _tmpOcrLanguage = _cursor.getString(_cursorIndexOfOcrLanguage);
          final long _tmpFileSize;
          _tmpFileSize = _cursor.getLong(_cursorIndexOfFileSize);
          final String _tmpThumbnailPath;
          _tmpThumbnailPath = _cursor.getString(_cursorIndexOfThumbnailPath);
          final String _tmpUuid;
          _tmpUuid = _cursor.getString(_cursorIndexOfUuid);
          final String _tmpDocumentNumber;
          if (_cursor.isNull(_cursorIndexOfDocumentNumber)) {
            _tmpDocumentNumber = null;
          } else {
            _tmpDocumentNumber = _cursor.getString(_cursorIndexOfDocumentNumber);
          }
          final Date _tmpDocumentDate;
          final Double _tmpAmount;
          if (_cursor.isNull(_cursorIndexOfAmount)) {
            _tmpAmount = null;
          } else {
            _tmpAmount = _cursor.getDouble(_cursorIndexOfAmount);
          }
          final String _tmpVendorName;
          if (_cursor.isNull(_cursorIndexOfVendorName)) {
            _tmpVendorName = null;
          } else {
            _tmpVendorName = _cursor.getString(_cursorIndexOfVendorName);
          }
          final String _tmpCurrency;
          if (_cursor.isNull(_cursorIndexOfCurrency)) {
            _tmpCurrency = null;
          } else {
            _tmpCurrency = _cursor.getString(_cursorIndexOfCurrency);
          }
          final String _tmpStatus;
          if (_cursor.isNull(_cursorIndexOfStatus)) {
            _tmpStatus = null;
          } else {
            _tmpStatus = _cursor.getString(_cursorIndexOfStatus);
          }
          final int _tmpSyncStatus;
          _tmpSyncStatus = _cursor.getInt(_cursorIndexOfSyncStatus);
          final int _tmpValidationStatus;
          _tmpValidationStatus = _cursor.getInt(_cursorIndexOfValidationStatus);
          _item_1 = new DocumentEntity(_tmpId,_tmpTitle,_tmpCategoryId,_tmpTextContent,_tmpImagePath,_tmpDateCreated,_tmpDateModified,_tmpKeywords,_tmpIsFavorite,_tmpIsArchived,_tmpOcrConfidence,_tmpOcrLanguage,_tmpFileSize,_tmpThumbnailPath,_tmpUuid,_tmpDocumentNumber,_tmpDocumentDate,_tmpAmount,_tmpVendorName,_tmpCurrency,_tmpStatus,_tmpSyncStatus,_tmpValidationStatus);
          _tmpRelation.add(_item_1);
        }
      }
    } finally {
      _cursor.close();
    }
  }
}
