package com.tabletdesktop;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.net.URI;
import java.util.ArrayList;
import java.util.Locale;

final class DesktopItem {
    static final String TYPE_APP = "app";
    static final String TYPE_FILE = "file";
    static final String TYPE_WEB = "web";
    static final String TYPE_FOLDER = "folder";

    final String id;
    final String type;
    String label;
    final String packageName;
    final String activityName;
    final String localPath;
    final String mimeType;
    final long sizeBytes;
    final String url;
    final ArrayList<DesktopItem> children;
    int col;
    int row;

    private DesktopItem(String id, String type, String label, String packageName,
                        String activityName, String localPath, String mimeType,
                        long sizeBytes, String url, ArrayList<DesktopItem> children,
                        int col, int row) {
        this.id = id;
        this.type = type;
        this.label = label;
        this.packageName = packageName;
        this.activityName = activityName;
        this.localPath = localPath;
        this.mimeType = mimeType;
        this.sizeBytes = sizeBytes;
        this.url = url;
        this.children = children != null ? children : new ArrayList<>();
        this.col = col;
        this.row = row;
    }

    static DesktopItem createApp(String id, String label, String packageName,
                                 String activityName, int col, int row) {
        return new DesktopItem(id, TYPE_APP, label, packageName, activityName,
                null, null, 0L, null, null, col, row);
    }

    static DesktopItem createFile(String id, String label, String localPath,
                                  String mimeType, long sizeBytes, int col, int row) {
        return new DesktopItem(id, TYPE_FILE, label, null, null,
                localPath, mimeType, sizeBytes, null, null, col, row);
    }

    static DesktopItem createWeb(String id, String label, String url, int col, int row) {
        return new DesktopItem(id, TYPE_WEB, label, null, null,
                null, null, 0L, url, null, col, row);
    }

    static DesktopItem createFolder(String id, String label, int col, int row) {
        return new DesktopItem(id, TYPE_FOLDER, label, null, null,
                null, null, 0L, null, new ArrayList<>(), col, row);
    }

    boolean isApp() {
        return TYPE_APP.equals(type);
    }

    boolean isFile() {
        return TYPE_FILE.equals(type);
    }

    boolean isWeb() {
        return TYPE_WEB.equals(type);
    }

    boolean isFolder() {
        return TYPE_FOLDER.equals(type);
    }

    String shortHost() {
        if (url == null || url.isEmpty()) {
            return "WEB";
        }
        try {
            String host = URI.create(url).getHost();
            if (host != null && !host.isEmpty()) {
                if (host.startsWith("www.")) {
                    host = host.substring(4);
                }
                return host;
            }
        } catch (Exception ignored) {
        }
        return url;
    }

    boolean isImage() {
        if (mimeType != null && mimeType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            return true;
        }
        String ext = extension();
        return ext.equals("JPG") || ext.equals("JPEG") || ext.equals("PNG")
                || ext.equals("WEBP") || ext.equals("GIF") || ext.equals("BMP");
    }

    String extension() {
        if (label == null) {
            return "";
        }
        int dot = label.lastIndexOf('.');
        if (dot <= 0 || dot >= label.length() - 1) {
            return "";
        }
        String ext = label.substring(dot + 1).trim().toUpperCase(Locale.ROOT);
        return ext.length() > 5 ? ext.substring(0, 5) : ext;
    }

    String formattedSize() {
        if (sizeBytes <= 0) {
            return "0 B";
        }
        if (sizeBytes < 1024) {
            return sizeBytes + " B";
        }
        double kb = sizeBytes / 1024.0;
        if (kb < 1024) {
            return String.format(Locale.ROOT, "%.1f KB", kb);
        }
        double mb = kb / 1024.0;
        if (mb < 1024) {
            return String.format(Locale.ROOT, "%.1f MB", mb);
        }
        return String.format(Locale.ROOT, "%.2f GB", mb / 1024.0);
    }

    JSONObject toJson() throws JSONException {
        JSONObject obj = new JSONObject();
        obj.put("id", id);
        obj.put("type", type);
        obj.put("label", label != null ? label : "");
        if (packageName != null) {
            obj.put("packageName", packageName);
        }
        if (activityName != null) {
            obj.put("activityName", activityName);
        }
        if (localPath != null) {
            obj.put("localPath", localPath);
        }
        if (mimeType != null) {
            obj.put("mimeType", mimeType);
        }
        if (url != null) {
            obj.put("url", url);
        }
        if (isFolder()) {
            JSONArray childArray = new JSONArray();
            for (DesktopItem child : children) {
                childArray.put(child.toJson());
            }
            obj.put("children", childArray);
        }
        obj.put("sizeBytes", sizeBytes);
        obj.put("col", col);
        obj.put("row", row);
        return obj;
    }

    static DesktopItem fromJson(JSONObject obj) {
        String id = obj.optString("id", "");
        String type = obj.optString("type", "");
        String label = obj.optString("label", "");
        int col = Math.max(0, obj.optInt("col", 0));
        int row = Math.max(0, obj.optInt("row", 0));
        if (id.isEmpty()) {
            return null;
        }
        if (TYPE_APP.equals(type)) {
            String packageName = obj.optString("packageName", "");
            if (packageName.isEmpty()) {
                return null;
            }
            String activityName = obj.optString("activityName", "");
            return createApp(id, label, packageName,
                    activityName.isEmpty() ? null : activityName, col, row);
        } else if (TYPE_FILE.equals(type)) {
            String localPath = obj.optString("localPath", "");
            if (localPath.isEmpty()) {
                return null;
            }
            String mimeType = obj.optString("mimeType", "application/octet-stream");
            long sizeBytes = obj.optLong("sizeBytes", 0L);
            return createFile(id, label, localPath, mimeType, sizeBytes, col, row);
        } else if (TYPE_WEB.equals(type)) {
            String url = obj.optString("url", "");
            if (url.isEmpty()) {
                return null;
            }
            return createWeb(id, label, url, col, row);
        } else if (TYPE_FOLDER.equals(type)) {
            DesktopItem folder = createFolder(id, label, col, row);
            JSONArray childArray = obj.optJSONArray("children");
            if (childArray != null) {
                for (int i = 0; i < childArray.length(); i++) {
                    JSONObject childObj = childArray.optJSONObject(i);
                    if (childObj == null) {
                        continue;
                    }
                    DesktopItem child = fromJson(childObj);
                    if (child != null) {
                        folder.children.add(child);
                    }
                }
            }
            return folder;
        }
        return null;
    }
}
