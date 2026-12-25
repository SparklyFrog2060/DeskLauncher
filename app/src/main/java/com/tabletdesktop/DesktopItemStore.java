package com.tabletdesktop;

import android.content.ClipData;
import android.content.ClipDescription;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.util.Log;
import android.util.LruCache;
import android.webkit.MimeTypeMap;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class DesktopItemStore {
    private static final String TAG = "DesktopItemStore";
    private static final String PREFS_NAME = "desk_settings";
    private static final String KEY_DESKTOP_ITEMS = "desktop_items_json";
    private static final long MAX_FILE_BYTES = 250L * 1024L * 1024L;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final ExecutorService IO = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "desk-files");
        thread.setDaemon(true);
        return thread;
    });

    interface ImportCallback {
        void onComplete(List<DesktopItem> imported, int failedCount, boolean needsStoragePermission);
    }

    interface ThumbnailCallback {
        void onThumbnailReady(Bitmap bitmap);
    }

    static final class ImportedFileDraft {
        final String id;
        final String displayName;
        final String localPath;
        final String mimeType;
        final long sizeBytes;

        ImportedFileDraft(String id, String displayName, String localPath, String mimeType, long sizeBytes) {
            this.id = id;
            this.displayName = displayName;
            this.localPath = localPath;
            this.mimeType = mimeType;
            this.sizeBytes = sizeBytes;
        }
    }

    private final Context context;
    private final File filesDir;
    private final LruCache<String, Bitmap> thumbnailCache;

    DesktopItemStore(Context context) {
        this.context = context.getApplicationContext();
        this.filesDir = new File(this.context.getFilesDir(), DeskFileProvider.FILES_SUBDIR);
        this.thumbnailCache = new LruCache<String, Bitmap>(8 * 1024 * 1024) {
            @Override
            protected int sizeOf(String key, Bitmap value) {
                return value.getByteCount();
            }
        };
    }

    File getFilesDir() {
        return filesDir;
    }

    ArrayList<DesktopItem> loadItems() {
        ArrayList<DesktopItem> items = new ArrayList<>();
        String raw = preferences().getString(KEY_DESKTOP_ITEMS, null);
        if (raw == null || raw.isEmpty()) {
            return items;
        }
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.optJSONObject(i);
                if (obj == null) {
                    continue;
                }
                DesktopItem item = DesktopItem.fromJson(obj);
                if (item == null) {
                    continue;
                }
                if (item.isFile() && !new File(item.localPath).isFile()) {
                    continue;
                }
                if (item.isFolder()) {
                    pruneMissingFiles(item);
                }
                items.add(item);
            }
        } catch (JSONException exception) {
            Log.w(TAG, "Failed to parse saved desktop items", exception);
        }
        return items;
    }

    private void pruneMissingFiles(DesktopItem folder) {
        folder.children.removeIf(child -> {
            if (child.isFile()) {
                return !new File(child.localPath).isFile();
            }
            if (child.isFolder()) {
                pruneMissingFiles(child);
            }
            return false;
        });
    }

    void saveItems(List<DesktopItem> items) {
        JSONArray array = new JSONArray();
        for (DesktopItem item : items) {
            try {
                array.put(item.toJson());
            } catch (JSONException exception) {
                Log.w(TAG, "Failed to serialize desktop item " + item.label, exception);
            }
        }
        preferences().edit().putString(KEY_DESKTOP_ITEMS, array.toString()).apply();
    }

    void deleteFileIfOwned(DesktopItem item) {
        if (item == null) {
            return;
        }
        if (item.isFolder()) {
            for (DesktopItem child : new ArrayList<>(item.children)) {
                deleteFileIfOwned(child);
            }
            return;
        }
        if (!item.isFile() || item.localPath == null) {
            return;
        }
        thumbnailCache.remove(item.localPath);
        File file = new File(item.localPath);
        IO.execute(() -> {
            try {
                String basePath = filesDir.getCanonicalPath() + File.separator;
                if (file.getCanonicalPath().startsWith(basePath) && file.isFile()) {
                    file.delete();
                }
            } catch (Exception exception) {
                Log.w(TAG, "Could not delete desktop file copy", exception);
            }
        });
    }

    List<Uri> extractUrisFromClipData(ClipData clipData) {
        ArrayList<Uri> uris = new ArrayList<>();
        if (clipData == null) {
            return uris;
        }
        ClipDescription description = clipData.getDescription();
        if (description != null) {
            StringBuilder mimes = new StringBuilder();
            for (int i = 0; i < description.getMimeTypeCount(); i++) {
                if (i > 0) {
                    mimes.append(", ");
                }
                mimes.append(description.getMimeType(i));
            }
            Log.i(TAG, "ClipData mimeTypes=[" + mimes + "], itemCount=" + clipData.getItemCount());
        }
        for (int i = 0; i < clipData.getItemCount(); i++) {
            ClipData.Item item = clipData.getItemAt(i);
            if (item == null) {
                continue;
            }
            boolean added = false;
            Uri uri = item.getUri();
            if (uri != null) {
                addUnique(uris, uri);
                added = true;
            }
            Intent intent = item.getIntent();
            if (intent != null) {
                int before = uris.size();
                extractUrisFromIntent(intent, uris);
                if (uris.size() > before) {
                    added = true;
                }
            }
            if (!added && item.getText() != null) {
                String text = item.getText().toString().trim();
                extractUrisFromText(text, uris);
            }
        }
        return uris;
    }

    void extractUrisFromIntent(Intent intent, List<Uri> out) {
        if (intent == null) {
            return;
        }
        Uri data = intent.getData();
        if (data != null) {
            addUnique(out, data);
        }
        ClipData clipData = intent.getClipData();
        if (clipData != null) {
            for (int i = 0; i < clipData.getItemCount(); i++) {
                ClipData.Item item = clipData.getItemAt(i);
                if (item != null && item.getUri() != null) {
                    addUnique(out, item.getUri());
                }
            }
        }
        try {
            Uri singleStream = intent.getParcelableExtra(Intent.EXTRA_STREAM);
            if (singleStream != null) {
                addUnique(out, singleStream);
            }
            ArrayList<Uri> streams = intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
            if (streams != null) {
                for (Uri stream : streams) {
                    if (stream != null) {
                        addUnique(out, stream);
                    }
                }
            }
        } catch (Exception exception) {
            Log.w(TAG, "Could not read EXTRA_STREAM", exception);
        }
    }

    private void extractUrisFromText(String text, List<Uri> out) {
        if (text == null || text.isEmpty()) {
            return;
        }
        String[] lines = text.split("[\\r\\n]+");
        for (String rawLine : lines) {
            String line = rawLine.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            if (line.startsWith("content://") || line.startsWith("file://")) {
                addUnique(out, Uri.parse(line));
            } else if (line.startsWith("/")) {
                File candidate = new File(line);
                if (candidate.exists() && candidate.isFile()) {
                    addUnique(out, Uri.fromFile(candidate));
                }
            }
        }
    }

    private void addUnique(List<Uri> list, Uri uri) {
        if (uri == null) {
            return;
        }
        String value = uri.toString();
        for (Uri existing : list) {
            if (value.equals(existing.toString())) {
                return;
            }
        }
        list.add(uri);
    }

    void importUris(List<Uri> uris, String fallbackMimeType, Runnable onFinishedOnMain, ImportCallback callback) {
        final List<Uri> copyList = new ArrayList<>(uris);
        IO.execute(() -> {
            List<DesktopItem> imported = new ArrayList<>();
            int failed = 0;
            boolean needsStoragePermission = false;
            try {
                if (!filesDir.isDirectory() && !filesDir.mkdirs()) {
                    throw new IllegalStateException("Cannot create desktop_files dir");
                }
                for (Uri uri : copyList) {
                    try {
                        ImportedFileDraft draft = copyUriToStore(uri, fallbackMimeType);
                        imported.add(DesktopItem.createFile(
                                draft.id, draft.displayName, draft.localPath,
                                draft.mimeType, draft.sizeBytes, 0, 0));
                    } catch (SecurityException securityException) {
                        Log.w(TAG, "Permission denied importing " + uri, securityException);
                        failed++;
                        if ("file".equalsIgnoreCase(uri.getScheme())) {
                            needsStoragePermission = true;
                        }
                    } catch (Exception exception) {
                        Log.w(TAG, "Failed importing " + uri, exception);
                        failed++;
                        if ("file".equalsIgnoreCase(uri.getScheme())
                                && exception.getMessage() != null
                                && exception.getMessage().toLowerCase(Locale.ROOT).contains("permission")) {
                            needsStoragePermission = true;
                        }
                    }
                }
            } catch (Exception exception) {
                Log.e(TAG, "Import batch failed", exception);
                failed += Math.max(0, copyList.size() - imported.size() - failed);
            }
            final int failedCount = failed;
            final boolean requestPermission = needsStoragePermission;
            MAIN.post(() -> {
                if (onFinishedOnMain != null) {
                    onFinishedOnMain.run();
                }
                callback.onComplete(imported, failedCount, requestPermission);
            });
        });
    }

    private ImportedFileDraft copyUriToStore(Uri uri, String fallbackMimeType) throws Exception {
        ContentResolver resolver = context.getContentResolver();
        String scheme = uri.getScheme();
        String mimeType = resolveMimeType(resolver, uri, fallbackMimeType);
        String displayName = resolveDisplayName(resolver, uri, mimeType);
        String safeName = sanitizeFileName(displayName);
        String id = UUID.randomUUID().toString();
        String storedName = id.substring(0, 8) + "__" + safeName;
        File destination = new File(filesDir, storedName);
        File temp = new File(filesDir, storedName + ".part");
        long total = 0L;
        try {
            InputStream rawInput;
            if ("file".equalsIgnoreCase(scheme)) {
                String path = uri.getPath();
                if (path == null) {
                    throw new IllegalArgumentException("Empty file path");
                }
                File source = new File(path);
                if (!source.isFile()) {
                    throw new IllegalStateException("File does not exist or is a folder: " + path);
                }
                try {
                    rawInput = new FileInputStream(source);
                } catch (Exception directError) {
                    Uri mediaUri = findMediaStoreUriForPath(resolver, path);
                    if (mediaUri != null) {
                        rawInput = resolver.openInputStream(mediaUri);
                    } else {
                        throw directError;
                    }
                }
            } else {
                rawInput = resolver.openInputStream(uri);
            }
            if (rawInput == null) {
                throw new IllegalStateException("openInputStream returned null for " + uri);
            }
            try (InputStream input = new BufferedInputStream(rawInput);
                 OutputStream output = new BufferedOutputStream(new FileOutputStream(temp))) {
                byte[] buffer = new byte[32 * 1024];
                int read;
                while ((read = input.read(buffer)) != -1) {
                    total += read;
                    if (total > MAX_FILE_BYTES) {
                        throw new IllegalStateException("File exceeds 250 MB limit");
                    }
                    output.write(buffer, 0, read);
                }
                output.flush();
            }
            if (!temp.renameTo(destination)) {
                throw new IllegalStateException("Could not finalize copied file");
            }
        } catch (Exception exception) {
            temp.delete();
            throw exception;
        }
        if (mimeType == null || mimeType.isEmpty() || "application/octet-stream".equals(mimeType)) {
            String fromName = guessMimeFromFileName(safeName);
            if (fromName != null) {
                mimeType = fromName;
            }
        }
        return new ImportedFileDraft(id, displayName, destination.getAbsolutePath(),
                mimeType != null ? mimeType : "application/octet-stream", total);
    }

    private Uri findMediaStoreUriForPath(ContentResolver resolver, String path) {
        Uri[] tables = new Uri[]{
                MediaStore.Files.getContentUri("external"),
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        };
        String[] projection = new String[]{MediaStore.MediaColumns._ID};
        String selection = MediaStore.MediaColumns.DATA + "=?";
        String[] args = new String[]{path};
        for (Uri table : tables) {
            try (Cursor cursor = resolver.query(table, projection, selection, args, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    long id = cursor.getLong(0);
                    return ContentUris.withAppendedId(table, id);
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private String resolveMimeType(ContentResolver resolver, Uri uri, String fallbackMimeType) {
        String mime = null;
        try {
            if ("content".equalsIgnoreCase(uri.getScheme())) {
                mime = resolver.getType(uri);
            }
        } catch (Exception ignored) {
        }
        if (mime == null || mime.isEmpty()) {
            mime = guessMimeFromFileName(uri.getLastPathSegment());
        }
        if ((mime == null || mime.isEmpty()) && fallbackMimeType != null
                && !fallbackMimeType.contains("*")) {
            mime = fallbackMimeType;
        }
        return mime != null ? mime : "application/octet-stream";
    }

    private String resolveDisplayName(ContentResolver resolver, Uri uri, String mimeType) {
        String name = null;
        if ("content".equalsIgnoreCase(uri.getScheme())) {
            try (Cursor cursor = resolver.query(uri,
                    new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (idx >= 0) {
                        name = cursor.getString(idx);
                    }
                }
            } catch (Exception ignored) {
            }
        }
        if (name == null || name.trim().isEmpty()) {
            name = uri.getLastPathSegment();
        }
        if (name != null) {
            int slash = name.lastIndexOf('/');
            if (slash >= 0 && slash < name.length() - 1) {
                name = name.substring(slash + 1);
            }
            int colon = name.lastIndexOf(':');
            if (colon >= 0 && colon < name.length() - 1 && !name.contains(".")) {
                name = name.substring(colon + 1);
            }
        }
        if (name == null || name.trim().isEmpty()) {
            String ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType);
            name = "Plik_" + (System.currentTimeMillis() % 100000)
                    + (ext != null && !ext.isEmpty() ? "." + ext : "");
        }
        return name.trim();
    }

    private String guessMimeFromFileName(String name) {
        if (name == null) {
            return null;
        }
        int dot = name.lastIndexOf('.');
        if (dot >= 0 && dot < name.length() - 1) {
            String ext = name.substring(dot + 1).toLowerCase(Locale.ROOT);
            return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
        }
        return null;
    }

    private String sanitizeFileName(String name) {
        String cleaned = name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]+", "_").trim();
        if (cleaned.isEmpty() || cleaned.equals(".") || cleaned.equals("..")) {
            cleaned = "file_" + System.currentTimeMillis();
        }
        if (cleaned.length() > 100) {
            int dot = cleaned.lastIndexOf('.');
            String ext = (dot > cleaned.length() - 10 && dot > 0) ? cleaned.substring(dot) : "";
            cleaned = cleaned.substring(0, 100 - ext.length()) + ext;
        }
        return cleaned;
    }

    void loadThumbnail(DesktopItem item, int targetPx, ThumbnailCallback callback) {
        if (item == null || !item.isFile() || !item.isImage() || item.localPath == null) {
            return;
        }
        Bitmap cached = thumbnailCache.get(item.localPath);
        if (cached != null && !cached.isRecycled()) {
            callback.onThumbnailReady(cached);
            return;
        }
        final String path = item.localPath;
        IO.execute(() -> {
            Bitmap bitmap = decodeThumbnail(path, targetPx);
            if (bitmap != null) {
                thumbnailCache.put(path, bitmap);
                MAIN.post(() -> callback.onThumbnailReady(bitmap));
            }
        });
    }

    private Bitmap decodeThumbnail(String path, int targetPx) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return null;
            }
            int sample = 1;
            int minSide = Math.min(bounds.outWidth, bounds.outHeight);
            while (minSide / (sample * 2) >= targetPx) {
                sample *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            Bitmap decoded = BitmapFactory.decodeFile(path, opts);
            if (decoded == null) {
                return null;
            }
            int size = Math.min(decoded.getWidth(), decoded.getHeight());
            int x = (decoded.getWidth() - size) / 2;
            int y = (decoded.getHeight() - size) / 2;
            Bitmap cropped = Bitmap.createBitmap(decoded, x, y, size, size);
            Bitmap scaled = Bitmap.createScaledBitmap(cropped, targetPx, targetPx, true);
            if (cropped != decoded && cropped != scaled) {
                cropped.recycle();
            }
            if (decoded != scaled) {
                decoded.recycle();
            }
            return scaled;
        } catch (Throwable ignored) {
            return null;
        }
    }

    Intent buildOpenIntent(DesktopItem item) {
        File file = new File(item.localPath);
        Uri uri = DeskFileProvider.getUriForFile(file);
        String mime = item.mimeType != null && !item.mimeType.isEmpty()
                ? item.mimeType : "application/octet-stream";
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(uri, mime);
        intent.setClipData(DeskFileProvider.createReadClip(item.label, uri));
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        return intent;
    }

    Intent buildShareIntent(DesktopItem item) {
        File file = new File(item.localPath);
        Uri uri = DeskFileProvider.getUriForFile(file);
        String mime = item.mimeType != null && !item.mimeType.isEmpty()
                ? item.mimeType : "*/*";
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType(mime);
        intent.putExtra(Intent.EXTRA_STREAM, uri);
        intent.putExtra(Intent.EXTRA_SUBJECT, item.label);
        intent.setClipData(DeskFileProvider.createReadClip(item.label, uri));
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        return Intent.createChooser(intent, "Udostępnij plik");
    }

    private SharedPreferences preferences() {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}
