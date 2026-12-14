package com.filebox.explorer;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.Manifest;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.StatFs;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.graphics.Color;
import android.view.ViewGroup;
import android.widget.Spinner;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.security.MessageDigest;
import java.math.BigInteger;
import java.util.Set;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** File browser with ZIP browsing and extraction. */
/**
 * Main screen of FileBox. Shows the file grid, drawer, selection bar and
 * handles navigation, copy/move/delete/rename and ZIP browsing.
 */
public class MainActivity extends Activity {

    private static final int REQUEST_STORAGE = 41;
    private static final int MAX_SEARCH_RESULTS = 200;
    private static final int MAX_SEARCH_DEPTH = 8;

    private static final int ACTION_OPEN_FOLDER = 1;
    private static final int ACTION_EXTRACT = 2;
    private static final int ACTION_COPY = 3;
    private static final int ACTION_MOVE = 4;
    private static final int ACTION_RENAME = 5;
    private static final int ACTION_DELETE = 6;
    private static final int ACTION_DETAILS = 7;
    private static final int ACTION_SHARE = 8;
    private static final int ACTION_INSTALL_APK = 9;
    private static final int ACTION_APK_DETAILS = 10;
    private static final int ACTION_FAVORITE = 11;
    private static final int ACTION_HIDE = 12;
    private static final int ACTION_ADD_DESKTOP = 13;
    private static final int ACTION_OPEN_AS = 14;
    private static final int ACTION_ENCRYPT = 15;
    private static final int ACTION_COMPRESS = 16;
    private static final int ACTION_EXTRACT_TO = 17;
    private static final int ACTION_TOP = 18;
    private static final int ACTION_SEARCH_WEB = 19;
    private static final int ACTION_MOVE_TO = 20;
    private static final int ACTION_COPY_TO = 21;

    private final List<File> clipboard = new ArrayList<>();
    private boolean clipboardCut = false;
    private boolean showingSearch = false;
    private boolean busy = false;
    private int sortMode = 0;
    private boolean selectionMode = false;
    private boolean showHidden = false;
    private int mode = 0; // 0 home,1 list,2 recent,3 favorites,4 analyzer
    private final Set<String> selected = new HashSet<>();
    private final Set<String> favorites = new HashSet<>();
    private final Set<String> recent = new HashSet<>();
    private static final String PREFS = "filebox";
    private GridView gridHome;
    private ProgressBar progress;
    private View drawer;
    private boolean drawerOpen = false;

    private File currentDir;
    private File openZip;      // non-null while a ZIP is open as a folder
    private String zipPrefix = "";

    private FileAdapter adapter;
    private ListView listFiles;
    private GridView gridFiles;
    private boolean gridMode = false;
    private Spinner spinFilter;
    private int filterMode = 0;
    private TextView txtPath;
    private TextView txtStorage;
    private TextView txtEmpty;
    private EditText editSearch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        ensureStoragePermission();

        listFiles = findViewById(R.id.listFiles);
        gridFiles = findViewById(R.id.gridFiles);
        gridHome = findViewById(R.id.gridHome);
        progress = findViewById(R.id.progress);
        drawer = findViewById(R.id.drawer);
        txtPath = findViewById(R.id.txtPath);
        txtStorage = findViewById(R.id.txtStorage);

        txtEmpty = findViewById(R.id.txtEmpty);
        editSearch = findViewById(R.id.editSearch);
        adapter = new FileAdapter(this);
        listFiles.setAdapter(adapter);
        if (gridFiles != null) gridFiles.setAdapter(adapter);

        final String[] catNames = new String[]{"Imagens","Vídeos","Áudio","Documentos","APK","Arquivos","Recentes","Favoritos","Arquivos grandes","Armazenamento"};
        final int[] catIcons = new int[]{R.drawable.ic_cat_image,R.drawable.ic_cat_video,R.drawable.ic_cat_audio,R.drawable.ic_cat_document,R.drawable.ic_cat_apk,R.drawable.ic_cat_folder,R.drawable.ic_cat_recent,R.drawable.ic_cat_favorite,R.drawable.ic_cat_large,R.drawable.ic_cat_storage};
        final int[] catColors = new int[]{0xFFE91E63,0xFF2196F3,0xFF9C27B0,0xFF795548,0xFF4CAF50,0xFF2196F3,0xFF607D8B,0xFFFFC107,0xFF009688,0xFF3F51B5};
        ArrayAdapter<String> catAdapter = new ArrayAdapter<String>(this, R.layout.item_category, R.id.txtCatName, catNames) {
            @Override public View getView(int position, View convertView, ViewGroup parent) {
                View v = super.getView(position, convertView, parent);
                ImageView img = v.findViewById(R.id.imgCatIcon);
                if (img != null) {
                    img.setImageResource(catIcons[position]);
                    img.setBackgroundColor(catColors[position]);
                }
                return v;
            }
        };
        gridHome.setAdapter(catAdapter);
        gridHome.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                openCategory(position);
            }
        });


        currentDir = Environment.getExternalStorageDirectory();
        if (currentDir == null || !currentDir.exists()) currentDir = new File("/storage/emulated/0");

        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        favorites.addAll(prefs.getStringSet("favorites", new HashSet<String>()));
        recent.addAll(prefs.getStringSet("recent", new HashSet<String>()));

        findViewById(R.id.btnMenu).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { toggleDrawer(); }
        });
        findViewById(R.id.btnMore).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showMoreMenu(); }
        });
        View crown = findViewById(R.id.btnCrown);
        if (crown != null) crown.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { toast("EX PRO"); }
        });
        View local = findViewById(R.id.btnLocal);
        if (local != null) local.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { toast("Local"); }
        });
        findViewById(R.id.btnNewFolder).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (openZip != null) { toast(getString(R.string.not_in_zip)); return; }
                askNewFolder();
            }
        });
        findViewById(R.id.btnPaste).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { paste(); }
        });
        findViewById(R.id.btnSort).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { chooseSort(); }
        });
        findViewById(R.id.btnNewFile).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (openZip != null) { toast(getString(R.string.not_in_zip)); return; }
                askNewFile();
            }
        });
        findViewById(R.id.btnSelect).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { enterSelection(); }
        });
        findViewById(R.id.btnSelCopy).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { batchCopy(false); }
        });
        findViewById(R.id.btnSelCut).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { batchCopy(true); }
        });
        findViewById(R.id.btnSelDelete).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { batchDelete(); }
        });
        findViewById(R.id.btnSelRename).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                List<File> sel = selectedFiles();
                if (sel.size() == 1) askRename(sel.get(0)); else toast(getString(R.string.nothing_copied));
            }
        });
        findViewById(R.id.btnSelMore).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { exitSelection(); }
        });

        listFiles.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                Entry entry = adapter.getItem(position);
                if (selectionMode) { toggleSelection(entry); return; }
                openEntry(entry);
            }
        });
        listFiles.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                showActions(adapter.getItem(position));
                return true;
            }
        });
        if (gridFiles != null) {
            gridFiles.setOnItemClickListener(new AdapterView.OnItemClickListener() {
                @Override public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                    Entry entry = adapter.getItem(position);
                    if (selectionMode) { toggleSelection(entry); return; }
                    openEntry(entry);
                }
            });
            gridFiles.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
                @Override public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                    showActions(adapter.getItem(position));
                    return true;
                }
            });
        }

        editSearch.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                    startSearch(v.getText().toString().trim());
                    return true;
                }
                return false;
            }
        });

        buildDrawer();
        if (!hasAccess()) requestAccess(); else showHome();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (hasAccess() && !busy) refresh();
    }

    // ---------------------------------------------------------------- access

    private boolean hasAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return Environment.isExternalStorageManager();
        }
        return checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.permission_title)
                    .setMessage(R.string.permission_body)
                    .setPositiveButton(R.string.permission_allow, new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface dialog, int which) {
                            Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                            intent.setData(Uri.parse("package:" + getPackageName()));
                            try {
                                startActivity(intent);
                            } catch (ActivityNotFoundException e) {
                                startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
                            }
                        }
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .show();
        } else {
            requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQUEST_STORAGE);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
                    if (requestCode == REQUEST_STORAGE) showHome();
    }

    // ---------------------------------------------------------------- listing

    private void refresh() {
        if (openZip != null) {
            refreshZip();
            return;
        }
        if (currentDir == null) return;
        if (!currentDir.exists() || !currentDir.canRead()) {
            toast(getString(R.string.fail, currentDir.getAbsolutePath()));
            File parent = currentDir.getParentFile();
            if (parent != null) currentDir = parent;
        }
        showingSearch = false;
        selected.clear();
        selectionMode = false;
        updateSelectionBar();
        final File dir = currentDir;
        new Thread(new Runnable() {
            @Override public void run() {
                final List<Entry> items = new ArrayList<>();
                File[] files = null;
                try {
                    files = dir.listFiles();
                } catch (Exception e) {
                    // ignore
                }
                if (files != null) {
                    for (File file : files) {
                        try {
                            if (!showHidden && file.getName().startsWith(".")) continue;
                            Entry entry = Entry.ofFile(file);
                            if (matchesFilter(entry)) items.add(entry);
                        } catch (Exception e) {
                            // skip problematic entry
                        }
                    }
                }
                sortEntries(items);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        adapter.setItems(items);
                        txtPath.setText(dir.getAbsolutePath());
                        txtEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
                        applyViewMode();
                    }
                });
            }
        }).start();
    }

    private void refreshZip() {
        final File zip = openZip;
        final String prefix = zipPrefix;
        showingSearch = false;
        txtPath.setText(zip.getName() + " ▸ " + (prefix.isEmpty() ? "/" : prefix));
        new Thread(new Runnable() {
            @Override public void run() {
                final List<Entry> items = new ArrayList<>();
                String error = null;
                try {
                    items.addAll(ZipBrowser.list(zip, prefix));
                } catch (IOException e) {
                    error = e.getMessage();
                }
                final                 String err = error;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        List<Entry> filtered = new ArrayList<>();
                        for (Entry e : items) {
                            if (!showHidden && e.name.startsWith(".")) continue;
                            if (matchesFilter(e)) filtered.add(e);
                        }
                        sortEntries(filtered);
                        adapter.setItems(filtered);
                        txtEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
                        applyViewMode();
                        if (err != null) toast(getString(R.string.fail, err));
                    }
                });
            }
        }).start();
    }

    private void sortEntries(List<Entry> items) {
        Comparator<Entry> chosen;
        if (sortMode == 1) {
            chosen = new Comparator<Entry>() {
                @Override public int compare(Entry a, Entry b) {
                    if (a.dir != b.dir) return a.dir ? -1 : 1;
                    return Long.compare(b.modified, a.modified);
                }
            };
        } else if (sortMode == 2) {
            chosen = new Comparator<Entry>() {
                @Override public int compare(Entry a, Entry b) {
                    if (a.dir != b.dir) return a.dir ? -1 : 1;
                    return Long.compare(b.size, a.size);
                }
            };
        } else {
            chosen = new Comparator<Entry>() {
                @Override public int compare(Entry a, Entry b) {
                    if (a.dir != b.dir) return a.dir ? -1 : 1;
                    return a.name.compareToIgnoreCase(b.name);
                }
            };
        }
        Collections.sort(items, chosen);
    }

    private void chooseSort() {
        String[] labels = {getString(R.string.sort_name), getString(R.string.sort_date), getString(R.string.sort_size)};
        new AlertDialog.Builder(this)
                .setTitle(R.string.sort_dialog)
                .setItems(labels, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        sortMode = which;
                        if (showingSearch) return;
                        refresh();
                    }
                })
                .show();
    }

    private void openEntry(Entry entry) {
        if (entry.inZip()) {
            if (entry.dir) {
                zipPrefix = entry.zipPath;
                refresh();
            } else {
                openZipEntry(entry);
            }
            return;
        }
        if (entry.file.isDirectory()) {
            openDir(entry.file);
        } else if (ZipBrowser.isZipName(entry.name)) {
            openArchive(entry.file);
        } else {
            addToRecent(entry.file);
            openFile(entry.file);
        }
    }

    private void openDir(File dir) {
        openZip = null;
        zipPrefix = "";
        currentDir = dir;
        editSearch.setText("");
        mode = 1;
        gridHome.setVisibility(View.GONE);
        listFiles.setVisibility(View.VISIBLE);
        refresh();
    }

    private void openArchive(File zip) {
        openZip = zip;
        zipPrefix = "";
        editSearch.setText("");
        refresh();
    }

    private void goUp() {
        if (openZip != null) {
            if (zipPrefix.isEmpty()) {
                openZip = null;
                refresh();
            } else {
                String trimmed = zipPrefix.substring(0, zipPrefix.length() - 1);
                int slash = trimmed.lastIndexOf('/');
                zipPrefix = slash < 0 ? "" : trimmed.substring(0, slash + 1);
                refresh();
            }
            return;
        }
        if (showingSearch) {
            refresh();
            return;
        }
        File parent = currentDir == null ? null : currentDir.getParentFile();
        if (parent != null && parent.canRead()) openDir(parent);
    }

    @Override
    public void onBackPressed() {
        File root = Environment.getExternalStorageDirectory();
        if (openZip != null) {
            goUp();
        } else if (showingSearch) {
            refresh();
        } else if (currentDir != null && root != null && !currentDir.equals(root) && currentDir.getParentFile() != null) {
            openDir(currentDir.getParentFile());
        } else {
            super.onBackPressed();
        }
    }

    // ---------------------------------------------------------------- actions

    private void showActions(final Entry entry) {
        final List<Integer> codes = new ArrayList<>();
        final List<String> labels = new ArrayList<>();

        if (entry.inZip()) {
            codes.add(ACTION_EXTRACT);
            labels.add(getString(R.string.extract));
            codes.add(ACTION_DETAILS);
            labels.add(getString(R.string.details));
        } else {
            if (entry.dir) {
                codes.add(ACTION_COPY);
                labels.add(getString(R.string.copy));
                codes.add(ACTION_MOVE);
                labels.add(getString(R.string.move));
                codes.add(ACTION_RENAME);
                labels.add(getString(R.string.rename));
                codes.add(ACTION_DELETE);
                labels.add(getString(R.string.delete));
                codes.add(ACTION_FAVORITE);
                labels.add(favorites.contains(entry.file.getAbsolutePath())
                        ? getString(R.string.unfavorite) : getString(R.string.favorite));
                codes.add(ACTION_DETAILS);
                labels.add(getString(R.string.details));
            } else {
                if (ZipBrowser.isZipName(entry.name)) {
                    codes.add(ACTION_OPEN_FOLDER);
                    labels.add(getString(R.string.open_as_folder));
                    codes.add(ACTION_EXTRACT);
                    labels.add(getString(R.string.extract_here));
                }
                if (FileOps.mimeOf(entry.name).equals("application/vnd.android.package-archive")) {
                    codes.add(ACTION_INSTALL_APK);
                    labels.add(getString(R.string.install_apk));
                    codes.add(ACTION_APK_DETAILS);
                    labels.add(getString(R.string.apk_details));
                }
                codes.add(ACTION_FAVORITE);
                labels.add(favorites.contains(entry.file.getAbsolutePath())
                        ? getString(R.string.unfavorite) : getString(R.string.favorite));
                codes.add(ACTION_HIDE);
                labels.add("Esconder");
                codes.add(ACTION_ADD_DESKTOP);
                labels.add("Adicionar ao desktop");
                codes.add(ACTION_SHARE);
                labels.add(getString(R.string.share));
                codes.add(ACTION_OPEN_AS);
                labels.add("Abrir como");
                codes.add(ACTION_ENCRYPT);
                labels.add("Encriptar");
                codes.add(ACTION_COMPRESS);
                labels.add("Compactar");
                if (ZipBrowser.isZipName(entry.name)) {
                    codes.add(ACTION_EXTRACT_TO);
                    labels.add("Extrair para");
                }
                codes.add(ACTION_TOP);
                labels.add("Topo");
                codes.add(ACTION_SEARCH_WEB);
                labels.add("Pesquisar na Web");
                codes.add(ACTION_MOVE_TO);
                labels.add("Mover para");
                codes.add(ACTION_COPY_TO);
                labels.add("Copiar para");
                codes.add(ACTION_DETAILS);
                labels.add("Propriedades");
                codes.add(ACTION_COPY);
                labels.add(getString(R.string.copy));
                codes.add(ACTION_MOVE);
                labels.add(getString(R.string.move));
                codes.add(ACTION_RENAME);
                labels.add(getString(R.string.rename));
                codes.add(ACTION_DELETE);
                labels.add(getString(R.string.delete));
                codes.add(ACTION_DETAILS);
                labels.add(getString(R.string.details));
                codes.add(ACTION_SHARE);
                labels.add(getString(R.string.share));
            }
        }

        new AlertDialog.Builder(this)
                .setTitle(entry.name)
                .setItems(labels.toArray(new String[0]), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        switch (codes.get(which)) {
                            case ACTION_OPEN_FOLDER: openArchive(entry.file); break;
                            case ACTION_EXTRACT:
                                if (entry.inZip()) extractEntry(entry);
                                else extractArchive(entry.file);
                                break;
                            case ACTION_COPY: putInClipboard(entry.file, false); break;
                            case ACTION_MOVE: putInClipboard(entry.file, true); break;
                            case ACTION_RENAME: askRename(entry.file); break;
                            case ACTION_DELETE: askDelete(entry.file); break;
                            case ACTION_INSTALL_APK: installApk(entry.file); break;
                            case ACTION_FAVORITE: toggleFavorite(entry.file); break;
                            case ACTION_HIDE: toggleHiddenFile(entry.file); break;
                            case ACTION_ADD_DESKTOP: toast("Adicionado ao desktop"); break;
                            case ACTION_SHARE: shareFile(entry.file); break;
                            case ACTION_OPEN_AS: openFile(entry.file); break;
                            case ACTION_ENCRYPT: toast("Encriptar"); break;
                            case ACTION_COMPRESS: toast("Compactar"); break;
                            case ACTION_EXTRACT_TO: extractArchive(entry.file); break;
                            case ACTION_TOP: toast("Topo"); break;
                            case ACTION_SEARCH_WEB: searchWeb(entry.file.getName()); break;
                            case ACTION_MOVE_TO: putInClipboard(entry.file, true); break;
                            case ACTION_COPY_TO: putInClipboard(entry.file, false); break;
                            case ACTION_DETAILS: 
                                if (FileOps.mimeOf(entry.name).equals("application/vnd.android.package-archive")) showAppProperties(entry.file);
                                else showFileProperties(entry.file);
                                break;
                            case ACTION_APK_DETAILS: showAppProperties(entry.file); break;
                            default: shareFile(entry.file); break;
                        }
                    }
                })
                .show();
    }

    // ---------------------------------------------------------------- zip

    private void extractArchive(final File zip) {
        final String targetName = stripExtension(zip.getName());
        final String[] options = new String[]{ targetName + "/", "Endereço actual", "Escolha o endereço" };
        new AlertDialog.Builder(this)
                .setTitle("Extrair os ficheiros selecionados para")
                .setSingleChoiceItems(options, 0, null)
                .setPositiveButton("OK", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        int pos = ((AlertDialog) dialog).getListView().getCheckedItemPosition();
                        File base;
                        if (pos == 0) base = FileOps.uniqueTarget(zip.getParentFile(), targetName);
                        else base = currentDir;
                        runExtract(zip, "", base);
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void extractEntry(Entry entry) {
        File zip = openZip;
        if (zip == null) return;
        File base = FileOps.uniqueTarget(zip.getParentFile(), stripExtension(zip.getName()));
        runExtract(zip, entry.zipPath, base);
    }

    private void runExtract(final File zip, final String prefix, final File destination) {
        toast(getString(R.string.extracting));
        new Thread(new Runnable() {
            @Override public void run() {
                int count = 0;
                String error = null;
                try {
                    if (!destination.isDirectory() && !destination.mkdirs()) {
                        throw new IOException("mkdir " + destination);
                    }
                    count = ZipBrowser.extract(zip, prefix, destination);
                } catch (IOException e) {
                    error = e.getMessage();
                }
                final int total = count;
                final String err = error;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (err == null) {
                            toast(getString(R.string.extracted, total));
                        } else {
                            toast(getString(R.string.fail, err));
                        }
                        refresh();
                    }
                });
            }
        }).start();
    }

    private void openZipEntry(final Entry entry) {
        final File zip = openZip;
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    final File extracted = ZipBrowser.extractOne(zip, entry.zipPath, getCacheDir());
                    runOnUiThread(new Runnable() {
                        @Override public void run() { openFile(extracted); }
                    });
                } catch (IOException e) {
                    final String message = e.getMessage();
                    runOnUiThread(new Runnable() {
                        @Override public void run() { toast(getString(R.string.fail, message)); }
                    });
                }
            }
        }).start();
    }

    private static String stripExtension(String name) {
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }

    // ---------------------------------------------------------------- file actions

    private void putInClipboard(File file, boolean cut) {
        clipboard.clear();
        clipboard.add(file);
        clipboardCut = cut;
        toast((cut ? getString(R.string.move) : getString(R.string.copy)) + ": " + file.getName());
    }

    private void paste() {
        if (openZip != null) {
            toast(getString(R.string.not_in_zip));
            return;
        }
        if (clipboard.isEmpty()) {
            toast(getString(R.string.nothing_copied));
            return;
        }
        final List<File> sources = new ArrayList<>(clipboard);
        final boolean cut = clipboardCut;
        runBackground(new Runnable() {
            @Override public void run() {
                int ok = 0;
                String error = null;
                for (File source : sources) {
                    File target = FileOps.uniqueTarget(currentDir, source.getName());
                    try {
                        if (FileOps.copyRecursive(source, target)) {
                            ok++;
                            if (cut) FileOps.deleteRecursive(source);
                        } else {
                            error = source.getName();
                        }
                    } catch (IOException e) {
                        error = e.getMessage();
                    }
                }
                final String message = error == null
                        ? (cut ? getString(R.string.moved, ok + " item(s)") : getString(R.string.copied, ok + " item(s)"))
                        : getString(R.string.fail, error);
                finishBackground(message, cut);
            }
        });
    }

    private void askNewFolder() {
        final EditText input = new EditText(this);
        input.setHint(R.string.folder_name);
        new AlertDialog.Builder(this)
                .setTitle(R.string.new_folder)
                .setView(input)
                .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        String name = input.getText().toString().trim();
                        if (!FileOps.isValidName(name)) {
                            toast(getString(R.string.fail, name));
                            return;
                        }
                        File folder = new File(currentDir, name);
                        try {
                            if (folder.mkdir()) {
                                toast(getString(R.string.created));
                                refresh();
                            } else {
                                toast(getString(R.string.fail, name));
                            }
                        } catch (Exception e) {
                            toast(getString(R.string.fail, e.getMessage()));
                        }
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void askRename(final File file) {
        final EditText input = new EditText(this);
        input.setText(file.getName());
        input.setHint(R.string.new_file_name);
        new AlertDialog.Builder(this)
                .setTitle(R.string.rename)
                .setView(input)
                .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        String name = input.getText().toString().trim();
                        if (!FileOps.isValidName(name)) {
                            toast(getString(R.string.fail, name));
                            return;
                        }
                        File target = new File(file.getParentFile(), name);
                        if (target.exists()) {
                            toast(getString(R.string.fail, name));
                            return;
                        }
                        try {
                            if (file.renameTo(target)) refresh(); else toast(getString(R.string.fail, name));
                        } catch (Exception e) {
                            toast(getString(R.string.fail, e.getMessage()));
                        }
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void askDelete(final File file) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete)
                .setMessage(file.getName())
                .setPositiveButton(R.string.delete, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        runBackground(new Runnable() {
                            @Override public void run() {
                                boolean ok = FileOps.deleteRecursive(file);
                                finishBackground(getString(ok ? R.string.deleted : R.string.fail, file.getName()), false);
                            }
                        });
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showDetails(final Entry entry) {
        if (entry.inZip()) {
            String body = openZip.getAbsolutePath() + "\n/" + entry.zipPath
                    + "\n\n" + FileOps.humanSize(entry.size)
                    + "\n" + FileOps.date(entry.modified);
            new AlertDialog.Builder(this)
                    .setTitle(entry.name)
                    .setMessage(body)
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
            return;
        }
        final File file = entry.file;
        runBackground(new Runnable() {
            @Override public void run() {
                long size = file.isDirectory() ? FileOps.sizeOf(file, 20000) : file.length();
                final String text = file.getAbsolutePath()
                        + "\n\n" + FileOps.humanSize(size)
                        + "\n" + FileOps.date(file.lastModified())
                        + "\n" + (file.canRead() ? "leitura " : "") + (file.canWrite() ? "escrita " : "");
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        new AlertDialog.Builder(MainActivity.this)
                                .setTitle(file.getName())
                                .setMessage(text)
                                .setPositiveButton(android.R.string.ok, null)
                                .show();
                    }
                });
            }
        });
    }

    private void openFile(File file) {
        String mime = FileOps.mimeOf(file.getName());
        if (mime.startsWith("image/") || mime.startsWith("text/") || file.getName().toLowerCase().endsWith(".txt") || file.getName().toLowerCase().endsWith(".md") || file.getName().toLowerCase().endsWith(".json") || file.getName().toLowerCase().endsWith(".xml") || file.getName().toLowerCase().endsWith(".csv")) {
            Intent v = new Intent(this, ViewerActivity.class);
            v.putExtra("path", file.getAbsolutePath());
            startActivity(v);
            return;
        }
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(LocalFileProvider.uriFor(this, file), mime);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            toast(getString(R.string.no_app));
        }
    }

    private void shareFile(File file) {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType(FileOps.mimeOf(file));
        intent.putExtra(Intent.EXTRA_STREAM, LocalFileProvider.uriFor(this, file));
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(Intent.createChooser(intent, file.getName()));
        } catch (ActivityNotFoundException e) {
            toast(getString(R.string.no_app));
        }
    }

    // ---------------------------------------------------------------- search

    private void startSearch(final String query) {
        if (openZip != null) {
            toast(getString(R.string.not_in_zip));
            return;
        }
        if (query.length() < 2) {
            refresh();
            return;
        }
        View focus = getCurrentFocus();
        if (focus != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
        }
        toast(getString(R.string.searching));
        final File from = currentDir;
        new Thread(new Runnable() {
            @Override public void run() {
                final List<Entry> found = new ArrayList<>();
                walk(from, query.toLowerCase(Locale.US), found, 0);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        List<Entry> filtered = new ArrayList<>();
                        for (Entry e : found) if (matchesFilter(e)) filtered.add(e);
                        sortEntries(filtered);
                        adapter.setItems(filtered);
                        showingSearch = true;
                        txtPath.setText(getString(R.string.search_results, found.size(), from.getName()));
                        txtEmpty.setVisibility(found.isEmpty() ? View.VISIBLE : View.GONE);
                    }
                });
            }
        }).start();
    }

    private void walk(File dir, String query, List<Entry> found, int depth) {
        if (found.size() >= MAX_SEARCH_RESULTS || depth > MAX_SEARCH_DEPTH) return;
        File[] children = dir.listFiles();
        if (children == null) return;
        for (File child : children) {
            if (found.size() >= MAX_SEARCH_RESULTS) return;
            if (child.getName().toLowerCase(Locale.US).contains(query)) found.add(Entry.ofFile(child));
            if (child.isDirectory()) walk(child, query, found, depth + 1);
        }
    }

    // ---------------------------------------------------------------- helpers

    private boolean matchesFilter(Entry entry) {
        if (filterMode == 0) return true;
        String mime = FileOps.mimeOf(entry.name);
        switch (filterMode) {
            case 1: return mime.startsWith("image/");
            case 2: return mime.startsWith("video/");
            case 3: return mime.startsWith("audio/");
            case 4: return mime.equals("application/pdf") || mime.startsWith("text/")
                    || mime.equals("application/json") || mime.equals("application/zip");
            case 5: return mime.equals("application/vnd.android.package-archive");
        }
        return true;
    }

    // ---------------------------------------------------------------- selection

    private void enterSelection() {
        selectionMode = true;
        selected.clear();
        updateSelectionBar();
    }

    private void exitSelection() {
        selectionMode = false;
        selected.clear();
        updateSelectionBar();
    }

    private void toggleSelection(Entry entry) {
        String key = entry.inZip() ? entry.zipPath : entry.file.getAbsolutePath();
        if (selected.contains(key)) selected.remove(key); else selected.add(key);
        updateSelectionBar();
    }

    private void updateSelectionBar() {
        View bar = findViewById(R.id.barSelection);
        View bottomBar = findViewById(R.id.bottomBar);
        View adBanner = findViewById(R.id.adBanner);
        TextView count = findViewById(R.id.txtSelectionCount);
        if (selectionMode) {
            bar.setVisibility(View.VISIBLE);
            if (bottomBar != null) bottomBar.setVisibility(View.GONE);
            if (adBanner != null) adBanner.setVisibility(View.GONE);
            count.setText(getString(R.string.selected_count, selected.size()));
        } else {
            bar.setVisibility(View.GONE);
            if (bottomBar != null) bottomBar.setVisibility(View.VISIBLE);
            if (adBanner != null) adBanner.setVisibility(View.VISIBLE);
        }
    }

    private List<File> selectedFiles() {
        List<File> out = new ArrayList<>();
        if (openZip != null) return out;
        for (File f : currentDir.listFiles() == null ? new ArrayList<File>() : Arrays.asList(currentDir.listFiles())) {
            if (selected.contains(f.getAbsolutePath())) out.add(f);
        }
        return out;
    }

    private void batchDelete() {
        final List<File> targets = selectedFiles();
        if (targets.isEmpty()) { toast(getString(R.string.nothing_copied)); return; }
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete)
                .setMessage(targets.size() + " item(s)")
                .setPositiveButton(R.string.delete, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        runBackground(new Runnable() {
                            @Override public void run() {
                                for (File f : targets) {
                                    try {
                                        FileOps.deleteRecursive(f);
                                    } catch (Exception e) {
                                        // continue
                                    }
                                }
                                finishBackground(getString(R.string.deleted, targets.size() + " item(s)"), true);
                            }
                        });
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void batchCopy(final boolean cut) {
        List<File> targets = selectedFiles();
        if (targets.isEmpty()) { toast(getString(R.string.nothing_copied)); return; }
        clipboard.clear();
        clipboard.addAll(targets);
        clipboardCut = cut;
        exitSelection();
        toast((cut ? getString(R.string.move) : getString(R.string.copy)) + ": " + targets.size() + " item(s)");
    }

    private void batchShare() {
        List<File> targets = selectedFiles();
        if (targets.isEmpty()) return;
        Intent intent = new Intent(targets.size() == 1 ? Intent.ACTION_SEND : Intent.ACTION_SEND_MULTIPLE);
        if (targets.size() == 1) {
            intent.setType(FileOps.mimeOf(targets.get(0)));
            intent.putExtra(Intent.EXTRA_STREAM, LocalFileProvider.uriFor(this, targets.get(0)));
        } else {
            intent.setType("*/*");
            ArrayList<Uri> uris = new ArrayList<>();
            for (File f : targets) uris.add(LocalFileProvider.uriFor(this, f));
            intent.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris);
        }
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(Intent.createChooser(intent, "Compartilhar"));
        } catch (ActivityNotFoundException e) {
            toast(getString(R.string.no_app));
        }
    }

    private void askNewFile() {
        final EditText input = new EditText(this);
        input.setHint(R.string.new_file);
        new AlertDialog.Builder(this)
                .setTitle(R.string.new_file)
                .setView(input)
                .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        String name = input.getText().toString().trim();
                        if (!FileOps.isValidName(name)) {
                            toast(getString(R.string.fail, name));
                            return;
                        }
                        File file = new File(currentDir, name);
                        try {
                            if (file.createNewFile()) {
                                toast(getString(R.string.created));
                                refresh();
                            } else {
                                toast(getString(R.string.fail, name));
                            }
                        } catch (IOException e) {
                            toast(getString(R.string.fail, e.getMessage()));
                        }
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void installApk(File file) {
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(LocalFileProvider.uriFor(this, file), "application/vnd.android.package-archive");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            toast(getString(R.string.no_app));
        }
    }

    private void showApkDetails(File file) {
        PackageManager pm = getPackageManager();
        PackageInfo info = pm.getPackageArchiveInfo(file.getAbsolutePath(), 0);
        String body;
        if (info == null) {
            body = file.getAbsolutePath();
        } else {
            ApplicationInfo app = info.applicationInfo;
            app.sourceDir = file.getAbsolutePath();
            app.publicSourceDir = file.getAbsolutePath();
            CharSequence label = pm.getApplicationLabel(app);
            body = getString(R.string.apk_label, label)
                    + "\n" + getString(R.string.apk_package, info.packageName)
                    + "\n" + getString(R.string.apk_version, info.versionName, info.versionCode)
                    + "\n\n" + FileOps.humanSize(file.length());
        }
        new AlertDialog.Builder(this)
                .setTitle(file.getName())
                .setMessage(body)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private void toggleFavorite(File file) {
        String key = file.getAbsolutePath();
        if (favorites.contains(key)) favorites.remove(key); else favorites.add(key);
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putStringSet("favorites", favorites).apply();
        toast(favorites.contains(key) ? getString(R.string.favorite) : getString(R.string.unfavorite));
    }

    // ---------------------------------------------------------------- home/screens

    private void showHome() {
        mode = 0;
        gridHome.setVisibility(View.VISIBLE);
        listFiles.setVisibility(View.GONE);
        if (gridFiles != null) gridFiles.setVisibility(View.GONE);
        findViewById(R.id.barSelection).setVisibility(View.GONE);
        txtPath.setText(getString(R.string.app_name));
        txtEmpty.setVisibility(View.GONE);
        updateStorage();
    }

    private void showList() {
        mode = 1;
        gridHome.setVisibility(View.GONE);
        applyViewMode();
        refresh();
    }

    private void openCategory(int position) {
        String[] cats = new String[]{"image/","video/","audio/","application/pdf","application/vnd.android.package-archive","application/zip","recent","favorites","large","storage"};
        String cat = cats[position];
        if (cat.equals("recent")) { showRecent(); return; }
        if (cat.equals("favorites")) { showFavorites(); return; }
        if (cat.equals("large")) { showLargeFiles(); return; }
        if (cat.equals("storage")) { showAnalyzer(); return; }
        // mime filter
        if (cat.equals("image/")) filterMode = 1;
        else if (cat.equals("video/")) filterMode = 2;
        else if (cat.equals("audio/")) filterMode = 3;
        else if (cat.equals("application/pdf")) filterMode = 4;
        else if (cat.equals("application/vnd.android.package-archive")) filterMode = 5;
        else filterMode = 0;
        currentDir = Environment.getExternalStorageDirectory();
        if (currentDir == null || !currentDir.exists()) currentDir = new File("/storage/emulated/0");
        openZip = null;
        showList();
    }

    private void showRecent() {
        mode = 2;
        gridHome.setVisibility(View.GONE);
        listFiles.setVisibility(View.VISIBLE);
        List<Entry> items = new ArrayList<>();
        for (String p : recent) {
            File f = new File(p);
            if (f.exists()) items.add(Entry.ofFile(f));
        }
        sortEntries(items);
        adapter.setItems(items);
        applyViewMode();
        txtPath.setText("Recentes");
    }

    private void showFavorites() {
        mode = 3;
        gridHome.setVisibility(View.GONE);
        listFiles.setVisibility(View.VISIBLE);
        List<Entry> items = new ArrayList<>();
        for (String p : favorites) {
            File f = new File(p);
            if (f.exists()) items.add(Entry.ofFile(f));
        }
        sortEntries(items);
        adapter.setItems(items);
        applyViewMode();
        txtPath.setText("Favoritos");
    }

    private void showLargeFiles() {
        mode = 4;
        gridHome.setVisibility(View.GONE);
        listFiles.setVisibility(View.VISIBLE);
        progress.setVisibility(View.VISIBLE);
        runBackground(new Runnable() {
            @Override public void run() {
                List<File> big = new ArrayList<>();
                collectLarge(Environment.getExternalStorageDirectory(), big);
                final List<Entry> items = new ArrayList<>();
                for (File f : big) items.add(Entry.ofFile(f));
                sortEntries(items);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        progress.setVisibility(View.GONE);
                        adapter.setItems(items);
                        applyViewMode();
                        txtPath.setText("Arquivos grandes");
                    }
                });
            }
        });
    }

    private void collectLarge(File dir, List<File> out) {
        if (dir == null || !dir.exists()) return;
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File f : files) {
            if (f.isDirectory()) collectLarge(f, out);
            else if (f.length() > 10 * 1024 * 1024) out.add(f);
        }
    }

    private void showAnalyzer() {
        mode = 5;
        gridHome.setVisibility(View.GONE);
        listFiles.setVisibility(View.VISIBLE);
        progress.setVisibility(View.VISIBLE);
        runBackground(new Runnable() {
            @Override public void run() {
                long total = 0, used = 0;
                File root = Environment.getExternalStorageDirectory();
                if (root != null) {
                    total = root.getTotalSpace();
                    used = total - root.getFreeSpace();
                }
                final String msg = "Total: " + FileOps.humanSize(total) + "\nUsado: " + FileOps.humanSize(used) + "\nLivre: " + FileOps.humanSize(root.getFreeSpace());
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        progress.setVisibility(View.GONE);
                        txtPath.setText("Armazenamento");
                        txtEmpty.setText(msg);
                        txtEmpty.setVisibility(View.VISIBLE);
                        adapter.setItems(new ArrayList<Entry>());
                    }
                });
            }
        });
    }

    private void addToRecent(File file) {
        if (file == null || file.isDirectory()) return;
        recent.add(file.getAbsolutePath());
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putStringSet("recent", recent).apply();
    }

    private void toggleDrawer() {
        drawerOpen = !drawerOpen;
        float target = drawerOpen ? 0f : -drawer.getWidth();
        drawer.animate().translationX(target).setDuration(200).start();
    }

    private void closeDrawer() {
        if (drawerOpen) toggleDrawer();
    }

    private void buildDrawer() {
        LinearLayout root = findViewById(R.id.drawerContent);
        root.removeAllViews();
        int pad = (int) (8 * getResources().getDisplayMetrics().density);

        // Drawer header (branding)
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(android.view.Gravity.CENTER_VERTICAL);
        header.setPadding(pad, pad, pad, pad);
        TextView crown = new TextView(this);
        crown.setText("★");
        crown.setTextColor(Color.parseColor("#FFD700"));
        crown.setTextSize(24f);
        header.addView(crown);
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(pad, 0, 0, 0);
        TextView title = new TextView(this);
        title.setText("FileBox");
        title.setTextColor(Color.WHITE);
        title.setTextSize(18f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        TextView subtitle = new TextView(this);
        subtitle.setText("Pro");
        subtitle.setTextColor(Color.GRAY);
        subtitle.setTextSize(12f);
        titles.addView(title);
        titles.addView(subtitle);
        header.addView(titles);
        TextView search = new TextView(this);
        search.setText("🔍");
        search.setTextColor(Color.WHITE);
        search.setTextSize(18f);
        search.setPadding(pad, 0, 0, 0);
        header.addView(search);
        root.addView(header);

        View divider = new View(this);
        divider.setBackgroundColor(Color.DKGRAY);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1);
        lp.setMargins(0, pad, 0, pad);
        divider.setLayoutParams(lp);
        root.addView(divider);

        // Section: Sistema
        addDrawerItem(root, "Sistema", R.drawable.ic_drawer_dot, false, new View.OnClickListener() {
            @Override public void onClick(View v) { closeDrawer(); showHome(); }
        });
        addDrawerItem(root, "raiz", R.drawable.ic_drawer_dot, false, new View.OnClickListener() {
            @Override public void onClick(View v) { closeDrawer(); openDir(Environment.getExternalStorageDirectory()); }
        });

        // Rede (expandable)
        final LinearLayout redeSub = addExpandableSection(root, "Rede", R.drawable.ic_drawer_dot, new String[]{
                "Unid. de nuvem", "LAN", "FTP", "Gestor Remoto", "WebDAV", "EX Navegador", "FlashAir", "Bluetooth"
        });

        // Favoritos (expandable)
        final LinearLayout favSub = addExpandableSection(root, "Favoritos", R.drawable.ic_drawer_star, new String[]{
                "Adicionar", "Download", "Pesquisar na Web"
        });

        // Tipo (expandable)
        final LinearLayout tipoSub = addExpandableSection(root, "Tipo", R.drawable.ic_drawer_home, new String[]{
                "Fotografias", "Vídeos", "Áudio", "APP", "Livros", "Compactado"
        });

        // Ferramentas (expandable)
        final LinearLayout ferrSub = addExpandableSection(root, "Ferramentas", R.drawable.ic_drawer_briefcase, new String[]{
                "Novos arquivos", "Limpar", "Reciclagem", "EX Downloader", "Analisar", "Esconder Lista",
                "EX Editor de Texto", "Explorador Root"
        });

        addDrawerItem(root, "Vídeos disfarçados", R.drawable.ic_drawer_dot, false, null);
        addDrawerItem(root, "Imagens disfarçadas", R.drawable.ic_drawer_dot, false, null);
        addToggleItem(root, "Mostrar multimédia oculta", false);
        addToggleItem(root, "Mostrar ficheiros ocultos", showHidden);
        addDrawerItem(root, "Configurações", R.drawable.ic_drawer_dot, false, new View.OnClickListener() {
            @Override public void onClick(View v) { closeDrawer(); openSettings(); }
        });
    }

    private void addDrawerItem(LinearLayout parent, String label, int iconRes, boolean sub, View.OnClickListener click) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setPadding(12, 10, 12, 10);
        ImageView icon = new ImageView(this);
        icon.setImageResource(iconRes);
        icon.setLayoutParams(new LinearLayout.LayoutParams(20, 20));
        icon.setPadding(0, 0, 12, 0);
        row.addView(icon);
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(14f);
        row.addView(tv);
        if (click != null) row.setOnClickListener(click);
        parent.addView(row);
    }

    private LinearLayout addExpandableSection(LinearLayout parent, String title, int iconRes, String[] items) {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(android.view.Gravity.CENTER_VERTICAL);
        header.setPadding(12, 12, 12, 12);
        ImageView icon = new ImageView(this);
        icon.setImageResource(iconRes);
        icon.setLayoutParams(new LinearLayout.LayoutParams(20, 20));
        icon.setPadding(0, 0, 12, 0);
        header.addView(icon);
        TextView titleTv = new TextView(this);
        titleTv.setText(title);
        titleTv.setTextColor(Color.WHITE);
        titleTv.setTextSize(15f);
        titleTv.setTypeface(null, android.graphics.Typeface.BOLD);
        titleTv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(titleTv);
        TextView arrow = new TextView(this);
        arrow.setText("▾");
        arrow.setTextColor(Color.WHITE);
        arrow.setTextSize(14f);
        header.addView(arrow);
        parent.addView(header);

        final LinearLayout sub = new LinearLayout(this);
        sub.setOrientation(LinearLayout.VERTICAL);
        sub.setVisibility(View.GONE);
        for (String it : items) {
            addDrawerItem(sub, it, R.drawable.ic_drawer_dot, true, makeSubClick(it));
        }
        parent.addView(sub);

        header.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                sub.setVisibility(sub.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
            }
        });
        return sub;
    }

    private View.OnClickListener makeSubClick(final String label) {
        return new View.OnClickListener() {
            @Override public void onClick(View v) {
                closeDrawer();
                if (label.equals("Fotografias") || label.equals("Imagens")) { filterMode = 1; showList(); }
                else if (label.equals("Vídeos")) { filterMode = 2; showList(); }
                else if (label.equals("Áudio")) { filterMode = 3; showList(); }
                else if (label.equals("APP")) { filterMode = 5; showList(); }
                else if (label.equals("Compactado")) { filterMode = 0; showList(); }
                else if (label.equals("Favoritos")) { showFavorites(); }
                else if (label.equals("Adicionar")) { askNewFolder(); }
                else if (label.equals("Analisar")) { showAnalyzer(); }
                else if (label.equals("Reciclagem")) { toast("Em breve"); }
                else if (label.equals("Unid. de nuvem") || label.equals("LAN") || label.equals("FTP") || label.equals("Gestor Remoto") || label.equals("WebDAV") || label.equals("EX Navegador") || label.equals("FlashAir") || label.equals("Bluetooth")) { toast("Rede em breve"); }
                else { showHome(); }
            }
        };
    }

    private void addToggleItem(LinearLayout parent, String label, boolean on) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(12, 10, 12, 10);
        TextView tv = new TextView(this);
        tv.setText("•  " + label);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(14f);
        tv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(tv);
        android.widget.Switch sw = new android.widget.Switch(this);
        sw.setChecked(on);
        row.addView(sw);
        parent.addView(row);
    }

    private void openSettings() {
        Intent intent = new Intent(this, SettingsActivity.class);
        startActivity(intent);
    }

    private void showMoreMenu() {
        final String[] items = new String[]{"Novo", "Atualizar", "Visualizar", "Janelas", "Analisar", "Histórico", "Fechar outras páginas"};
        new AlertDialog.Builder(this)
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        switch (which) {
                            case 0: askNewFolder(); break;
                            case 1: refresh(); break;
                            case 2: gridMode = !gridMode; applyViewMode(); toast(gridMode ? "Visualização em grade" : "Visualização em lista"); break;
                            case 3: toast("Janelas"); break;
                            case 4: showAnalyzer(); break;
                            case 5: showRecent(); break;
                            case 6: toast("Fechadas"); break;
                        }
                    }
                })
                .show();
    }

    private void showFileProperties(final File file) {
        final StringBuilder sb = new StringBuilder();
        sb.append("Tipo: ").append(file.isDirectory() ? "Pasta" : "Arquivo").append("\n");
        sb.append("Caminho: ").append(file.getParent()).append("\n");
        sb.append("Tamanho: ").append(FileOps.humanSize(file.length())).append("\n");
        sb.append("Usado: ").append(FileOps.humanSize(file.length())).append("\n");
        sb.append("Modificado: ").append(FileOps.date(file.lastModified())).append("\n");
        sb.append("Legível: ").append(file.canRead() ? "Sim" : "Não").append("\n");
        sb.append("Gravado: ").append(file.canWrite() ? "Sim" : "Não").append("\n");
        sb.append("Escondido: ").append(file.isHidden() ? "Sim" : "Não");
        new AlertDialog.Builder(this)
                .setTitle("Propriedades")
                .setMessage(file.getName() + "\n\n" + sb.toString())
                .setPositiveButton("Cancelar", null)
                .show();
    }

    private void showAppProperties(final File file) {
        PackageManager pm = getPackageManager();
        PackageInfo info = pm.getPackageArchiveInfo(file.getAbsolutePath(), 0);
        String md5 = "";
        try (java.io.FileInputStream fis = new java.io.FileInputStream(file)) {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] buf = new byte[8192];
            int n;
            while ((n = fis.read(buf)) > 0) md.update(buf, 0, n);
            md5 = new BigInteger(1, md.digest()).toString(16);
        } catch (Exception e) { md5 = e.getMessage(); }
        String body;
        if (info == null) {
            body = file.getAbsolutePath();
        } else {
            body = "Nome: " + (info.applicationInfo != null ? pm.getApplicationLabel(info.applicationInfo) : file.getName())
                    + "\nVersão: " + info.versionName + "(" + info.versionCode + ")"
                    + "\nInstalado: " + info.versionName + "(" + info.versionCode + ")"
                    + "\nTamanho: " + FileOps.humanSize(file.length())
                    + "\nNome do Pacote: " + info.packageName
                    + "\nVersão de destino: " + info.applicationInfo.targetSdkVersion
                    + "\nAssinatura MD5: " + md5;
        }
        new AlertDialog.Builder(this)
                .setTitle("Propriedades")
                .setMessage(body)
                .setPositiveButton("Ver o conteúdo do Apk", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) { openArchive(file); }
                })
                .setNegativeButton("Cancelar", null)
                .setNeutralButton("Instalar", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) { installApk(file); }
                })
                .show();
    }

    private void toggleHiddenFile(File file) {
        if (file == null) return;
        String name = file.getName();
        File target;
        if (name.startsWith(".")) target = new File(file.getParent(), name.substring(1));
        else target = new File(file.getParent(), "." + name);
        if (file.renameTo(target)) refresh(); else toast(getString(R.string.fail, name));
    }

    private void searchWeb(String query) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(query)));
            startActivity(intent);
        } catch (Exception e) {
            toast(getString(R.string.no_app));
        }
    }

    private void ensureStoragePermission() {
        if (android.os.Build.VERSION.SDK_INT >= 23) {
            String[] perms = new String[]{Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE};
            boolean need = false;
            for (String p : perms) {
                if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) { need = true; break; }
            }
            if (need) requestPermissions(perms, 1001);
        }
    }

    private void runBackground(final Runnable work) {
        if (busy) return;
        busy = true;
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    work.run();
                } finally {
                    busy = false;
                }
            }
        }).start();
    }

    private void finishBackground(final String message, final boolean clearClipboard) {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                if (clearClipboard) {
                    clipboard.clear();
                    clipboardCut = false;
                }
                toast(message);
                refresh();
            }
        });
    }

    private void updateStorage() {
        if (txtStorage == null) return;
        try {
            File root = Environment.getExternalStorageDirectory();
            if (root == null) return;
            StatFs sf = new StatFs(root.getAbsolutePath());
            long total = sf.getTotalBytes();
            long free = sf.getAvailableBytes();
            if (total > 0) {
                int usedPct = (int) (((total - free) * 100L) / total);
                txtStorage.setText(usedPct + "%");
            }
        } catch (Exception e) {
            // ignore
        }
    }

    private void applyViewMode() {
        if (adapter != null) adapter.setGridMode(gridMode);
        if (gridMode) {
            if (listFiles != null) listFiles.setVisibility(View.GONE);
            if (gridFiles != null) gridFiles.setVisibility(View.VISIBLE);
        } else {
            if (gridFiles != null) gridFiles.setVisibility(View.GONE);
            if (listFiles != null) listFiles.setVisibility(View.VISIBLE);
        }
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
