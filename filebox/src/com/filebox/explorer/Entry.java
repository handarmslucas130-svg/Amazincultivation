package com.filebox.explorer;

import java.io.File;

/** One row in the list: a real file or folder, or an item inside a ZIP archive. */
public class Entry {

    public final File file;      // null when the item lives inside a ZIP
    public final String zipPath; // full path inside the ZIP, null for real files
    public final String name;
    public final boolean dir;
    public final long size;
    public final long modified;

    private Entry(File file, String zipPath, String name, boolean dir, long size, long modified) {
        this.file = file;
        this.zipPath = zipPath;
        this.name = name;
        this.dir = dir;
        this.size = size;
        this.modified = modified;
    }

    public static Entry ofFile(File file) {
        return new Entry(file, null, file.getName(), file.isDirectory(),
                file.isDirectory() ? 0 : file.length(), file.lastModified());
    }

    public static Entry ofZip(String zipPath, String name, boolean dir, long size, long modified) {
        return new Entry(null, zipPath, name, dir, size, modified);
    }

    public boolean inZip() {
        return zipPath != null;
    }
}
