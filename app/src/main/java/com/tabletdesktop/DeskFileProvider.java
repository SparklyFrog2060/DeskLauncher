package com.tabletdesktop;

import android.content.ClipData;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import android.webkit.MimeTypeMap;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Locale;

public class DeskFileProvider extends ContentProvider {
    static final String AUTHORITY = "com.tabletdesktop.fileprovider";
    static final String FILES_SUBDIR = "desktop_files";

    private File baseDir() {
        return new File(getContext().getFilesDir(), FILES_SUBDIR);
    }

    static Uri getUriForFile(File file) {
        return new Uri.Builder()
                .scheme("content")
                .authority(AUTHORITY)
                .appendPath(file.getName())
                .build();
    }

    private File resolveSafeFile(Uri uri) throws FileNotFoundException {
        if (uri == null || getContext() == null) {
            throw new FileNotFoundException("Missing URI or context");
        }
        String fileName = uri.getLastPathSegment();
        if (fileName == null || fileName.isEmpty() || fileName.contains("/") || fileName.contains("..")) {
            throw new FileNotFoundException("Invalid file name");
        }
        File dir = baseDir();
        File target = new File(dir, fileName);
        try {
            String dirPath = dir.getCanonicalPath() + File.separator;
            String targetPath = target.getCanonicalPath();
            if (!targetPath.startsWith(dirPath)) {
                throw new FileNotFoundException("Path outside desktop_files");
            }
        } catch (IOException exception) {
            throw new FileNotFoundException("Cannot canonicalize path");
        }
        if (!target.isFile()) {
            throw new FileNotFoundException("File not found: " + fileName);
        }
        return target;
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection,
                        String[] selectionArgs, String sortOrder) {
        try {
            File file = resolveSafeFile(uri);
            String[] cols = projection != null ? projection : new String[]{
                    OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE
            };
            String displayName = stripPrefix(file.getName());
            MatrixCursor cursor = new MatrixCursor(cols, 1);
            MatrixCursor.RowBuilder row = cursor.newRow();
            for (String col : cols) {
                if (OpenableColumns.DISPLAY_NAME.equals(col)) {
                    row.add(displayName);
                } else if (OpenableColumns.SIZE.equals(col)) {
                    row.add(file.length());
                } else {
                    row.add(null);
                }
            }
            return cursor;
        } catch (FileNotFoundException ignored) {
            return null;
        }
    }

    @Override
    public String getType(Uri uri) {
        String name = uri != null ? uri.getLastPathSegment() : null;
        if (name == null) {
            return "application/octet-stream";
        }
        int dot = name.lastIndexOf('.');
        if (dot >= 0 && dot < name.length() - 1) {
            String ext = name.substring(dot + 1).toLowerCase(Locale.ROOT);
            String mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
            if (mime != null) {
                return mime;
            }
        }
        return "application/octet-stream";
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        File file = resolveSafeFile(uri);
        if (mode != null && (mode.contains("w") || mode.contains("t"))) {
            throw new SecurityException("Read-only desktop file provider");
        }
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        throw new UnsupportedOperationException("Read-only provider");
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("Read-only provider");
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("Read-only provider");
    }

    private static String stripPrefix(String storedName) {
        int sep = storedName.indexOf("__");
        if (sep > 0 && sep + 2 < storedName.length()) {
            return storedName.substring(sep + 2);
        }
        return storedName;
    }

    static ClipData createReadClip(String label, Uri uri) {
        return ClipData.newRawUri(label, uri);
    }
}
