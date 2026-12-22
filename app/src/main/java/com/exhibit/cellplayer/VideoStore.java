package com.exhibit.cellplayer;

import android.content.ContentResolver;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.webkit.MimeTypeMap;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.UUID;

/** Local, private exhibit media library. Files are copied once so they play offline,
 * including after the original USB drive is removed or the device is restarted. */
final class VideoStore {
    static final String[] SCOPES = {"home", "stem", "immune", "vesicle", "gene", "storage"};
    private final ContentResolver resolver;
    private final SharedPreferences prefs;
    private final File directory;

    VideoStore(Context context) {
        resolver = context.getContentResolver();
        prefs = context.getSharedPreferences("exhibit_video_library_v1", Context.MODE_PRIVATE);
        directory = new File(context.getFilesDir(), "exhibit-videos");
    }

    static boolean validScope(String scope) {
        for (String valid : SCOPES) if (valid.equals(scope)) return true;
        return false;
    }

    synchronized String snapshot() {
        JSONObject output = new JSONObject();
        for (String scope : SCOPES) {
            JSONArray items = new JSONArray();
            JSONArray records = readRecords(scope);
            for (int i = 0; i < records.length(); i++) {
                JSONObject record = records.optJSONObject(i);
                if (record == null) continue;
                String storedName = record.optString("file");
                if (!storedName.matches("[a-f0-9-]{36}\\.[a-z0-9]{1,9}")) continue;
                File file = new File(directory, storedName);
                if (!file.isFile() || file.length() == 0) continue;
                try {
                    JSONObject item = new JSONObject();
                    item.put("name", record.optString("name", "视频"));
                    item.put("src", Uri.fromFile(file).toString());
                    items.put(item);
                } catch (Exception ignored) { }
            }
            try { output.put(scope, items); } catch (Exception ignored) { }
        }
        return output.toString();
    }

    private JSONArray readRecords(String scope) {
        try { return new JSONArray(prefs.getString(scope, "[]")); }
        catch (Exception ignored) { return new JSONArray(); }
    }

    private String sourceName(Uri uri) {
        try (Cursor cursor = resolver.query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst() && !cursor.isNull(0)) {
                String name = cursor.getString(0);
                if (name != null && !name.trim().isEmpty()) return name;
            }
        } catch (Exception ignored) { }
        return "视频";
    }

    private String extension(Uri uri, String name) throws IOException {
        String mime = resolver.getType(uri);
        String ext = "";
        int dot = name.lastIndexOf('.');
        if (dot >= 0) ext = name.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (ext.matches("mp4|m4v|mov|webm|mkv|3gp|3gpp|avi|mpeg|mpg|ts|m2ts|ogv|wmv|flv")) return ext;
        if (mime != null && mime.startsWith("video/")) {
            String mapped = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime);
            if (mapped != null && mapped.matches("[a-z0-9]{1,9}") && !mapped.equals("html")) return mapped;
        }
        throw new IOException("不支持的视频格式");
    }

    /** Called on an import worker. Copy atomically, then persist metadata synchronously. */
    void importVideo(String scope, Uri uri) throws Exception {
        if (!validScope(scope) || uri == null || !"content".equals(uri.getScheme()))
            throw new IOException("无效的视频选择");
        String title = sourceName(uri);
        String ext = extension(uri, title);
        if (!directory.isDirectory() && !directory.mkdirs()) throw new IOException("无法创建视频存储目录");
        String key = UUID.randomUUID().toString();
        File temp = new File(directory, key + ".part");
        File destination = new File(directory, key + "." + ext);
        boolean saved = false;
        try {
            try (InputStream input = resolver.openInputStream(uri);
                 FileOutputStream output = new FileOutputStream(temp)) {
                if (input == null) throw new IOException("无法读取视频");
                byte[] buffer = new byte[128 * 1024];
                long total = 0;
                int count;
                while ((count = input.read(buffer)) != -1) {
                    if (count == 0) continue;
                    output.write(buffer, 0, count);
                    total += count;
                }
                if (total == 0) throw new IOException("视频为空");
                output.getFD().sync();
            }
            if (!temp.renameTo(destination)) throw new IOException("保存视频失败");
            synchronized (this) {
                JSONArray records = readRecords(scope);
                JSONObject item = new JSONObject();
                item.put("name", title);
                item.put("file", destination.getName());
                records.put(item);
                if (!prefs.edit().putString(scope, records.toString()).commit()) throw new IOException("保存列表失败");
            }
            saved = true;
        } finally {
            if (temp.exists()) temp.delete();
            if (!saved && destination.exists()) destination.delete();
        }
    }
}
