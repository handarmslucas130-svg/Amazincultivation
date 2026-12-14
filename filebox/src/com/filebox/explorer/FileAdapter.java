package com.filebox.explorer;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Shows one row per entry with an icon or thumbnail, the name and a short detail line. */
public class FileAdapter extends BaseAdapter {

    private static final int THUMB_TARGET = 96;

    private static final LruCache<String, Bitmap> THUMBS;
    static {
        int maxKb = (int) (Runtime.getRuntime().maxMemory() / 1024 / 8);
        if (maxKb < 2048) maxKb = 2048;
        THUMBS = new LruCache<String, Bitmap>(maxKb) {
            @Override
            protected int sizeOf(String key, Bitmap value) {
                return value.getByteCount() / 1024;
            }
        };
    }

    private final LayoutInflater inflater;
    private final List<Entry> items = new ArrayList<>();
    private boolean gridMode = false;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService pool = Executors.newFixedThreadPool(2);

    public FileAdapter(Context context) {
        this.inflater = LayoutInflater.from(context);
    }

    public void setItems(List<Entry> entries) {
        items.clear();
        if (entries != null) items.addAll(entries);
        notifyDataSetChanged();
    }

    public void setGridMode(boolean grid) {
        gridMode = grid;
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return items.size();
    }

    @Override
    public Entry getItem(int position) {
        return items.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View row = convertView;
        if (row == null) {
            row = inflater.inflate(gridMode ? R.layout.item_grid : R.layout.item_file, parent, false);
        }
        Entry entry = items.get(position);
        ImageView icon = row.findViewById(R.id.imgIcon);
        TextView name = row.findViewById(R.id.txtName);
        TextView info = row.findViewById(R.id.txtInfo);

        name.setText(entry.name);
        if (entry.dir) {
            icon.setImageResource(R.drawable.ic_folder);
            String detail = entry.inZip() ? "pasta no ZIP" : FileOps.childCount(entry.file) + " item(s)";
            info.setText(detail + " · " + FileOps.date(entry.modified));
            icon.setTag(null);
        } else {
            String mime = FileOps.mimeOf(entry.name);
            if (mime.startsWith("image/") && entry.file != null && !entry.inZip()) {
                loadThumbnail(icon, entry.file.getAbsolutePath());
            } else {
                icon.setTag(null);
                icon.setImageResource(mime.startsWith("image/") ? R.drawable.ic_image
                        : ZipBrowser.isZipName(entry.name) ? R.drawable.ic_folder : R.drawable.ic_file);
            }
            info.setText(FileOps.humanSize(entry.size) + " · " + FileOps.date(entry.modified));
        }

        ImageView badge = row.findViewById(R.id.imgBadge);
        if (badge != null) {
            if (entry.dir && gridMode) {
                int b = badgeFor(entry.name);
                if (b != 0) {
                    badge.setImageResource(b);
                    badge.setVisibility(View.VISIBLE);
                } else {
                    badge.setVisibility(View.GONE);
                }
            } else {
                badge.setVisibility(View.GONE);
            }
        }
        return row;
    }

    private void loadThumbnail(final ImageView view, final String path) {
        view.setTag(path);
        view.setImageResource(R.drawable.ic_image);
        Bitmap cached = THUMBS.get(path);
        if (cached != null) {
            view.setImageBitmap(cached);
            return;
        }
        pool.execute(new Runnable() {
            @Override
            public void run() {
                final Bitmap bitmap = decode(path);
                if (bitmap != null) THUMBS.put(path, bitmap);
                main.post(new Runnable() {
                    @Override
                    public void run() {
                        if (path.equals(view.getTag())) {
                            if (bitmap != null) view.setImageBitmap(bitmap);
                            else view.setImageResource(R.drawable.ic_image);
                        }
                    }
                });
            }
        });
    }

    private static int badgeFor(String name) {
        String n = name.toLowerCase();
        if (n.equals("dcim") || n.contains("camera")) return R.drawable.ic_cat_image;
        if (n.equals("download") || n.contains("download")) return R.drawable.ic_download;
        if (n.equals("android")) return R.drawable.ic_cat_apk;
        if (n.equals("documents") || n.contains("doc")) return R.drawable.ic_cat_document;
        if (n.equals("movies") || n.contains("video")) return R.drawable.ic_cat_video;
        if (n.equals("music") || n.contains("audio")) return R.drawable.ic_cat_audio;
        if (n.equals("pictures") || n.contains("image") || n.contains("photo")) return R.drawable.ic_cat_image;
        if (n.equals("ringtones") || n.contains("notif")) return R.drawable.ic_cat_favorite;
        if (n.equals("miui")) return R.drawable.ic_download;
        return 0;
    }

    private static Bitmap decode(String path) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
            int scale = 1;
            while (bounds.outWidth / scale > THUMB_TARGET || bounds.outHeight / scale > THUMB_TARGET) {
                scale *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = scale;
            return BitmapFactory.decodeFile(path, opts);
        } catch (Exception e) {
            return null;
        }
    }
}
