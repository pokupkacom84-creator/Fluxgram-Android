package org.telegram.messenger;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import org.telegram.tgnet.NativeByteBuffer;
import org.telegram.tgnet.TLRPC;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Local storage of the "Spy" mode: deleted messages, edit history, read dates and
 * the last known online time. Kept in a separate database so that Telegram's own
 * database is never modified.
 */
public class FluxGramSpyDatabase extends SQLiteOpenHelper {

    private static final String DB_NAME = "fluxgram_spy.db";
    private static final int DB_VERSION = 1;

    private static final String TABLE_DELETED = "deleted_messages";
    private static final String TABLE_EDITED = "edited_messages";
    private static final String TABLE_READ = "read_marks";
    private static final String TABLE_ONLINE = "online_history";

    private static final Object lock = new Object();
    private static volatile FluxGramSpyDatabase instance;

    private static final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "FluxGramSpy");
        thread.setDaemon(true);
        return thread;
    });

    /** Runs a database task on the single spy thread so it never races with pending writes. */
    private static boolean runOnExecutor(java.util.concurrent.Callable<Boolean> task) {
        try {
            if ("FluxGramSpy".equals(Thread.currentThread().getName())) {
                return task.call();
            }
            return executor.submit(task).get();
        } catch (Exception e) {
            FileLog.e(e);
            return false;
        }
    }

    private FluxGramSpyDatabase(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    public static FluxGramSpyDatabase getInstance() {
        if (instance == null) {
            synchronized (lock) {
                if (instance == null) {
                    instance = new FluxGramSpyDatabase(ApplicationLoader.applicationContext);
                }
            }
        }
        return instance;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_DELETED + "(" +
                "dialog_id INTEGER NOT NULL, mid INTEGER NOT NULL, date INTEGER, saved_date INTEGER, " +
                "text TEXT, data BLOB, media_path TEXT, media_size INTEGER, PRIMARY KEY(dialog_id, mid))");
        db.execSQL("CREATE TABLE " + TABLE_EDITED + "(" +
                "dialog_id INTEGER NOT NULL, mid INTEGER NOT NULL, edit_date INTEGER, saved_date INTEGER, " +
                "text TEXT, data BLOB, PRIMARY KEY(dialog_id, mid, edit_date))");
        db.execSQL("CREATE TABLE " + TABLE_READ + "(" +
                "dialog_id INTEGER NOT NULL, max_id INTEGER NOT NULL, read_date INTEGER, PRIMARY KEY(dialog_id, max_id))");
        db.execSQL("CREATE TABLE " + TABLE_ONLINE + "(" +
                "user_id INTEGER PRIMARY KEY, last_online INTEGER, updated_date INTEGER)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
    }

    /* ------------------------------------------------------------------ */
    /* Helpers                                                             */
    /* ------------------------------------------------------------------ */

    private static byte[] serialize(TLRPC.Message message) {
        try {
            int size = message.getObjectSize();
            NativeByteBuffer buffer = new NativeByteBuffer(size);
            message.serializeToStream(buffer);
            byte[] bytes = new byte[size];
            buffer.rewind();
            buffer.readBytes(bytes, true);
            buffer.reuse();
            return bytes;
        } catch (Exception e) {
            FileLog.e(e);
            return null;
        }
    }

    private static String messageText(TLRPC.Message message) {
        if (message == null) {
            return "";
        }
        String text = message.message;
        if (text == null || text.isEmpty()) {
            text = MessageObject.getMedia(message) != null ? "[" + MessageObject.getMedia(message).getClass().getSimpleName() + "]" : "";
        }
        return text;
    }

    private static File getAttachmentsDir() {
        File external = ApplicationLoader.applicationContext.getExternalFilesDir(null);
        if (external == null) {
            external = ApplicationLoader.applicationContext.getFilesDir();
        }
        return new File(external, FluxGramConfig.spyAttachmentsFolder());
    }

    public static long getAttachmentsSize() {
        return folderSize(getAttachmentsDir());
    }

    private static long folderSize(File dir) {
        if (dir == null || !dir.exists()) {
            return 0;
        }
        long size = 0;
        File[] files = dir.listFiles();
        if (files != null) {
            for (File file : files) {
                size += file.isDirectory() ? folderSize(file) : file.length();
            }
        }
        return size;
    }

    private static void copyFile(File source, File dest) {
        try (InputStream in = new FileInputStream(source); OutputStream out = new FileOutputStream(dest)) {
            byte[] buffer = new byte[16 * 1024];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    /* ------------------------------------------------------------------ */
    /* Saving                                                              */
    /* ------------------------------------------------------------------ */

    /**
     * Saves a message that is about to be deleted. Media is copied to the
     * attachments folder when the corresponding option is enabled.
     */
    public static void saveDeletedMessage(int account, long dialogId, TLRPC.Message message) {
        if (message == null || !FluxGramConfig.spySaveDeleted()) {
            return;
        }
        if (FluxGramConfig.isDialogExcluded(dialogId)) {
            return;
        }
        final byte[] data = serialize(message);
        if (data == null) {
            return;
        }
        final int mid = message.id;
        final String text = messageText(message);
        final int date = message.date;
        File mediaFile = null;
        if (FluxGramConfig.spySaveAttachments() && MessageObject.getMedia(message) != null) {
            try {
                mediaFile = FileLoader.getInstance(account).getPathToMessage(message, false);
                if (mediaFile != null && !mediaFile.exists()) {
                    mediaFile = null;
                }
            } catch (Exception ignore) {
                mediaFile = null;
            }
        }
        final File sourceMedia = mediaFile;
        executor.execute(() -> {
            File savedMedia = null;
            long mediaSize = 0;
            if (sourceMedia != null) {
                File dir = getAttachmentsDir();
                if (!dir.exists()) {
                    dir.mkdirs();
                }
                File dest = new File(dir, dialogId + "_" + mid + "_" + sourceMedia.getName());
                if (!dest.exists()) {
                    copyFile(sourceMedia, dest);
                }
                if (dest.exists()) {
                    savedMedia = dest;
                    mediaSize = dest.length();
                }
            }
            try {
                ContentValues values = new ContentValues();
                values.put("dialog_id", dialogId);
                values.put("mid", mid);
                values.put("date", date);
                values.put("saved_date", System.currentTimeMillis());
                values.put("text", text);
                values.put("data", data);
                values.put("media_path", savedMedia == null ? null : savedMedia.getAbsolutePath());
                values.put("media_size", mediaSize);
                getInstance().getWritableDatabase().insertWithOnConflict(TABLE_DELETED, null, values, SQLiteDatabase.CONFLICT_REPLACE);
            } catch (Exception e) {
                FileLog.e(e);
            }
            enforceLimitSync();
        });
    }

    public static void saveEditedMessage(long dialogId, TLRPC.Message message) {
        if (message == null || !FluxGramConfig.spySaveEdits()) {
            return;
        }
        if (FluxGramConfig.isDialogExcluded(dialogId)) {
            return;
        }
        final byte[] data = serialize(message);
        if (data == null) {
            return;
        }
        final int mid = message.id;
        final String text = messageText(message);
        final int editDate = message.edit_date;
        executor.execute(() -> {
            try {
                ContentValues values = new ContentValues();
                values.put("dialog_id", dialogId);
                values.put("mid", mid);
                values.put("edit_date", editDate);
                values.put("saved_date", System.currentTimeMillis());
                values.put("text", text);
                values.put("data", data);
                getInstance().getWritableDatabase().insertWithOnConflict(TABLE_EDITED, null, values, SQLiteDatabase.CONFLICT_REPLACE);
            } catch (Exception e) {
                FileLog.e(e);
            }
            enforceLimitSync();
        });
    }

    public static void saveReadMark(long dialogId, int maxId) {
        if (!FluxGramConfig.spySaveReadDate() || maxId <= 0) {
            return;
        }
        final int time = ConnectionsManager.getInstance(UserConfig.selectedAccount).getCurrentTime();
        executor.execute(() -> {
            try {
                ContentValues values = new ContentValues();
                values.put("dialog_id", dialogId);
                values.put("max_id", maxId);
                values.put("read_date", time);
                getInstance().getWritableDatabase().insertWithOnConflict(TABLE_READ, null, values, SQLiteDatabase.CONFLICT_REPLACE);
            } catch (Exception e) {
                FileLog.e(e);
            }
        });
    }

    public static void saveLastOnline(long userId, int lastOnline) {
        if (!FluxGramConfig.spySaveLastOnline() || userId == 0 || lastOnline == 0) {
            return;
        }
        final int time = ConnectionsManager.getInstance(UserConfig.selectedAccount).getCurrentTime();
        executor.execute(() -> {
            try {
                ContentValues values = new ContentValues();
                values.put("user_id", userId);
                values.put("last_online", lastOnline);
                values.put("updated_date", time);
                getInstance().getWritableDatabase().insertWithOnConflict(TABLE_ONLINE, null, values, SQLiteDatabase.CONFLICT_REPLACE);
            } catch (Exception e) {
                FileLog.e(e);
            }
        });
    }

    /* ------------------------------------------------------------------ */
    /* Reading                                                             */
    /* ------------------------------------------------------------------ */

    /** Message ids of a dialog that were kept in the chat after being deleted. */
    public static HashSet<Integer> getDeletedIds(long dialogId) {
        HashSet<Integer> result = new HashSet<>();
        try {
            Cursor cursor = getInstance().getReadableDatabase().rawQuery(
                    "SELECT mid FROM " + TABLE_DELETED + " WHERE dialog_id = ?", new String[]{String.valueOf(dialogId)});
            while (cursor.moveToNext()) {
                result.add(cursor.getInt(0));
            }
            cursor.close();
        } catch (Exception e) {
            FileLog.e(e);
        }
        return result;
    }

    public static int getDeletedCount() {
        return queryInt("SELECT COUNT(*) FROM " + TABLE_DELETED);
    }

    public static int getEditedCount() {
        return queryInt("SELECT COUNT(*) FROM " + TABLE_EDITED);
    }

    private static int queryInt(String query) {
        try {
            Cursor cursor = getInstance().getReadableDatabase().rawQuery(query, null);
            int value = cursor.moveToFirst() ? cursor.getInt(0) : 0;
            cursor.close();
            return value;
        } catch (Exception e) {
            FileLog.e(e);
            return 0;
        }
    }

    private static long queryLong(String query) {
        try {
            Cursor cursor = getInstance().getReadableDatabase().rawQuery(query, null);
            long value = cursor.moveToFirst() ? cursor.getLong(0) : 0;
            cursor.close();
            return value;
        } catch (Exception e) {
            FileLog.e(e);
            return 0;
        }
    }

    public static long getDatabaseSize() {
        synchronized (lock) {
            try {
                return ApplicationLoader.applicationContext.getDatabasePath(DB_NAME).length();
            } catch (Exception e) {
                return 0;
            }
        }
    }

    public static long getTotalSize() {
        return getDatabaseSize() + getAttachmentsSize();
    }

    /* ------------------------------------------------------------------ */
    /* Maintenance                                                         */
    /* ------------------------------------------------------------------ */

    public static void enforceLimitAsync() {
        executor.execute(FluxGramSpyDatabase::enforceLimitSync);
    }

    private static void enforceLimitSync() {
        final long limit = FluxGramConfig.spyCacheLimit();
        if (limit <= 0) {
            return;
        }
        try {
            SQLiteDatabase db = getInstance().getWritableDatabase();
            for (int pass = 0; pass < 3; pass++) {
                final long total = getTotalSize();
                if (total <= limit) {
                    return;
                }
                long need = total - limit;
                long freed = 0;
                while (freed < need) {
                    Cursor cursor = db.rawQuery("SELECT rowid, media_path, media_size, length(data) FROM " + TABLE_DELETED + " ORDER BY saved_date ASC LIMIT 1", null);
                    if (!cursor.moveToFirst()) {
                        cursor.close();
                        break;
                    }
                    long rowId = cursor.getLong(0);
                    String mediaPath = cursor.isNull(1) ? null : cursor.getString(1);
                    long mediaSize = cursor.isNull(2) ? 0 : cursor.getLong(2);
                    long dataSize = cursor.isNull(3) ? 0 : cursor.getLong(3);
                    cursor.close();
                    db.delete(TABLE_DELETED, "rowid = ?", new String[]{String.valueOf(rowId)});
                    freed += dataSize + mediaSize + 256;
                    if (mediaPath != null) {
                        File media = new File(mediaPath);
                        if (media.exists() && media.getAbsolutePath().startsWith(getAttachmentsDir().getAbsolutePath())) {
                            media.delete();
                        }
                    }
                }
                while (freed < need) {
                    Cursor cursor = db.rawQuery("SELECT rowid, length(data) FROM " + TABLE_EDITED + " ORDER BY saved_date ASC LIMIT 1", null);
                    if (!cursor.moveToFirst()) {
                        cursor.close();
                        break;
                    }
                    long rowId = cursor.getLong(0);
                    long dataSize = cursor.isNull(1) ? 0 : cursor.getLong(1);
                    cursor.close();
                    db.delete(TABLE_EDITED, "rowid = ?", new String[]{String.valueOf(rowId)});
                    freed += dataSize + 256;
                }
                db.execSQL("VACUUM");
                if (freed == 0) {
                    return;
                }
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    public static void clearAll() {
        executor.execute(() -> {
            try {
                SQLiteDatabase db = getInstance().getWritableDatabase();
                db.delete(TABLE_DELETED, null, null);
                db.delete(TABLE_EDITED, null, null);
                db.delete(TABLE_READ, null, null);
                db.delete(TABLE_ONLINE, null, null);
                File dir = getAttachmentsDir();
                File[] files = dir.listFiles();
                if (files != null) {
                    for (File file : files) {
                        file.delete();
                    }
                }
                db.execSQL("VACUUM");
            } catch (Exception e) {
                FileLog.e(e);
            }
        });
    }

    public static boolean exportTo(File dest) {
        return runOnExecutor(() -> {
            try {
                SQLiteDatabase db = getInstance().getWritableDatabase();
                db.execSQL("PRAGMA wal_checkpoint(FULL)");
                File source = ApplicationLoader.applicationContext.getDatabasePath(DB_NAME);
                copyFile(source, dest);
                return true;
            } catch (Exception e) {
                FileLog.e(e);
                return false;
            }
        });
    }

    public static boolean exportTo(java.io.OutputStream out) {
        return runOnExecutor(() -> {
            try {
                SQLiteDatabase db = getInstance().getWritableDatabase();
                db.execSQL("PRAGMA wal_checkpoint(FULL)");
                File source = ApplicationLoader.applicationContext.getDatabasePath(DB_NAME);
                try (InputStream in = new FileInputStream(source)) {
                    copyStream(in, out);
                }
                out.flush();
                return true;
            } catch (Exception e) {
                FileLog.e(e);
                return false;
            }
        });
    }

    public static boolean importFrom(java.io.InputStream in) {
        File temp = new File(ApplicationLoader.applicationContext.getCacheDir(), "fluxgram_spy_import.db");
        try (OutputStream out = new FileOutputStream(temp)) {
            copyStream(in, out);
        } catch (Exception e) {
            FileLog.e(e);
            return false;
        }
        return importFrom(temp);
    }

    public static boolean exportTo(android.net.Uri uri, Context context) {
        try (java.io.OutputStream out = context.getContentResolver().openOutputStream(uri)) {
            return out != null && exportTo(out);
        } catch (Exception e) {
            FileLog.e(e);
            return false;
        }
    }

    public static boolean importFrom(android.net.Uri uri, Context context) {
        try (java.io.InputStream in = context.getContentResolver().openInputStream(uri)) {
            return in != null && importFrom(in);
        } catch (Exception e) {
            FileLog.e(e);
            return false;
        }
    }

    private static void copyStream(InputStream in, OutputStream out) throws Exception {
        byte[] buffer = new byte[16 * 1024];
        int read;
        while ((read = in.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
    }

    public static boolean importFrom(File source) {
        return runOnExecutor(() -> {
            try {
                FluxGramSpyDatabase db = getInstance();
                db.close();
                File dest = ApplicationLoader.applicationContext.getDatabasePath(DB_NAME);
                File dir = dest.getParentFile();
                if (dir != null && !dir.exists()) {
                    dir.mkdirs();
                }
                copyFile(source, dest);
                new File(dest.getPath() + "-wal").delete();
                new File(dest.getPath() + "-shm").delete();
                instance = null;
                return true;
            } catch (Exception e) {
                FileLog.e(e);
                return false;
            }
        });
    }
}
