package com.filebox.explorer;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** File helpers used by the UI. All calls are safe to run on a background thread. */
public final class FileOps {

    private FileOps() {
    }

    public static String humanSize(long bytes) {
        if (bytes < 0) return "?";
        if (bytes < 1024) return bytes + " B";
        double value = bytes;
        String[] units = {"KB", "MB", "GB", "TB"};
        int unit = -1;
        while (value >= 1024 && unit < units.length - 1) {
            value /= 1024;
            unit++;
        }
        return String.format(Locale.US, "%.1f %s", value, units[unit]);
    }

    public static String date(long millis) {
        return new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(new Date(millis));
    }

    public static String mimeOf(File file) {
        return mimeOf(file.getName());
    }

    public static String mimeOf(String fileName) {
        String name = fileName.toLowerCase(Locale.US);
        int dot = name.lastIndexOf('.');
        String ext = dot >= 0 ? name.substring(dot + 1) : "";
        switch (ext) {
            case "jpg": case "jpeg": case "png": case "gif": case "webp": case "bmp":
                return "image/*";
            case "mp4": case "mkv": case "webm": case "3gp": case "mov":
                return "video/*";
            case "mp3": case "wav": case "ogg": case "flac": case "m4a": case "aac":
                return "audio/*";
            case "pdf":
                return "application/pdf";
            case "apk":
                return "application/vnd.android.package-archive";
            case "zip":
                return "application/zip";
            case "txt": case "md": case "log":
                return "text/plain";
            case "json":
                return "application/json";
            case "html": case "htm":
                return "text/html";
            default:
                return "application/octet-stream";
        }
    }

    /** Deletes a file or a whole folder tree. */
    public static boolean deleteRecursive(File target) {
        if (target == null || !target.exists()) return false;
        if (target.isDirectory()) {
            File[] children = target.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteRecursive(child);
                }
            }
        }
        return target.delete();
    }

    /** Copies a file or a folder tree. */
    public static boolean copyRecursive(File source, File target) throws IOException {
        if (source.isDirectory()) {
            if (!target.exists() && !target.mkdirs()) throw new IOException("mkdir " + target);
            File[] children = source.listFiles();
            if (children != null) {
                for (File child : children) {
                    if (!copyRecursive(child, new File(target, child.getName()))) return false;
                }
            }
            return true;
        }
        try (InputStream in = new FileInputStream(source);
             OutputStream out = new FileOutputStream(target)) {
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = in.read(buffer)) > 0) {
                out.write(buffer, 0, read);
            }
        }
        return true;
    }

    /** Total size in bytes. The scan stops after the given number of entries. */
    public static long sizeOf(File target, int budget) {
        if (target == null || !target.exists()) return 0;
        if (target.isFile()) return target.length();
        long total = 0;
        File[] children = target.listFiles();
        if (children == null) return 0;
        for (File child : children) {
            if (budget <= 0) break;
            budget--;
            total += child.isDirectory() ? sizeOf(child, budget) : child.length();
        }
        return total;
    }

    public static int childCount(File dir) {
        File[] children = dir.listFiles();
        return children == null ? 0 : children.length;
    }

    /** Finds a free name like "note (1).txt" inside the target folder. */
    public static File uniqueTarget(File dir, String name) {
        File candidate = new File(dir, name);
        if (!candidate.exists()) return candidate;
        String base = name;
        String ext = "";
        int dot = name.lastIndexOf('.');
        if (dot > 0) {
            base = name.substring(0, dot);
            ext = name.substring(dot);
        }
        for (int i = 1; i < 1000; i++) {
            candidate = new File(dir, base + " (" + i + ")" + ext);
            if (!candidate.exists()) return candidate;
        }
        return new File(dir, base + "-" + System.currentTimeMillis() + ext);
    }

    /** Validates a file name typed by the user. */
    public static boolean isValidName(String name) {
        return name != null && name.trim().length() > 0 && name.indexOf('/') < 0 && !name.equals(".") && !name.equals("..");
    }
}
