package com.tabletdesktop;

import android.app.WallpaperManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.WindowManager;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class DeskWallpaperStore {
    private static final String PREFS_NAME = "desk_settings";
    private static final String KEY_WALLPAPER_FILE = "wallpaper_file";
    private static final String KEY_WALLPAPER_TITLE = "wallpaper_title";
    private static final int MAX_DOWNLOAD_BYTES = 20 * 1024 * 1024;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final ExecutorService IO = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "desk-wallpapers");
        thread.setDaemon(true);
        return thread;
    });

    private static final List<Preset> PRESETS = Collections.unmodifiableList(Arrays.asList(
            new Preset("Sequoia", "Coastal light", "photo-1500530855697-b586d89ba3ee",
                    new int[]{0xFF172A39, 0xFF53747A, 0xFFD7B8A0}),
            new Preset("Sonoma", "Alpine dusk", "photo-1470770841072-f978cf4d019e",
                    new int[]{0xFF182A46, 0xFF54708D, 0xFFD09A87}),
            new Preset("Ventura", "Golden hour", "photo-1470252649378-9c29740c9fa8",
                    new int[]{0xFF39435A, 0xFFD38C67, 0xFFDED2A4}),
            new Preset("Monterey", "Deep blue", "photo-1518837695005-2083093ee35b",
                    new int[]{0xFF102D49, 0xFF3A8296, 0xFFC9C7BE}),
            new Preset("Big Sur", "Forest mist", "photo-1448375240586-882707db888b",
                    new int[]{0xFF183B39, 0xFF65806F, 0xFFC6B99F}),
            new Preset("Liquid Glass", "Aurora", "photo-1519681393784-d120267933ba",
                    new int[]{0xFF151D3B, 0xFF68668A, 0xFF94B8B5})
    ));

    interface Listener {
        void onWallpaperReady(Bitmap bitmap, String title);

        void onWallpaperError(String message);
    }

    static final class Preset {
        final String title;
        final String subtitle;
        final String photoId;
        final int[] swatchColors;

        Preset(String title, String subtitle, String photoId, int[] swatchColors) {
            this.title = title;
            this.subtitle = subtitle;
            this.photoId = photoId;
            this.swatchColors = swatchColors;
        }
    }

    private final Context context;
    private final File wallpaperDirectory;

    DeskWallpaperStore(Context context) {
        this.context = context.getApplicationContext();
        wallpaperDirectory = new File(this.context.getFilesDir(), "wallpapers");
    }

    static List<Preset> presets() {
        return PRESETS;
    }

    void loadSaved(Listener listener) {
        String fileName = preferences().getString(KEY_WALLPAPER_FILE, null);
        if (fileName == null) {
            return;
        }
        File file = new File(wallpaperDirectory, fileName);
        if (!file.isFile()) {
            return;
        }
        IO.execute(() -> {
            Bitmap bitmap = decodeForScreen(file);
            if (bitmap != null) {
                String title = preferences().getString(KEY_WALLPAPER_TITLE, "Wallpaper");
                MAIN.post(() -> listener.onWallpaperReady(bitmap, title));
            }
        });
    }

    void selectPreset(Preset preset, Listener listener) {
        IO.execute(() -> {
            String fileName = preset.photoId + ".jpg";
            File file = new File(wallpaperDirectory, fileName);
            try {
                if (!file.isFile() || file.length() == 0) {
                    download(preset, file);
                }
                applyFile(file, fileName, preset.title + " · " + preset.subtitle, listener);
            } catch (Exception exception) {
                postError(listener, "Nie udało się pobrać tapety. Sprawdź połączenie.");
            }
        });
    }

    void selectImage(Uri uri, Listener listener) {
        IO.execute(() -> {
            String fileName = "custom-" + System.currentTimeMillis() + ".img";
            File file = new File(wallpaperDirectory, fileName);
            try {
                if (!wallpaperDirectory.isDirectory() && !wallpaperDirectory.mkdirs()) {
                    throw new IllegalStateException("Cannot create wallpaper cache");
                }
                try (InputStream input = context.getContentResolver().openInputStream(uri);
                     OutputStream output = new BufferedOutputStream(new FileOutputStream(file))) {
                    if (input == null) {
                        throw new IllegalStateException("Cannot open selected image");
                    }
                    copyLimited(input, output);
                }
                applyFile(file, fileName, "Własne zdjęcie", listener);
            } catch (Exception exception) {
                postError(listener, "Nie udało się ustawić wybranego zdjęcia.");
            }
        });
    }

    private void download(Preset preset, File destination) throws Exception {
        if (!wallpaperDirectory.isDirectory() && !wallpaperDirectory.mkdirs()) {
            throw new IllegalStateException("Cannot create wallpaper cache");
        }
        File temporaryFile = new File(wallpaperDirectory, destination.getName() + ".part");
        URL url = URI.create("https://images.unsplash.com/" + preset.photoId
            + "?auto=format&fit=crop&w=2200&q=82").toURL();
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setConnectTimeout(12_000);
        connection.setReadTimeout(18_000);
        connection.setInstanceFollowRedirects(true);
        try {
            connection.connect();
            int responseCode = connection.getResponseCode();
            if (responseCode < 200 || responseCode >= 300) {
                throw new IllegalStateException("Wallpaper server returned " + responseCode);
            }
            try (InputStream input = new BufferedInputStream(connection.getInputStream());
                 OutputStream output = new BufferedOutputStream(new FileOutputStream(temporaryFile))) {
                copyLimited(input, output);
            }
            if (!temporaryFile.renameTo(destination)) {
                throw new IllegalStateException("Cannot finalize wallpaper cache file");
            }
        } catch (Exception exception) {
            temporaryFile.delete();
            throw exception;
        } finally {
            connection.disconnect();
        }
    }

    private void copyLimited(InputStream input, OutputStream output) throws Exception {
        byte[] buffer = new byte[16 * 1024];
        int total = 0;
        int count;
        while ((count = input.read(buffer)) != -1) {
            total += count;
            if (total > MAX_DOWNLOAD_BYTES) {
                throw new IllegalStateException("Image is too large");
            }
            output.write(buffer, 0, count);
        }
        output.flush();
    }

    private void applyFile(File file, String fileName, String title, Listener listener) throws Exception {
        Bitmap bitmap = decodeForScreen(file);
        if (bitmap == null) {
            throw new IllegalStateException("Unsupported image");
        }
        WallpaperManager wallpaperManager = WallpaperManager.getInstance(context);
        wallpaperManager.setBitmap(bitmap, (Rect) null, true, WallpaperManager.FLAG_SYSTEM);
        preferences().edit()
                .putString(KEY_WALLPAPER_FILE, fileName)
                .putString(KEY_WALLPAPER_TITLE, title)
                .apply();
        MAIN.post(() -> listener.onWallpaperReady(bitmap, title));
    }

    private Bitmap decodeForScreen(File file) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getAbsolutePath(), bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            return null;
        }

        DisplayMetrics metrics = new DisplayMetrics();
        WindowManager windowManager = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
        if (windowManager != null) {
            windowManager.getDefaultDisplay().getRealMetrics(metrics);
        } else {
            metrics.setTo(context.getResources().getDisplayMetrics());
        }
        int targetWidth = Math.max(1, metrics.widthPixels);
        int targetHeight = Math.max(1, metrics.heightPixels);
        int sampleSize = 1;
        while (bounds.outWidth / (sampleSize * 2) >= targetWidth
                && bounds.outHeight / (sampleSize * 2) >= targetHeight) {
            sampleSize *= 2;
        }

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sampleSize;
        options.inPreferredConfig = Bitmap.Config.ARGB_8888;
        Bitmap decoded = BitmapFactory.decodeFile(file.getAbsolutePath(), options);
        if (decoded == null) {
            return null;
        }

        float targetRatio = targetWidth / (float) targetHeight;
        int cropX = 0;
        int cropY = 0;
        int cropWidth = decoded.getWidth();
        int cropHeight = decoded.getHeight();
        if (cropWidth / (float) cropHeight > targetRatio) {
            cropWidth = Math.max(1, Math.round(cropHeight * targetRatio));
            cropX = (decoded.getWidth() - cropWidth) / 2;
        } else {
            cropHeight = Math.max(1, Math.round(cropWidth / targetRatio));
            cropY = (decoded.getHeight() - cropHeight) / 2;
        }
        Bitmap cropped = Bitmap.createBitmap(decoded, cropX, cropY, cropWidth, cropHeight);
        Bitmap scaled = Bitmap.createScaledBitmap(cropped, targetWidth, targetHeight, true);
        if (cropped != decoded && cropped != scaled) {
            cropped.recycle();
        }
        if (decoded != scaled) {
            decoded.recycle();
        }
        return scaled;
    }

    private void postError(Listener listener, String message) {
        MAIN.post(() -> listener.onWallpaperError(message));
    }

    private android.content.SharedPreferences preferences() {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}