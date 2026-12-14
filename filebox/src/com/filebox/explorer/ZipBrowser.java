package com.filebox.explorer;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Reads a ZIP archive as a folder tree and extracts it. */
public final class ZipBrowser {

    private ZipBrowser() {
    }

    /** True when the name ends with .zip. */
    public static boolean isZipName(String name) {
        return name != null && name.toLowerCase(java.util.Locale.US).endsWith(".zip");
    }

    /** Rejects names that try to leave the archive root. */
    static boolean isUnsafe(String name) {
        if (name == null || name.isEmpty() || name.charAt(0) == '/') return true;
        String[] parts = name.split("/");
        for (String part : parts) {
            if (part.equals("..")) return true;
        }
        return false;
    }

    /** Lists the direct children of the prefix folder inside the archive. */
    public static List<Entry> list(File zip, String prefix) throws IOException {
        List<Entry> files = new ArrayList<>();
        Map<String, Entry> dirs = new LinkedHashMap<>();
        try (ZipFile archive = new ZipFile(zip)) {
            Enumeration<? extends ZipEntry> entries = archive.entries();
            while (entries.hasMoreElements()) {
                ZipEntry zipEntry = entries.nextElement();
                String full = zipEntry.getName();
                if (!full.startsWith(prefix) || isUnsafe(full)) continue;
                String rest = full.substring(prefix.length());
                if (rest.isEmpty()) continue;
                int slash = rest.indexOf('/');
                if (slash >= 0) {
                    String dirName = rest.substring(0, slash);
                    if (dirName.isEmpty()) continue;
                    String dirPath = prefix + dirName + "/";
                    if (!dirs.containsKey(dirPath)) {
                        dirs.put(dirPath, Entry.ofZip(dirPath, dirName, true, 0, zipEntry.getTime()));
                    }
                } else {
                    files.add(Entry.ofZip(full, rest, false, zipEntry.getSize(), zipEntry.getTime()));
                }
            }
        }
        List<Entry> all = new ArrayList<>(dirs.values());
        all.addAll(files);
        return all;
    }

    /** Extracts one folder tree, or one file, from the archive. Returns the file count. */
    public static int extract(File zip, String prefix, File destination) throws IOException {
        int count = 0;
        String base = destination.getCanonicalPath();
        try (ZipFile archive = new ZipFile(zip)) {
            Enumeration<? extends ZipEntry> entries = archive.entries();
            while (entries.hasMoreElements()) {
                ZipEntry zipEntry = entries.nextElement();
                String full = zipEntry.getName();
                if (!full.startsWith(prefix) || full.equals(prefix)) continue;
                String relative = full.substring(prefix.length());
                if (relative.isEmpty()) continue;

                File target = new File(destination, relative);
                String canonical = target.getCanonicalPath();
                if (!canonical.equals(base) && !canonical.startsWith(base + File.separator)) {
                    continue; // zip-slip: the entry would land outside the destination
                }
                if (zipEntry.isDirectory()) {
                    if (!target.isDirectory() && !target.mkdirs()) throw new IOException("mkdir " + target);
                    continue;
                }
                File parent = target.getParentFile();
                if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
                    throw new IOException("mkdir " + parent);
                }
                try (InputStream in = archive.getInputStream(zipEntry);
                     OutputStream out = new FileOutputStream(target)) {
                    byte[] buffer = new byte[64 * 1024];
                    int read;
                    while ((read = in.read(buffer)) > 0) {
                        out.write(buffer, 0, read);
                    }
                }
                count++;
            }
        }
        return count;
    }

    /** Extracts one entry to a folder and returns the written file. */
    public static File extractOne(File zip, String path, File destination) throws IOException {
        File target = new File(destination, new File(path).getName());
        target = FileOps.uniqueTarget(destination, target.getName());
        String base = destination.getCanonicalPath();
        if (!target.getCanonicalPath().startsWith(base + File.separator)) {
            throw new IOException("invalid target");
        }
        try (ZipFile archive = new ZipFile(zip)) {
            ZipEntry zipEntry = archive.getEntry(path);
            if (zipEntry == null) throw new IOException("missing entry " + path);
            try (InputStream in = archive.getInputStream(zipEntry);
                 OutputStream out = new FileOutputStream(target)) {
                byte[] buffer = new byte[64 * 1024];
                int read;
                while ((read = in.read(buffer)) > 0) {
                    out.write(buffer, 0, read);
                }
            }
        }
        return target;
    }
}
