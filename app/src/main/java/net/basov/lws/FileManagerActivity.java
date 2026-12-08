package net.basov.lws;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Environment;
import android.preference.PreferenceManager;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class FileManagerActivity extends Activity {

    public static final String EXTRA_INITIAL_PATH = "initial_path";
    public static final String DEFAULT_WEB_ROOT = "/storage/emulated/0/web-server/";

    private File currentDir;
    private final List<File> fileList = new ArrayList<File>();
    private final Set<String> selectedPaths = new HashSet<String>();

    private static final List<File> clipboardFiles = new ArrayList<File>();
    private static boolean clipboardIsMove = false;

    private TextView tvSubtitle;
    private TextView tvCurrentPath;
    private TextView tvEmpty;
    private LinearLayout layoutClipboard;
    private TextView tvClipboardInfo;
    private ListView listView;
    private FileAdapter adapter;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.file_manager);

        tvSubtitle = (TextView) findViewById(R.id.tvFmSubtitle);
        tvCurrentPath = (TextView) findViewById(R.id.tvFmCurrentPath);
        tvEmpty = (TextView) findViewById(R.id.tvFmEmpty);
        layoutClipboard = (LinearLayout) findViewById(R.id.layoutFmClipboard);
        tvClipboardInfo = (TextView) findViewById(R.id.tvFmClipboardInfo);
        listView = (ListView) findViewById(R.id.listFmFiles);

        adapter = new FileAdapter();
        listView.setAdapter(adapter);

        String initPath = getIntent().getStringExtra(EXTRA_INITIAL_PATH);
        if (initPath == null || initPath.trim().length() == 0) {
            SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(this);
            initPath = sp.getString(getString(R.string.pk_document_root), DEFAULT_WEB_ROOT);
        }

        File startDir = new File(initPath);
        if (!startDir.exists()) {
            startDir.mkdirs();
        }
        if (!startDir.exists() || !startDir.isDirectory()) {
            startDir = Environment.getExternalStorageDirectory();
        }

        findViewById(R.id.btnFmBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        findViewById(R.id.btnFmEditPath).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showEditPathDialog();
            }
        });

        findViewById(R.id.btnFmNewFolder).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showNewFolderDialog();
            }
        });

        findViewById(R.id.btnFmUp).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (currentDir != null && currentDir.getParentFile() != null && currentDir.getParentFile().canRead()) {
                    loadDirectory(currentDir.getParentFile());
                } else {
                    Toast.makeText(FileManagerActivity.this, "Already at top readable folder", Toast.LENGTH_SHORT).show();
                }
            }
        });

        findViewById(R.id.btnFmWebRoot).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                File webRoot = new File(DEFAULT_WEB_ROOT);
                if (!webRoot.exists()) {
                    webRoot.mkdirs();
                }
                loadDirectory(webRoot);
            }
        });

        findViewById(R.id.btnFmStorageRoot).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                File sd = new File("/storage/emulated/0");
                if (!sd.exists() || !sd.canRead()) {
                    sd = Environment.getExternalStorageDirectory();
                }
                loadDirectory(sd);
            }
        });

        findViewById(R.id.btnFmSetDocRoot).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                File targetRoot = currentDir;
                if (selectedPaths.size() == 1) {
                    String singlePath = selectedPaths.iterator().next();
                    File f = new File(singlePath);
                    if (f.isDirectory()) {
                        targetRoot = f;
                    }
                }
                if (targetRoot != null) {
                    applyDocumentRoot(targetRoot);
                }
            }
        });

        findViewById(R.id.btnFmPasteHere).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                performPaste();
            }
        });

        findViewById(R.id.btnFmCancelClip).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                clipboardFiles.clear();
                updateClipboardBanner();
            }
        });

        findViewById(R.id.btnFmSelectAll).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (selectedPaths.size() > 0) {
                    selectedPaths.clear();
                } else {
                    for (File f : fileList) {
                        selectedPaths.add(f.getAbsolutePath());
                    }
                }
                adapter.notifyDataSetChanged();
                updateHeaderSubtitle();
            }
        });

        findViewById(R.id.btnFmCopy).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prepareClipboard(false);
            }
        });

        findViewById(R.id.btnFmMove).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prepareClipboard(true);
            }
        });

        findViewById(R.id.btnFmUnzip).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                performUnzipSelected();
            }
        });

        findViewById(R.id.btnFmDelete).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmDeleteSelected();
            }
        });

        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                File clicked = fileList.get(position);
                if (!selectedPaths.isEmpty()) {
                    toggleSelect(clicked);
                    return;
                }
                if (clicked.isDirectory()) {
                    loadDirectory(clicked);
                } else if (clicked.getName().toLowerCase(Locale.US).endsWith(".zip")) {
                    showZipTapDialog(clicked);
                } else {
                    toggleSelect(clicked);
                }
            }
        });

        listView.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                File clicked = fileList.get(position);
                toggleSelect(clicked);
                return true;
            }
        });

        loadDirectory(startDir);
        updateClipboardBanner();
    }

    private void toggleSelect(File f) {
        String p = f.getAbsolutePath();
        if (selectedPaths.contains(p)) {
            selectedPaths.remove(p);
        } else {
            selectedPaths.add(p);
        }
        adapter.notifyDataSetChanged();
        updateHeaderSubtitle();
    }

    private void loadDirectory(File dir) {
        if (dir == null) return;
        if (!dir.exists()) {
            dir.mkdirs();
        }
        if (!dir.canRead()) {
            Toast.makeText(this, "Cannot read folder: " + dir.getAbsolutePath(), Toast.LENGTH_SHORT).show();
            return;
        }
        currentDir = dir;
        selectedPaths.clear();
        fileList.clear();

        File[] children = dir.listFiles();
        if (children != null && children.length > 0) {
            Arrays.sort(children, new Comparator<File>() {
                @Override
                public int compare(File a, File b) {
                    if (a.isDirectory() && !b.isDirectory()) return -1;
                    if (!a.isDirectory() && b.isDirectory()) return 1;
                    return a.getName().compareToIgnoreCase(b.getName());
                }
            });
            fileList.addAll(Arrays.asList(children));
        }

        String displayPath = currentDir.getAbsolutePath();
        if (!displayPath.endsWith("/")) displayPath += "/";
        tvCurrentPath.setText(displayPath);

        if (fileList.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            listView.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            listView.setVisibility(View.VISIBLE);
        }

        adapter.notifyDataSetChanged();
        updateHeaderSubtitle();
    }

    private void updateHeaderSubtitle() {
        int total = fileList.size();
        int sel = selectedPaths.size();
        if (sel > 0) {
            tvSubtitle.setText(sel + " selected · " + total + " total");
            tvSubtitle.setTextColor(0xFF4CD7F6);
        } else {
            tvSubtitle.setText(total + (total == 1 ? " item" : " items"));
            tvSubtitle.setTextColor(0xFF94A3B8);
        }
    }

    private void updateClipboardBanner() {
        if (clipboardFiles.isEmpty()) {
            layoutClipboard.setVisibility(View.GONE);
        } else {
            layoutClipboard.setVisibility(View.VISIBLE);
            String mode = clipboardIsMove ? "MOVE" : "COPY";
            tvClipboardInfo.setText(mode + ": " + clipboardFiles.size() + " item(s) ready");
        }
    }

    private void applyDocumentRoot(File dir) {
        if (!dir.exists()) {
            dir.mkdirs();
        }
        if (!dir.isDirectory() || !dir.canRead()) {
            Toast.makeText(this, "Invalid or unreadable directory", Toast.LENGTH_LONG).show();
            return;
        }
        String newRoot = dir.getAbsolutePath();
        if (!newRoot.endsWith("/")) {
            newRoot += "/";
        }
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(this);
        sp.edit()
                .putString(getString(R.string.pk_document_root), newRoot)
                .putBoolean(getString(R.string.pk_pref_changed), true)
                .commit();
        Toast.makeText(this, "Document Root set to:\n" + newRoot, Toast.LENGTH_SHORT).show();
        Intent data = new Intent();
        data.putExtra("document_root", newRoot);
        setResult(RESULT_OK, data);
        finish();
    }

    private void showEditPathDialog() {
        final EditText input = new EditText(this);
        input.setSingleLine(true);
        String cur = currentDir != null ? currentDir.getAbsolutePath() : DEFAULT_WEB_ROOT;
        if (!cur.endsWith("/")) cur += "/";
        input.setText(cur);
        input.setSelection(cur.length());

        new AlertDialog.Builder(this)
                .setTitle("Enter Folder Path")
                .setMessage("Go to folder or set it directly as Document Root:")
                .setView(input)
                .setPositiveButton("Open Folder", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String path = input.getText().toString().trim();
                        if (path.length() > 0) {
                            File target = new File(path);
                            if (!target.exists()) {
                                target.mkdirs();
                            }
                            loadDirectory(target);
                        }
                    }
                })
                .setNeutralButton("Set as Root", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String path = input.getText().toString().trim();
                        if (path.length() > 0) {
                            File target = new File(path);
                            if (!target.exists()) {
                                target.mkdirs();
                            }
                            applyDocumentRoot(target);
                        }
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showNewFolderDialog() {
        final EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setHint("New folder name");

        new AlertDialog.Builder(this)
                .setTitle("Create New Folder")
                .setView(input)
                .setPositiveButton("Create", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String name = input.getText().toString().trim();
                        if (name.length() == 0 || name.contains("/")) {
                            Toast.makeText(FileManagerActivity.this, "Invalid folder name", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        File newDir = new File(currentDir, name);
                        if (newDir.exists()) {
                            Toast.makeText(FileManagerActivity.this, "Folder already exists", Toast.LENGTH_SHORT).show();
                        } else if (newDir.mkdirs()) {
                            Toast.makeText(FileManagerActivity.this, "Created: " + name, Toast.LENGTH_SHORT).show();
                            loadDirectory(currentDir);
                        } else {
                            Toast.makeText(FileManagerActivity.this, "Failed to create folder", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void prepareClipboard(boolean isMove) {
        if (selectedPaths.isEmpty()) {
            Toast.makeText(this, "Select file(s) or folder(s) first", Toast.LENGTH_SHORT).show();
            return;
        }
        clipboardFiles.clear();
        for (String p : selectedPaths) {
            File f = new File(p);
            if (f.exists()) {
                clipboardFiles.add(f);
            }
        }
        clipboardIsMove = isMove;
        selectedPaths.clear();
        adapter.notifyDataSetChanged();
        updateHeaderSubtitle();
        updateClipboardBanner();
        Toast.makeText(
                this,
                (isMove ? "Ready to move " : "Copied ") + clipboardFiles.size() + " item(s). Open destination folder and tap Paste Here.",
                Toast.LENGTH_SHORT
        ).show();
    }

    private void performPaste() {
        if (clipboardFiles.isEmpty() || currentDir == null) return;
        int successCount = 0;
        for (File src : clipboardFiles) {
            if (!src.exists()) continue;
            File dest = new File(currentDir, src.getName());
            if (src.getAbsolutePath().equals(dest.getAbsolutePath())) {
                if (clipboardIsMove) {
                    continue;
                }
                dest = getUniqueCopyDestination(currentDir, src.getName(), src.isDirectory());
            }
            if (src.isDirectory() && dest.getAbsolutePath().startsWith(src.getAbsolutePath() + "/")) {
                Toast.makeText(this, "Cannot copy/move a folder into itself", Toast.LENGTH_SHORT).show();
                continue;
            }
            try {
                if (clipboardIsMove) {
                    if (src.renameTo(dest)) {
                        successCount++;
                    } else {
                        copyRecursive(src, dest);
                        deleteRecursive(src);
                        successCount++;
                    }
                } else {
                    copyRecursive(src, dest);
                    successCount++;
                }
            } catch (IOException e) {
                Toast.makeText(this, "Error on " + src.getName() + ": " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }
        String actionDone = clipboardIsMove ? "Moved " : "Copied ";
        clipboardFiles.clear();
        updateClipboardBanner();
        loadDirectory(currentDir);
        Toast.makeText(this, actionDone + successCount + " item(s)", Toast.LENGTH_SHORT).show();
    }

    private File getUniqueCopyDestination(File parent, String name, boolean isDir) {
        String base = name;
        String ext = "";
        if (!isDir) {
            int dot = name.lastIndexOf('.');
            if (dot > 0) {
                base = name.substring(0, dot);
                ext = name.substring(dot);
            }
        }
        int idx = 1;
        File candidate = new File(parent, base + "_copy" + ext);
        while (candidate.exists()) {
            idx++;
            candidate = new File(parent, base + "_copy" + idx + ext);
        }
        return candidate;
    }

    private void copyRecursive(File src, File dest) throws IOException {
        if (src.isDirectory()) {
            if (!dest.exists() && !dest.mkdirs()) {
                throw new IOException("Cannot create directory " + dest.getName());
            }
            File[] children = src.listFiles();
            if (children != null) {
                for (File child : children) {
                    copyRecursive(child, new File(dest, child.getName()));
                }
            }
        } else {
            File parent = dest.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            BufferedInputStream in = null;
            BufferedOutputStream out = null;
            try {
                in = new BufferedInputStream(new FileInputStream(src));
                out = new BufferedOutputStream(new FileOutputStream(dest));
                byte[] buf = new byte[8192];
                int len;
                while ((len = in.read(buf)) > 0) {
                    out.write(buf, 0, len);
                }
                out.flush();
            } finally {
                if (in != null) try { in.close(); } catch (IOException ignored) {}
                if (out != null) try { out.close(); } catch (IOException ignored) {}
            }
        }
    }

    private void showZipTapDialog(final File zipFile) {
        new AlertDialog.Builder(this)
                .setTitle("ZIP Archive: " + zipFile.getName())
                .setMessage("Extract '" + zipFile.getName() + "' into current folder?")
                .setPositiveButton("Extract Here", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        extractZipFile(zipFile, currentDir);
                        loadDirectory(currentDir);
                    }
                })
                .setNeutralButton("Select File", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        toggleSelect(zipFile);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void performUnzipSelected() {
        List<File> zips = new ArrayList<File>();
        for (String p : selectedPaths) {
            File f = new File(p);
            if (f.isFile() && f.getName().toLowerCase(Locale.US).endsWith(".zip")) {
                zips.add(f);
            }
        }
        if (zips.isEmpty()) {
            Toast.makeText(this, "Select a .zip file first to unzip", Toast.LENGTH_SHORT).show();
            return;
        }
        int extractedArchives = 0;
        for (File z : zips) {
            if (extractZipFile(z, currentDir)) {
                extractedArchives++;
            }
        }
        selectedPaths.clear();
        loadDirectory(currentDir);
        if (extractedArchives > 0) {
            Toast.makeText(this, "Extracted " + extractedArchives + " ZIP archive(s)", Toast.LENGTH_SHORT).show();
        }
    }

    private boolean extractZipFile(File zipFile, File targetDir) {
        ZipInputStream zis = null;
        int count = 0;
        try {
            String targetCanonical = targetDir.getCanonicalPath();
            zis = new ZipInputStream(new BufferedInputStream(new FileInputStream(zipFile)));
            ZipEntry entry;
            byte[] buffer = new byte[8192];
            while ((entry = zis.getNextEntry()) != null) {
                File outFile = new File(targetDir, entry.getName());
                String outCanonical = outFile.getCanonicalPath();
                if (!outCanonical.startsWith(targetCanonical + File.separator) && !outCanonical.equals(targetCanonical)) {
                    throw new IOException("Blocked zip-slip entry: " + entry.getName());
                }
                if (entry.isDirectory()) {
                    outFile.mkdirs();
                } else {
                    File parent = outFile.getParentFile();
                    if (parent != null && !parent.exists()) {
                        parent.mkdirs();
                    }
                    BufferedOutputStream bos = new BufferedOutputStream(new FileOutputStream(outFile));
                    try {
                        int len;
                        while ((len = zis.read(buffer)) > 0) {
                            bos.write(buffer, 0, len);
                        }
                        bos.flush();
                    } finally {
                        bos.close();
                    }
                    count++;
                }
                zis.closeEntry();
            }
            Toast.makeText(this, "Unzipped " + count + " file(s) from " + zipFile.getName(), Toast.LENGTH_SHORT).show();
            return true;
        } catch (IOException e) {
            Toast.makeText(this, "Unzip error: " + e.getMessage(), Toast.LENGTH_LONG).show();
            return false;
        } finally {
            if (zis != null) {
                try { zis.close(); } catch (IOException ignored) {}
            }
        }
    }

    private void confirmDeleteSelected() {
        if (selectedPaths.isEmpty()) {
            Toast.makeText(this, "Select item(s) to delete first", Toast.LENGTH_SHORT).show();
            return;
        }
        final List<File> toDelete = new ArrayList<File>();
        for (String p : selectedPaths) {
            File f = new File(p);
            if (f.exists()) {
                toDelete.add(f);
            }
        }
        new AlertDialog.Builder(this)
                .setTitle("Delete " + toDelete.size() + " Item(s)?")
                .setMessage("Selected files/folders will be permanently deleted.")
                .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        int deleted = 0;
                        for (File f : toDelete) {
                            if (deleteRecursive(f)) {
                                deleted++;
                            }
                        }
                        selectedPaths.clear();
                        loadDirectory(currentDir);
                        Toast.makeText(FileManagerActivity.this, "Deleted " + deleted + " item(s)", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private boolean deleteRecursive(File f) {
        if (f.isDirectory()) {
            File[] children = f.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteRecursive(child);
                }
            }
        }
        return f.delete();
    }

    private static String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        int exp = (int) (Math.log(bytes) / Math.log(1024));
        String pre = "KMGTPE".charAt(exp - 1) + "B";
        return String.format(Locale.US, "%.1f %s", bytes / Math.pow(1024, exp), pre);
    }

    private class FileAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return fileList.size();
        }

        @Override
        public Object getItem(int position) {
            return fileList.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(FileManagerActivity.this)
                        .inflate(R.layout.file_item, parent, false);
            }
            final File f = fileList.get(position);
            TextView tvIcon = (TextView) convertView.findViewById(R.id.tvFileIcon);
            TextView tvName = (TextView) convertView.findViewById(R.id.tvFileName);
            TextView tvMeta = (TextView) convertView.findViewById(R.id.tvFileMeta);
            CheckBox cb = (CheckBox) convertView.findViewById(R.id.cbFileSelect);
            View rowContainer = convertView.findViewById(R.id.rowContainer);

            String name = f.getName();
            String lower = name.toLowerCase(Locale.US);
            if (f.isDirectory()) {
                tvIcon.setText("📁");
                tvName.setText(name + "/");
                tvName.setTextColor(0xFFF1F5F9);
                tvMeta.setText("Folder · " + dateFormat.format(new Date(f.lastModified())));
            } else {
                if (lower.endsWith(".zip")) {
                    tvIcon.setText("📦");
                } else if (lower.endsWith(".html") || lower.endsWith(".htm")) {
                    tvIcon.setText("🌐");
                } else if (lower.endsWith(".css") || lower.endsWith(".js") || lower.endsWith(".json")) {
                    tvIcon.setText("⚡");
                } else if (lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".gif") || lower.endsWith(".svg") || lower.endsWith(".webp")) {
                    tvIcon.setText("🖼");
                } else {
                    tvIcon.setText("📄");
                }
                tvName.setText(name);
                tvName.setTextColor(0xFFE0E2EA);
                tvMeta.setText(formatSize(f.length()) + " · " + dateFormat.format(new Date(f.lastModified())));
            }

            boolean isSelected = selectedPaths.contains(f.getAbsolutePath());
            cb.setChecked(isSelected);
            rowContainer.setBackgroundColor(isSelected ? 0xFF182432 : 0x00000000);

            cb.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    toggleSelect(f);
                }
            });

            return convertView;
        }
    }
}
