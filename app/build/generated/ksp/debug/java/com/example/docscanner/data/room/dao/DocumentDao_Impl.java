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
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.room.util.RelationUtil;
import androidx.room.util.StringUtil;
import androidx.sqlite.db.SupportSQLiteQuery;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.example.docscanner.data.room.converter.Converters;
import data.entity.CategoryEntity;
import com.example.docscanner.data.room.entity.DocumentEntity;
import com.example.docscanner.data.room.entity.TagEntity;
import com.example.docscanner.data.room.relation.DocumentWithCategory;
import com.example.docscanner.data.room.relation.DocumentWithTags;
import com.example.docscanner.data.room.relation.FullDocumentInfo;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class DocumentDao_Impl implements DocumentDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<DocumentEntity> __insertionAdapterOfDocumentEntity;

  private final Converters __converters = new Converters();

  private final EntityDeletionOrUpdateAdapter<DocumentEntity> __deletionAdapterOfDocumentEntity;

  private final EntityDeletionOrUpdateAdapter<DocumentEntity> __updateAdapterOfDocumentEntity;

  private final SharedSQLiteStatement __preparedStmtOfDeleteDocumentById;

  private final SharedSQLiteStatement __preparedStmtOfSetFavorite;

  private final SharedSQLiteStatement __preparedStmtOfSetArchived;

  private final SharedSQLiteStatement __preparedStmtOfUpdateTitle;

  private final SharedSQLiteStatement __preparedStmtOfUpdateCategory;

  private final SharedSQLiteStatement __preparedStmtOfUpdateStatus;

  private final SharedSQLiteStatement __preparedStmtOfUpdateValidationStatus;

  private final SharedSQLiteStatement __preparedStmtOfUpdateSyncStatus;

  public DocumentDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfDocumentEntity = new EntityInsertionAdapter<DocumentEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `documents` (`id`,`title`,`category_id`,`text_content`,`image_path`,`date_created`,`date_modified`,`keywords`,`is_favorite`,`is_archived`,`ocr_confidence`,`ocr_language`,`file_size`,`thumbnail_path`,`uuid`,`document_number`,`document_date`,`amount`,`vendor_name`,`currency`,`status`,`sync_status`,`validation_status`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final DocumentEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getTitle());
        statement.bindLong(3, entity.getCategoryId());
        statement.bindString(4, entity.getTextContent());
        statement.bindString(5, entity.getImagePath());
        statement.bindString(8, entity.getKeywords());
        final int _tmp = __converters.fromBoolean(entity.isFavorite());
        statement.bindLong(9, _tmp);
        final int _tmp_1 = __converters.fromBoolean(entity.isArchived());
        statement.bindLong(10, _tmp_1);
        statement.bindDouble(11, entity.getOcrConfidence());
        statement.bindString(12, entity.getOcrLanguage());
        statement.bindLong(13, entity.getFileSize());
        statement.bindString(14, entity.getThumbnailPath());
        statement.bindString(15, entity.getUuid());
        if (entity.getDocumentNumber() == null) {
          statement.bindNull(16);
        } else {
          statement.bindString(16, entity.getDocumentNumber());
        }
        if (entity.getAmount() == null) {
          statement.bindNull(18);
        } else {
          statement.bindDouble(18, entity.getAmount());
        }
        if (entity.getVendorName() == null) {
          statement.bindNull(19);
        } else {
          statement.bindString(19, entity.getVendorName());
        }
        if (entity.getCurrency() == null) {
          statement.bindNull(20);
        } else {
          statement.bindString(20, entity.getCurrency());
        }
        if (entity.getStatus() == null) {
          statement.bindNull(21);
        } else {
          statement.bindString(21, entity.getStatus());
        }
        statement.bindLong(22, entity.getSyncStatus());
        statement.bindLong(23, entity.getValidationStatus());
      }
    };
    this.__deletionAdapterOfDocumentEntity = new EntityDeletionOrUpdateAdapter<DocumentEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "DELETE FROM `documents` WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final DocumentEntity entity) {
        statement.bindLong(1, entity.getId());
      }
    };
    this.__updateAdapterOfDocumentEntity = new EntityDeletionOrUpdateAdapter<DocumentEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `documents` SET `id` = ?,`title` = ?,`category_id` = ?,`text_content` = ?,`image_path` = ?,`date_created` = ?,`date_modified` = ?,`keywords` = ?,`is_favorite` = ?,`is_archived` = ?,`ocr_confidence` = ?,`ocr_language` = ?,`file_size` = ?,`thumbnail_path` = ?,`uuid` = ?,`document_number` = ?,`document_date` = ?,`amount` = ?,`vendor_name` = ?,`currency` = ?,`status` = ?,`sync_status` = ?,`validation_status` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final DocumentEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getTitle());
        statement.bindLong(3, entity.getCategoryId());
        statement.bindString(4, entity.getTextContent());
        statement.bindString(5, entity.getImagePath());
        statement.bindString(8, entity.getKeywords());
        final int _tmp = __converters.fromBoolean(entity.isFavorite());
        statement.bindLong(9, _tmp);
        final int _tmp_1 = __converters.fromBoolean(entity.isArchived());
        statement.bindLong(10, _tmp_1);
        statement.bindDouble(11, entity.getOcrConfidence());
        statement.bindString(12, entity.getOcrLanguage());
        statement.bindLong(13, entity.getFileSize());
        statement.bindString(14, entity.getThumbnailPath());
        statement.bindString(15, entity.getUuid());
        if (entity.getDocumentNumber() == null) {
          statement.bindNull(16);
        } else {
          statement.bindString(16, entity.getDocumentNumber());
        }
        if (entity.getAmount() == null) {
          statement.bindNull(18);
        } else {
          statement.bindDouble(18, entity.getAmount());
        }
        if (entity.getVendorName() == null) {
          statement.bindNull(19);
        } else {
          statement.bindString(19, entity.getVendorName());
        }
        if (entity.getCurrency() == null) {
          statement.bindNull(20);
        } else {
          statement.bindString(20, entity.getCurrency());
        }
        if (entity.getStatus() == null) {
          statement.bindNull(21);
        } else {
          statement.bindString(21, entity.getStatus());
        }
        statement.bindLong(22, entity.getSyncStatus());
        statement.bindLong(23, entity.getValidationStatus());
        statement.bindLong(24, entity.getId());
      }
    };
    this.__preparedStmtOfDeleteDocumentById = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM documents WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfSetFavorite = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE documents SET is_favorite = ?, date_modified = ? WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfSetArchived = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE documents SET is_archived = ?, date_modified = ? WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfUpdateTitle = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE documents SET title = ?, date_modified = ? WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfUpdateCategory = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE documents SET category_id = ?, date_modified = ? WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfUpdateStatus = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE documents SET status = ?, date_modified = ? WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfUpdateValidationStatus = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE documents SET validation_status = ?, date_modified = ? WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfUpdateSyncStatus = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE documents SET sync_status = ?, date_modified = ? WHERE id = ?";
        return _query;
      }
    };
  }

  @Override
  public Object insertDocument(final DocumentEntity document,
      final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfDocumentEntity.insertAndReturnId(document);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object insertDocuments(final List<DocumentEntity> documents,
      final Continuation<? super List<Long>> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<List<Long>>() {
      @Override
      @NonNull
      public List<Long> call() throws Exception {
        __db.beginTransaction();
        try {
          final List<Long> _result = __insertionAdapterOfDocumentEntity.insertAndReturnIdsList(documents);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteDocument(final DocumentEntity document,
      final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        int _total = 0;
        __db.beginTransaction();
        try {
          _total += __deletionAdapterOfDocumentEntity.handle(document);
          __db.setTransactionSuccessful();
          return _total;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object updateDocument(final DocumentEntity document,
      final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        int _total = 0;
        __db.beginTransaction();
        try {
          _total += __updateAdapterOfDocumentEntity.handle(document);
          __db.setTransactionSuccessful();
          return _total;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteDocumentById(final long documentId,
      final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteDocumentById.acquire();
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
          __preparedStmtOfDeleteDocumentById.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object setFavorite(final long documentId, final boolean isFavorite, final long timestamp,
      final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfSetFavorite.acquire();
        int _argIndex = 1;
        final int _tmp = __converters.fromBoolean(isFavorite);
        _stmt.bindLong(_argIndex, _tmp);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, timestamp);
        _argIndex = 3;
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
          __preparedStmtOfSetFavorite.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object setArchived(final long documentId, final boolean isArchived, final long timestamp,
      final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfSetArchived.acquire();
        int _argIndex = 1;
        final int _tmp = __converters.fromBoolean(isArchived);
        _stmt.bindLong(_argIndex, _tmp);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, timestamp);
        _argIndex = 3;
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
          __preparedStmtOfSetArchived.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object updateTitle(final long documentId, final String newTitle, final long timestamp,
      final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfUpdateTitle.acquire();
        int _argIndex = 1;
        _stmt.bindString(_argIndex, newTitle);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, timestamp);
        _argIndex = 3;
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
          __preparedStmtOfUpdateTitle.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object updateCategory(final long documentId, final long categoryId, final long timestamp,
      final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfUpdateCategory.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, categoryId);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, timestamp);
        _argIndex = 3;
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
          __preparedStmtOfUpdateCategory.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object updateStatus(final long documentId, final String status, final long timestamp,
      final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfUpdateStatus.acquire();
        int _argIndex = 1;
        _stmt.bindString(_argIndex, status);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, timestamp);
        _argIndex = 3;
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
          __preparedStmtOfUpdateStatus.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object updateValidationStatus(final long documentId, final int validationStatus,
      final long timestamp, final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfUpdateValidationStatus.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, validationStatus);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, timestamp);
        _argIndex = 3;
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
          __preparedStmtOfUpdateValidationStatus.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object updateSyncStatus(final long documentId, final int syncStatus, final long timestamp,
      final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfUpdateSyncStatus.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, syncStatus);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, timestamp);
        _argIndex = 3;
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
          __preparedStmtOfUpdateSyncStatus.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<DocumentEntity>> getAllDocuments() {
    final String _sql = "SELECT `documents`.`id` AS `id`, `documents`.`title` AS `title`, `documents`.`category_id` AS `category_id`, `documents`.`text_content` AS `text_content`, `documents`.`image_path` AS `image_path`, `documents`.`date_created` AS `date_created`, `documents`.`date_modified` AS `date_modified`, `documents`.`keywords` AS `keywords`, `documents`.`is_favorite` AS `is_favorite`, `documents`.`is_archived` AS `is_archived`, `documents`.`ocr_confidence` AS `ocr_confidence`, `documents`.`ocr_language` AS `ocr_language`, `documents`.`file_size` AS `file_size`, `documents`.`thumbnail_path` AS `thumbnail_path`, `documents`.`uuid` AS `uuid`, `documents`.`document_number` AS `document_number`, `documents`.`document_date` AS `document_date`, `documents`.`amount` AS `amount`, `documents`.`vendor_name` AS `vendor_name`, `documents`.`currency` AS `currency`, `documents`.`status` AS `status`, `documents`.`sync_status` AS `sync_status`, `documents`.`validation_status` AS `validation_status` FROM documents WHERE is_archived = 0 ORDER BY date_modified DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"documents"}, new Callable<List<DocumentEntity>>() {
      @Override
      @NonNull
      public List<DocumentEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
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
  public Object getDocumentById(final long documentId,
      final Continuation<? super DocumentEntity> $completion) {
    final String _sql = "SELECT * FROM documents WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, documentId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<DocumentEntity>() {
      @Override
      @Nullable
      public DocumentEntity call() throws Exception {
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
          final DocumentEntity _result;
          if (_cursor.moveToFirst()) {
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
            _result = new DocumentEntity(_tmpId,_tmpTitle,_tmpCategoryId,_tmpTextContent,_tmpImagePath,_tmpDateCreated,_tmpDateModified,_tmpKeywords,_tmpIsFavorite,_tmpIsArchived,_tmpOcrConfidence,_tmpOcrLanguage,_tmpFileSize,_tmpThumbnailPath,_tmpUuid,_tmpDocumentNumber,_tmpDocumentDate,_tmpAmount,_tmpVendorName,_tmpCurrency,_tmpStatus,_tmpSyncStatus,_tmpValidationStatus);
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
  public Object getDocumentByUuid(final String uuid,
      final Continuation<? super DocumentEntity> $completion) {
    final String _sql = "SELECT * FROM documents WHERE uuid = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, uuid);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<DocumentEntity>() {
      @Override
      @Nullable
      public DocumentEntity call() throws Exception {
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
          final DocumentEntity _result;
          if (_cursor.moveToFirst()) {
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
            _result = new DocumentEntity(_tmpId,_tmpTitle,_tmpCategoryId,_tmpTextContent,_tmpImagePath,_tmpDateCreated,_tmpDateModified,_tmpKeywords,_tmpIsFavorite,_tmpIsArchived,_tmpOcrConfidence,_tmpOcrLanguage,_tmpFileSize,_tmpThumbnailPath,_tmpUuid,_tmpDocumentNumber,_tmpDocumentDate,_tmpAmount,_tmpVendorName,_tmpCurrency,_tmpStatus,_tmpSyncStatus,_tmpValidationStatus);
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
  public Flow<List<DocumentEntity>> getDocumentsByCategory(final long categoryId) {
    final String _sql = "SELECT * FROM documents WHERE category_id = ? AND is_archived = 0 ORDER BY date_modified DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, categoryId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"documents"}, new Callable<List<DocumentEntity>>() {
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
  public Flow<List<DocumentEntity>> getFavoriteDocuments() {
    final String _sql = "SELECT `documents`.`id` AS `id`, `documents`.`title` AS `title`, `documents`.`category_id` AS `category_id`, `documents`.`text_content` AS `text_content`, `documents`.`image_path` AS `image_path`, `documents`.`date_created` AS `date_created`, `documents`.`date_modified` AS `date_modified`, `documents`.`keywords` AS `keywords`, `documents`.`is_favorite` AS `is_favorite`, `documents`.`is_archived` AS `is_archived`, `documents`.`ocr_confidence` AS `ocr_confidence`, `documents`.`ocr_language` AS `ocr_language`, `documents`.`file_size` AS `file_size`, `documents`.`thumbnail_path` AS `thumbnail_path`, `documents`.`uuid` AS `uuid`, `documents`.`document_number` AS `document_number`, `documents`.`document_date` AS `document_date`, `documents`.`amount` AS `amount`, `documents`.`vendor_name` AS `vendor_name`, `documents`.`currency` AS `currency`, `documents`.`status` AS `status`, `documents`.`sync_status` AS `sync_status`, `documents`.`validation_status` AS `validation_status` FROM documents WHERE is_favorite = 1 AND is_archived = 0 ORDER BY date_modified DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"documents"}, new Callable<List<DocumentEntity>>() {
      @Override
      @NonNull
      public List<DocumentEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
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
  public Flow<List<DocumentEntity>> getRecentDocuments(final int limit) {
    final String _sql = "SELECT * FROM documents WHERE is_archived = 0 ORDER BY date_modified DESC LIMIT ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, limit);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"documents"}, new Callable<List<DocumentEntity>>() {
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
  public Flow<List<DocumentEntity>> getArchivedDocuments() {
    final String _sql = "SELECT `documents`.`id` AS `id`, `documents`.`title` AS `title`, `documents`.`category_id` AS `category_id`, `documents`.`text_content` AS `text_content`, `documents`.`image_path` AS `image_path`, `documents`.`date_created` AS `date_created`, `documents`.`date_modified` AS `date_modified`, `documents`.`keywords` AS `keywords`, `documents`.`is_favorite` AS `is_favorite`, `documents`.`is_archived` AS `is_archived`, `documents`.`ocr_confidence` AS `ocr_confidence`, `documents`.`ocr_language` AS `ocr_language`, `documents`.`file_size` AS `file_size`, `documents`.`thumbnail_path` AS `thumbnail_path`, `documents`.`uuid` AS `uuid`, `documents`.`document_number` AS `document_number`, `documents`.`document_date` AS `document_date`, `documents`.`amount` AS `amount`, `documents`.`vendor_name` AS `vendor_name`, `documents`.`currency` AS `currency`, `documents`.`status` AS `status`, `documents`.`sync_status` AS `sync_status`, `documents`.`validation_status` AS `validation_status` FROM documents WHERE is_archived = 1 ORDER BY date_modified DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"documents"}, new Callable<List<DocumentEntity>>() {
      @Override
      @NonNull
      public List<DocumentEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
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
  public Flow<List<DocumentEntity>> getUnsyncedDocuments() {
    final String _sql = "SELECT `documents`.`id` AS `id`, `documents`.`title` AS `title`, `documents`.`category_id` AS `category_id`, `documents`.`text_content` AS `text_content`, `documents`.`image_path` AS `image_path`, `documents`.`date_created` AS `date_created`, `documents`.`date_modified` AS `date_modified`, `documents`.`keywords` AS `keywords`, `documents`.`is_favorite` AS `is_favorite`, `documents`.`is_archived` AS `is_archived`, `documents`.`ocr_confidence` AS `ocr_confidence`, `documents`.`ocr_language` AS `ocr_language`, `documents`.`file_size` AS `file_size`, `documents`.`thumbnail_path` AS `thumbnail_path`, `documents`.`uuid` AS `uuid`, `documents`.`document_number` AS `document_number`, `documents`.`document_date` AS `document_date`, `documents`.`amount` AS `amount`, `documents`.`vendor_name` AS `vendor_name`, `documents`.`currency` AS `currency`, `documents`.`status` AS `status`, `documents`.`sync_status` AS `sync_status`, `documents`.`validation_status` AS `validation_status` FROM documents WHERE sync_status = 0 ORDER BY date_modified DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"documents"}, new Callable<List<DocumentEntity>>() {
      @Override
      @NonNull
      public List<DocumentEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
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
  public Flow<List<DocumentEntity>> getDocumentsRequiringValidation() {
    final String _sql = "SELECT `documents`.`id` AS `id`, `documents`.`title` AS `title`, `documents`.`category_id` AS `category_id`, `documents`.`text_content` AS `text_content`, `documents`.`image_path` AS `image_path`, `documents`.`date_created` AS `date_created`, `documents`.`date_modified` AS `date_modified`, `documents`.`keywords` AS `keywords`, `documents`.`is_favorite` AS `is_favorite`, `documents`.`is_archived` AS `is_archived`, `documents`.`ocr_confidence` AS `ocr_confidence`, `documents`.`ocr_language` AS `ocr_language`, `documents`.`file_size` AS `file_size`, `documents`.`thumbnail_path` AS `thumbnail_path`, `documents`.`uuid` AS `uuid`, `documents`.`document_number` AS `document_number`, `documents`.`document_date` AS `document_date`, `documents`.`amount` AS `amount`, `documents`.`vendor_name` AS `vendor_name`, `documents`.`currency` AS `currency`, `documents`.`status` AS `status`, `documents`.`sync_status` AS `sync_status`, `documents`.`validation_status` AS `validation_status` FROM documents WHERE validation_status = 2 ORDER BY date_modified DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"documents"}, new Callable<List<DocumentEntity>>() {
      @Override
      @NonNull
      public List<DocumentEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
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
  public Flow<List<DocumentEntity>> searchDocuments(final String query, final String sortBy) {
    final String _sql = "\n"
            + "        SELECT d.* FROM documents d\n"
            + "        WHERE d.is_archived = 0 AND\n"
            + "        (d.title LIKE '%' || ? || '%' OR\n"
            + "         d.text_content LIKE '%' || ? || '%' OR\n"
            + "         d.keywords LIKE '%' || ? || '%' OR\n"
            + "         d.document_number LIKE '%' || ? || '%' OR\n"
            + "         d.vendor_name LIKE '%' || ? || '%')\n"
            + "        ORDER BY \n"
            + "        CASE WHEN ? = 'title' THEN d.title ELSE NULL END COLLATE NOCASE ASC,\n"
            + "        CASE WHEN ? = 'date' THEN d.date_modified ELSE NULL END DESC\n"
            + "        ";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 7);
    int _argIndex = 1;
    _statement.bindString(_argIndex, query);
    _argIndex = 2;
    _statement.bindString(_argIndex, query);
    _argIndex = 3;
    _statement.bindString(_argIndex, query);
    _argIndex = 4;
    _statement.bindString(_argIndex, query);
    _argIndex = 5;
    _statement.bindString(_argIndex, query);
    _argIndex = 6;
    _statement.bindString(_argIndex, sortBy);
    _argIndex = 7;
    _statement.bindString(_argIndex, sortBy);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"documents"}, new Callable<List<DocumentEntity>>() {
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
  public Object getDocumentWithCategory(final long documentId,
      final Continuation<? super DocumentWithCategory> $completion) {
    final String _sql = "SELECT * FROM documents WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, documentId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, true, _cancellationSignal, new Callable<DocumentWithCategory>() {
      @Override
      @Nullable
      public DocumentWithCategory call() throws Exception {
        __db.beginTransaction();
        try {
          final Cursor _cursor = DBUtil.query(__db, _statement, true, null);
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
            final LongSparseArray<CategoryEntity> _collectionCategory = new LongSparseArray<CategoryEntity>();
            while (_cursor.moveToNext()) {
              final long _tmpKey;
              _tmpKey = _cursor.getLong(_cursorIndexOfCategoryId);
              _collectionCategory.put(_tmpKey, null);
            }
            _cursor.moveToPosition(-1);
            __fetchRelationshipcategoriesAscomExampleDocscannerDataRoomEntityCategoryEntity(_collectionCategory);
            final DocumentWithCategory _result;
            if (_cursor.moveToFirst()) {
              final DocumentEntity _tmpDocument;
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
              _tmpDocument = new DocumentEntity(_tmpId,_tmpTitle,_tmpCategoryId,_tmpTextContent,_tmpImagePath,_tmpDateCreated,_tmpDateModified,_tmpKeywords,_tmpIsFavorite,_tmpIsArchived,_tmpOcrConfidence,_tmpOcrLanguage,_tmpFileSize,_tmpThumbnailPath,_tmpUuid,_tmpDocumentNumber,_tmpDocumentDate,_tmpAmount,_tmpVendorName,_tmpCurrency,_tmpStatus,_tmpSyncStatus,_tmpValidationStatus);
              final CategoryEntity _tmpCategory;
              final long _tmpKey_1;
              _tmpKey_1 = _cursor.getLong(_cursorIndexOfCategoryId);
              _tmpCategory = _collectionCategory.get(_tmpKey_1);
              _result = new DocumentWithCategory(_tmpDocument,_tmpCategory);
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
  public Object getDocumentWithTags(final long documentId,
      final Continuation<? super DocumentWithTags> $completion) {
    final String _sql = "SELECT * FROM documents WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, documentId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, true, _cancellationSignal, new Callable<DocumentWithTags>() {
      @Override
      @Nullable
      public DocumentWithTags call() throws Exception {
        __db.beginTransaction();
        try {
          final Cursor _cursor = DBUtil.query(__db, _statement, true, null);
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
            final LongSparseArray<ArrayList<TagEntity>> _collectionTags = new LongSparseArray<ArrayList<TagEntity>>();
            while (_cursor.moveToNext()) {
              final long _tmpKey;
              _tmpKey = _cursor.getLong(_cursorIndexOfId);
              if (!_collectionTags.containsKey(_tmpKey)) {
                _collectionTags.put(_tmpKey, new ArrayList<TagEntity>());
              }
            }
            _cursor.moveToPosition(-1);
            __fetchRelationshiptagsAscomExampleDocscannerDataRoomEntityTagEntity(_collectionTags);
            final DocumentWithTags _result;
            if (_cursor.moveToFirst()) {
              final DocumentEntity _tmpDocument;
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
              _tmpDocument = new DocumentEntity(_tmpId,_tmpTitle,_tmpCategoryId,_tmpTextContent,_tmpImagePath,_tmpDateCreated,_tmpDateModified,_tmpKeywords,_tmpIsFavorite,_tmpIsArchived,_tmpOcrConfidence,_tmpOcrLanguage,_tmpFileSize,_tmpThumbnailPath,_tmpUuid,_tmpDocumentNumber,_tmpDocumentDate,_tmpAmount,_tmpVendorName,_tmpCurrency,_tmpStatus,_tmpSyncStatus,_tmpValidationStatus);
              final ArrayList<TagEntity> _tmpTagsCollection;
              final long _tmpKey_1;
              _tmpKey_1 = _cursor.getLong(_cursorIndexOfId);
              _tmpTagsCollection = _collectionTags.get(_tmpKey_1);
              _result = new DocumentWithTags(_tmpDocument,_tmpTagsCollection);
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
  public Object getFullDocumentInfo(final long documentId,
      final Continuation<? super FullDocumentInfo> $completion) {
    final String _sql = "SELECT * FROM documents WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, documentId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, true, _cancellationSignal, new Callable<FullDocumentInfo>() {
      @Override
      @Nullable
      public FullDocumentInfo call() throws Exception {
        __db.beginTransaction();
        try {
          final Cursor _cursor = DBUtil.query(__db, _statement, true, null);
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
            final LongSparseArray<CategoryEntity> _collectionCategory = new LongSparseArray<CategoryEntity>();
            final LongSparseArray<ArrayList<TagEntity>> _collectionTags = new LongSparseArray<ArrayList<TagEntity>>();
            while (_cursor.moveToNext()) {
              final long _tmpKey;
              _tmpKey = _cursor.getLong(_cursorIndexOfCategoryId);
              _collectionCategory.put(_tmpKey, null);
              final long _tmpKey_1;
              _tmpKey_1 = _cursor.getLong(_cursorIndexOfId);
              if (!_collectionTags.containsKey(_tmpKey_1)) {
                _collectionTags.put(_tmpKey_1, new ArrayList<TagEntity>());
              }
            }
            _cursor.moveToPosition(-1);
            __fetchRelationshipcategoriesAscomExampleDocscannerDataRoomEntityCategoryEntity(_collectionCategory);
            __fetchRelationshiptagsAscomExampleDocscannerDataRoomEntityTagEntity(_collectionTags);
            final FullDocumentInfo _result;
            if (_cursor.moveToFirst()) {
              final DocumentEntity _tmpDocument;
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
              _tmpDocument = new DocumentEntity(_tmpId,_tmpTitle,_tmpCategoryId,_tmpTextContent,_tmpImagePath,_tmpDateCreated,_tmpDateModified,_tmpKeywords,_tmpIsFavorite,_tmpIsArchived,_tmpOcrConfidence,_tmpOcrLanguage,_tmpFileSize,_tmpThumbnailPath,_tmpUuid,_tmpDocumentNumber,_tmpDocumentDate,_tmpAmount,_tmpVendorName,_tmpCurrency,_tmpStatus,_tmpSyncStatus,_tmpValidationStatus);
              final CategoryEntity _tmpCategory;
              final long _tmpKey_2;
              _tmpKey_2 = _cursor.getLong(_cursorIndexOfCategoryId);
              _tmpCategory = _collectionCategory.get(_tmpKey_2);
              final ArrayList<TagEntity> _tmpTagsCollection;
              final long _tmpKey_3;
              _tmpKey_3 = _cursor.getLong(_cursorIndexOfId);
              _tmpTagsCollection = _collectionTags.get(_tmpKey_3);
              _result = new FullDocumentInfo(_tmpDocument,_tmpCategory,_tmpTagsCollection);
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
  public Flow<Integer> getDocumentCount() {
    final String _sql = "SELECT COUNT(*) FROM documents WHERE is_archived = 0";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"documents"}, new Callable<Integer>() {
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
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object getDocumentCountByCategory(
      final Continuation<? super Map<Long, Integer>> $completion) {
    final String _sql = "SELECT category_id, COUNT(*) as count FROM documents WHERE is_archived = 0 GROUP BY category_id";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<Map<Long, Integer>>() {
      @Override
      @NonNull
      public Map<Long, Integer> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final Map<Long, Integer> _result = new LinkedHashMap<Long, Integer>();
          while (_cursor.moveToNext()) {
            final Long _key;
            _key = new Long();
            if () {
              _result.put(_key, null);
              continue;
            }
            final Integer _value;
            _value = new Integer();
            if (!_result.containsKey(_key)) {
              _result.put(_key, _value);
            }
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
  public Object getTotalAmountForPeriod(final Date startDate, final Date endDate,
      final Continuation<? super Double> $completion) {
    final String _sql = "SELECT SUM(amount) FROM documents WHERE category_id IN (2, 5) AND document_date BETWEEN ? AND ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _argIndex = 2;
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<Double>() {
      @Override
      @Nullable
      public Double call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final Double _result;
          if (_cursor.moveToFirst()) {
            final Double _tmp;
            if (_cursor.isNull(0)) {
              _tmp = null;
            } else {
              _tmp = _cursor.getDouble(0);
            }
            _result = _tmp;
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
  public Object getDocumentCountByMonth(final long startDate, final long endDate,
      final Continuation<? super Map<String, Integer>> $completion) {
    final String _sql = "\n"
            + "        SELECT strftime('%Y-%m', date_created / 1000, 'unixepoch') as month, COUNT(*) as count \n"
            + "        FROM documents \n"
            + "        WHERE date_created BETWEEN ? AND ?\n"
            + "        GROUP BY month \n"
            + "        ORDER BY month\n"
            + "        ";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, startDate);
    _argIndex = 2;
    _statement.bindLong(_argIndex, endDate);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<Map<String, Integer>>() {
      @Override
      @NonNull
      public Map<String, Integer> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final Map<String, Integer> _result = new LinkedHashMap<String, Integer>();
          while (_cursor.moveToNext()) {
            final String _key;
            _key = new String();
            if () {
              _result.put(_key, null);
              continue;
            }
            final Integer _value;
            _value = new Integer();
            if (!_result.containsKey(_key)) {
              _result.put(_key, _value);
            }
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
  public Object findDuplicateDocuments(final long categoryId,
      final Continuation<? super List<DocumentEntity>> $completion) {
    final String _sql = "\n"
            + "        SELECT d1.* FROM documents d1\n"
            + "        JOIN documents d2 ON d1.document_number = d2.document_number AND d1.id != d2.id\n"
            + "        WHERE d1.category_id = ? AND d2.category_id = ?\n"
            + "        ORDER BY d1.date_modified DESC\n"
            + "        ";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, categoryId);
    _argIndex = 2;
    _statement.bindLong(_argIndex, categoryId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<DocumentEntity>>() {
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
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<DocumentEntity>> advancedSearchDocuments(final SupportSQLiteQuery query) {
    return CoroutinesRoom.createFlow(__db, false, new String[] {"documents"}, new Callable<List<DocumentEntity>>() {
      @Override
      @NonNull
      public List<DocumentEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, query, false, null);
        try {
          final List<DocumentEntity> _result = new ArrayList<DocumentEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final DocumentEntity _item;
            _item = __entityCursorConverter_comExampleDocscannerDataRoomEntityDocumentEntity(_cursor);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }
    });
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }

  private void __fetchRelationshipcategoriesAscomExampleDocscannerDataRoomEntityCategoryEntity(
      @NonNull final LongSparseArray<CategoryEntity> _map) {
    if (_map.isEmpty()) {
      return;
    }
    if (_map.size() > RoomDatabase.MAX_BIND_PARAMETER_CNT) {
      RelationUtil.recursiveFetchLongSparseArray(_map, false, (map) -> {
        __fetchRelationshipcategoriesAscomExampleDocscannerDataRoomEntityCategoryEntity(map);
        return Unit.INSTANCE;
      });
      return;
    }
    final StringBuilder _stringBuilder = StringUtil.newStringBuilder();
    _stringBuilder.append("SELECT `id`,`name`,`color`,`is_system`,`position`,`icon`,`description`,`sync_id` FROM `categories` WHERE `id` IN (");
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
      final int _itemKeyIndex = CursorUtil.getColumnIndex(_cursor, "id");
      if (_itemKeyIndex == -1) {
        return;
      }
      final int _cursorIndexOfId = 0;
      final int _cursorIndexOfName = 1;
      final int _cursorIndexOfColor = 2;
      final int _cursorIndexOfIsSystem = 3;
      final int _cursorIndexOfPosition = 4;
      final int _cursorIndexOfIcon = 5;
      final int _cursorIndexOfDescription = 6;
      final int _cursorIndexOfSyncId = 7;
      while (_cursor.moveToNext()) {
        final long _tmpKey;
        _tmpKey = _cursor.getLong(_itemKeyIndex);
        if (_map.containsKey(_tmpKey)) {
          final CategoryEntity _item_1;
          final long _tmpId;
          _tmpId = _cursor.getLong(_cursorIndexOfId);
          final String _tmpName;
          _tmpName = _cursor.getString(_cursorIndexOfName);
          final String _tmpColor;
          _tmpColor = _cursor.getString(_cursorIndexOfColor);
          final boolean _tmpIsSystem;
          final int _tmp;
          _tmp = _cursor.getInt(_cursorIndexOfIsSystem);
          _tmpIsSystem = __converters.toBoolean(_tmp);
          final int _tmpPosition;
          _tmpPosition = _cursor.getInt(_cursorIndexOfPosition);
          final String _tmpIcon;
          _tmpIcon = _cursor.getString(_cursorIndexOfIcon);
          final String _tmpDescription;
          _tmpDescription = _cursor.getString(_cursorIndexOfDescription);
          final String _tmpSyncId;
          if (_cursor.isNull(_cursorIndexOfSyncId)) {
            _tmpSyncId = null;
          } else {
            _tmpSyncId = _cursor.getString(_cursorIndexOfSyncId);
          }
          _item_1 = new CategoryEntity(_tmpId,_tmpName,_tmpColor,_tmpIsSystem,_tmpPosition,_tmpIcon,_tmpDescription,_tmpSyncId);
          _map.put(_tmpKey, _item_1);
        }
      }
    } finally {
      _cursor.close();
    }
  }

  private void __fetchRelationshiptagsAscomExampleDocscannerDataRoomEntityTagEntity(
      @NonNull final LongSparseArray<ArrayList<TagEntity>> _map) {
    if (_map.isEmpty()) {
      return;
    }
    if (_map.size() > RoomDatabase.MAX_BIND_PARAMETER_CNT) {
      RelationUtil.recursiveFetchLongSparseArray(_map, true, (map) -> {
        __fetchRelationshiptagsAscomExampleDocscannerDataRoomEntityTagEntity(map);
        return Unit.INSTANCE;
      });
      return;
    }
    final StringBuilder _stringBuilder = StringUtil.newStringBuilder();
    _stringBuilder.append("SELECT `tags`.`id` AS `id`,`tags`.`name` AS `name`,`tags`.`color` AS `color`,`tags`.`usage_count` AS `usage_count`,`tags`.`is_system` AS `is_system`,`tags`.`created_at` AS `created_at`,_junction.`document_id` FROM `document_tag_cross_ref` AS _junction INNER JOIN `tags` ON (_junction.`tag_id` = `tags`.`id`) WHERE _junction.`document_id` IN (");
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
      // _junction.document_id;
      final int _itemKeyIndex = 6;
      if (_itemKeyIndex == -1) {
        return;
      }
      final int _cursorIndexOfId = 0;
      final int _cursorIndexOfName = 1;
      final int _cursorIndexOfColor = 2;
      final int _cursorIndexOfUsageCount = 3;
      final int _cursorIndexOfIsSystem = 4;
      final int _cursorIndexOfCreatedAt = 5;
      while (_cursor.moveToNext()) {
        final long _tmpKey;
        _tmpKey = _cursor.getLong(_itemKeyIndex);
        final ArrayList<TagEntity> _tmpRelation = _map.get(_tmpKey);
        if (_tmpRelation != null) {
          final TagEntity _item_1;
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
          _item_1 = new TagEntity(_tmpId,_tmpName,_tmpColor,_tmpUsageCount,_tmpIsSystem,_tmpCreatedAt);
          _tmpRelation.add(_item_1);
        }
      }
    } finally {
      _cursor.close();
    }
  }

  private DocumentEntity __entityCursorConverter_comExampleDocscannerDataRoomEntityDocumentEntity(
      @NonNull final Cursor cursor) {
    final DocumentEntity _entity;
    final int _cursorIndexOfId = CursorUtil.getColumnIndex(cursor, "id");
    final int _cursorIndexOfTitle = CursorUtil.getColumnIndex(cursor, "title");
    final int _cursorIndexOfCategoryId = CursorUtil.getColumnIndex(cursor, "category_id");
    final int _cursorIndexOfTextContent = CursorUtil.getColumnIndex(cursor, "text_content");
    final int _cursorIndexOfImagePath = CursorUtil.getColumnIndex(cursor, "image_path");
    final int _cursorIndexOfDateCreated = CursorUtil.getColumnIndex(cursor, "date_created");
    final int _cursorIndexOfDateModified = CursorUtil.getColumnIndex(cursor, "date_modified");
    final int _cursorIndexOfKeywords = CursorUtil.getColumnIndex(cursor, "keywords");
    final int _cursorIndexOfIsFavorite = CursorUtil.getColumnIndex(cursor, "is_favorite");
    final int _cursorIndexOfIsArchived = CursorUtil.getColumnIndex(cursor, "is_archived");
    final int _cursorIndexOfOcrConfidence = CursorUtil.getColumnIndex(cursor, "ocr_confidence");
    final int _cursorIndexOfOcrLanguage = CursorUtil.getColumnIndex(cursor, "ocr_language");
    final int _cursorIndexOfFileSize = CursorUtil.getColumnIndex(cursor, "file_size");
    final int _cursorIndexOfThumbnailPath = CursorUtil.getColumnIndex(cursor, "thumbnail_path");
    final int _cursorIndexOfUuid = CursorUtil.getColumnIndex(cursor, "uuid");
    final int _cursorIndexOfDocumentNumber = CursorUtil.getColumnIndex(cursor, "document_number");
    final int _cursorIndexOfDocumentDate = CursorUtil.getColumnIndex(cursor, "document_date");
    final int _cursorIndexOfAmount = CursorUtil.getColumnIndex(cursor, "amount");
    final int _cursorIndexOfVendorName = CursorUtil.getColumnIndex(cursor, "vendor_name");
    final int _cursorIndexOfCurrency = CursorUtil.getColumnIndex(cursor, "currency");
    final int _cursorIndexOfStatus = CursorUtil.getColumnIndex(cursor, "status");
    final int _cursorIndexOfSyncStatus = CursorUtil.getColumnIndex(cursor, "sync_status");
    final int _cursorIndexOfValidationStatus = CursorUtil.getColumnIndex(cursor, "validation_status");
    final long _tmpId;
    if (_cursorIndexOfId == -1) {
      _tmpId = 0;
    } else {
      _tmpId = cursor.getLong(_cursorIndexOfId);
    }
    final String _tmpTitle;
    if (_cursorIndexOfTitle == -1) {
      _tmpTitle = null;
    } else {
      _tmpTitle = cursor.getString(_cursorIndexOfTitle);
    }
    final long _tmpCategoryId;
    if (_cursorIndexOfCategoryId == -1) {
      _tmpCategoryId = 0;
    } else {
      _tmpCategoryId = cursor.getLong(_cursorIndexOfCategoryId);
    }
    final String _tmpTextContent;
    if (_cursorIndexOfTextContent == -1) {
      _tmpTextContent = null;
    } else {
      _tmpTextContent = cursor.getString(_cursorIndexOfTextContent);
    }
    final String _tmpImagePath;
    if (_cursorIndexOfImagePath == -1) {
      _tmpImagePath = null;
    } else {
      _tmpImagePath = cursor.getString(_cursorIndexOfImagePath);
    }
    final Date _tmpDateCreated;
    if (_cursorIndexOfDateCreated == -1) {
      _tmpDateCreated = null;
    } else {
    }
    final Date _tmpDateModified;
    if (_cursorIndexOfDateModified == -1) {
      _tmpDateModified = null;
    } else {
    }
    final String _tmpKeywords;
    if (_cursorIndexOfKeywords == -1) {
      _tmpKeywords = null;
    } else {
      _tmpKeywords = cursor.getString(_cursorIndexOfKeywords);
    }
    final boolean _tmpIsFavorite;
    if (_cursorIndexOfIsFavorite == -1) {
      _tmpIsFavorite = false;
    } else {
      final int _tmp;
      _tmp = cursor.getInt(_cursorIndexOfIsFavorite);
      _tmpIsFavorite = __converters.toBoolean(_tmp);
    }
    final boolean _tmpIsArchived;
    if (_cursorIndexOfIsArchived == -1) {
      _tmpIsArchived = false;
    } else {
      final int _tmp_1;
      _tmp_1 = cursor.getInt(_cursorIndexOfIsArchived);
      _tmpIsArchived = __converters.toBoolean(_tmp_1);
    }
    final float _tmpOcrConfidence;
    if (_cursorIndexOfOcrConfidence == -1) {
      _tmpOcrConfidence = 0f;
    } else {
      _tmpOcrConfidence = cursor.getFloat(_cursorIndexOfOcrConfidence);
    }
    final String _tmpOcrLanguage;
    if (_cursorIndexOfOcrLanguage == -1) {
      _tmpOcrLanguage = null;
    } else {
      _tmpOcrLanguage = cursor.getString(_cursorIndexOfOcrLanguage);
    }
    final long _tmpFileSize;
    if (_cursorIndexOfFileSize == -1) {
      _tmpFileSize = 0;
    } else {
      _tmpFileSize = cursor.getLong(_cursorIndexOfFileSize);
    }
    final String _tmpThumbnailPath;
    if (_cursorIndexOfThumbnailPath == -1) {
      _tmpThumbnailPath = null;
    } else {
      _tmpThumbnailPath = cursor.getString(_cursorIndexOfThumbnailPath);
    }
    final String _tmpUuid;
    if (_cursorIndexOfUuid == -1) {
      _tmpUuid = null;
    } else {
      _tmpUuid = cursor.getString(_cursorIndexOfUuid);
    }
    final String _tmpDocumentNumber;
    if (_cursorIndexOfDocumentNumber == -1) {
      _tmpDocumentNumber = null;
    } else {
      if (cursor.isNull(_cursorIndexOfDocumentNumber)) {
        _tmpDocumentNumber = null;
      } else {
        _tmpDocumentNumber = cursor.getString(_cursorIndexOfDocumentNumber);
      }
    }
    final Date _tmpDocumentDate;
    if (_cursorIndexOfDocumentDate == -1) {
      _tmpDocumentDate = null;
    } else {
    }
    final Double _tmpAmount;
    if (_cursorIndexOfAmount == -1) {
      _tmpAmount = null;
    } else {
      if (cursor.isNull(_cursorIndexOfAmount)) {
        _tmpAmount = null;
      } else {
        _tmpAmount = cursor.getDouble(_cursorIndexOfAmount);
      }
    }
    final String _tmpVendorName;
    if (_cursorIndexOfVendorName == -1) {
      _tmpVendorName = null;
    } else {
      if (cursor.isNull(_cursorIndexOfVendorName)) {
        _tmpVendorName = null;
      } else {
        _tmpVendorName = cursor.getString(_cursorIndexOfVendorName);
      }
    }
    final String _tmpCurrency;
    if (_cursorIndexOfCurrency == -1) {
      _tmpCurrency = null;
    } else {
      if (cursor.isNull(_cursorIndexOfCurrency)) {
        _tmpCurrency = null;
      } else {
        _tmpCurrency = cursor.getString(_cursorIndexOfCurrency);
      }
    }
    final String _tmpStatus;
    if (_cursorIndexOfStatus == -1) {
      _tmpStatus = null;
    } else {
      if (cursor.isNull(_cursorIndexOfStatus)) {
        _tmpStatus = null;
      } else {
        _tmpStatus = cursor.getString(_cursorIndexOfStatus);
      }
    }
    final int _tmpSyncStatus;
    if (_cursorIndexOfSyncStatus == -1) {
      _tmpSyncStatus = 0;
    } else {
      _tmpSyncStatus = cursor.getInt(_cursorIndexOfSyncStatus);
    }
    final int _tmpValidationStatus;
    if (_cursorIndexOfValidationStatus == -1) {
      _tmpValidationStatus = 0;
    } else {
      _tmpValidationStatus = cursor.getInt(_cursorIndexOfValidationStatus);
    }
    _entity = new DocumentEntity(_tmpId,_tmpTitle,_tmpCategoryId,_tmpTextContent,_tmpImagePath,_tmpDateCreated,_tmpDateModified,_tmpKeywords,_tmpIsFavorite,_tmpIsArchived,_tmpOcrConfidence,_tmpOcrLanguage,_tmpFileSize,_tmpThumbnailPath,_tmpUuid,_tmpDocumentNumber,_tmpDocumentDate,_tmpAmount,_tmpVendorName,_tmpCurrency,_tmpStatus,_tmpSyncStatus,_tmpValidationStatus);
    return _entity;
  }
}
