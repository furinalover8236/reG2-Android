package io.github.furinalover8236.reg2;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Imports the player's own PC game folder without requiring broad storage permissions. */
public final class MainActivity extends Activity {
    private static final int PICK_GAME_FOLDER = 1;
    private static final ExecutorService importer = Executors.newSingleThreadExecutor();
    private static volatile boolean importing;
    private static volatile String importMessage = "";
    private static volatile MainActivity current;
    private TextView status;
    private Button play;
    private Button choose;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        int pad = dp(24);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER_HORIZONTAL);
        layout.setPadding(pad, pad, pad, pad);
        layout.setBackgroundColor(Color.rgb(16, 16, 20));

        TextView title = text("reG2", 38, Color.WHITE);
        title.setGravity(Gravity.CENTER);
        layout.addView(title, new LinearLayout.LayoutParams(-1, -2));

        TextView explanation = text(
                "GTA2 for PC, on Android. Your copy is not included.\n\n" +
                "Choose GTA2_GameFiles (or its data folder). PC 9.6 data is supported; " +
                "the original executable is not used.",
                16, Color.rgb(205, 205, 212));
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(-1, -2);
        textParams.setMargins(0, dp(24), 0, dp(24));
        layout.addView(explanation, textParams);

        progress = new ProgressBar(this);
        progress.setVisibility(View.GONE);
        layout.addView(progress);

        choose = button("Choose GTA2 folder");
        choose.setOnClickListener(v -> pickFolder());
        layout.addView(choose, buttonParams());

        play = button("Play");
        play.setOnClickListener(v -> {
            if (!importing && hasGameData()) startActivity(new Intent(this, GameActivity.class));
        });
        layout.addView(play, buttonParams());

        status = text("", 15, Color.rgb(205, 205, 212));
        status.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(-1, -2);
        statusParams.setMargins(0, dp(20), 0, 0);
        layout.addView(status, statusParams);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.rgb(16, 16, 20));
        scroll.addView(layout);
        setContentView(scroll);
        if (!importing) recoverInterruptedImport();
        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        current = this;
        refresh();
    }

    @Override
    protected void onPause() {
        if (current == this) current = null;
        super.onPause();
    }

    private TextView text(String value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        return view;
    }

    private Button button(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setMinHeight(dp(52));
        return button;
    }

    private LinearLayout.LayoutParams buttonParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, 0, 0, dp(12));
        return params;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void pickFolder() {
        if (importing) return;
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(intent, PICK_GAME_FOLDER);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != PICK_GAME_FOLDER || resultCode != RESULT_OK || data == null || data.getData() == null || importing) return;
        Uri tree = data.getData();
        try {
            getContentResolver().takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (SecurityException ignored) {
            // The one-shot grant is enough for this import.
        }
        setImporting(true, "Copying game data…");
        importer.execute(() -> {
            String message;
            try {
                importTree(tree);
                message = "Game data imported. Ready to play.";
            } catch (Exception e) {
                deleteRecursively(new File(getFilesDir(), "import.tmp"));
                String detail = e.getMessage();
                message = "Import failed: " + (detail == null ? e.getClass().getSimpleName() : detail);
            }
            String result = message;
            setImporting(false, result);
        });
    }

    private void setImporting(boolean value, String message) {
        importing = value;
        importMessage = message;
        MainActivity activity = current;
        if (activity != null) activity.runOnUiThread(activity::refresh);
    }

    private void refresh() {
        progress.setVisibility(importing ? View.VISIBLE : View.GONE);
        choose.setEnabled(!importing);
        play.setEnabled(!importing && hasGameData());
        if (importMessage.isEmpty()) {
            status.setText(hasGameData() ? "GTA2 data found. Ready to play." : "No game data imported yet.");
        } else {
            status.setText(importMessage);
        }
    }

    private boolean hasGameData() {
        File data = new File(getFilesDir(), "data");
        String[] names = data.list();
        if (names != null) {
            for (String name : names) {
                if (name.equalsIgnoreCase("fstyle.sty")) return true;
            }
        }
        return false;
    }

    // A process may have died between moving data aside and installing its replacement.
    private void recoverInterruptedImport() {
        File destination = new File(getFilesDir(), "data");
        File backup = new File(getFilesDir(), "data.old");
        if (!destination.exists() && backup.exists() && !backup.renameTo(destination)) {
            importMessage = "The previous import was interrupted. Your original data is still in data.old.";
        }
    }

    private static final class Doc {
        final String id;
        final String name;
        final boolean directory;

        Doc(String id, String name, boolean directory) {
            this.id = id;
            this.name = name;
            this.directory = directory;
        }
    }

    private void importTree(Uri tree) throws Exception {
        recoverInterruptedImport();
        String rootId = DocumentsContract.getTreeDocumentId(tree);
        File staging = new File(getFilesDir(), "import.tmp");
        deleteRecursively(staging);
        if (!staging.mkdirs()) throw new Exception("Cannot create the import folder.");

        String rootName = documentName(tree, rootId);
        if ("data".equalsIgnoreCase(rootName)) {
            copyChildren(tree, rootId, new File(staging, "data"));
        } else {
            Doc data = null;
            for (Doc doc : children(tree, rootId)) {
                if (doc.directory && doc.name.equalsIgnoreCase("data")) {
                    data = doc;
                    break;
                }
            }
            if (data == null) throw new Exception("The selected folder has no data folder.");
            copyDocument(tree, data, new File(staging, "data"));
        }

        File stagedData = new File(staging, "data");
        File check = new File(stagedData, "fstyle.sty");
        if (!check.exists()) {
            String[] names = stagedData.list();
            boolean found = false;
            if (names != null) {
                for (String name : names) found |= name.equalsIgnoreCase("fstyle.sty");
            }
            if (!found) throw new Exception("data/fstyle.sty is missing. Choose a complete PC GTA2 folder.");
        }

        File destination = new File(getFilesDir(), "data");
        File backup = new File(getFilesDir(), "data.old");
        if (destination.exists()) {
            deleteRecursively(backup);
            if (!destination.renameTo(backup)) {
                throw new Exception("Cannot replace the existing game data.");
            }
        }
        if (!stagedData.renameTo(destination)) {
            boolean restored = !backup.exists() || backup.renameTo(destination);
            throw new Exception("Cannot move the imported data into place." +
                    (restored ? "" : " Your original data is still in data.old."));
        }
        deleteRecursively(backup);
        deleteRecursively(staging);
    }

    private String documentName(Uri tree, String id) throws Exception {
        Uri uri = DocumentsContract.buildDocumentUriUsingTree(tree, id);
        try (Cursor cursor = getContentResolver().query(uri,
                new String[] {DocumentsContract.Document.COLUMN_DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) return cursor.getString(0);
        }
        throw new Exception("Cannot read the selected folder.");
    }

    private List<Doc> children(Uri tree, String parentId) throws Exception {
        Uri uri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentId);
        String[] columns = {
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE
        };
        ArrayList<Doc> result = new ArrayList<>();
        try (Cursor cursor = getContentResolver().query(uri, columns, null, null, null)) {
            if (cursor == null) throw new Exception("Cannot list the selected folder.");
            while (cursor.moveToNext()) {
                String name = cursor.getString(1);
                if (name == null || name.equals(".") || name.equals("..") ||
                        name.contains("/") || name.contains("\\")) continue;
                result.add(new Doc(cursor.getString(0), name,
                        DocumentsContract.Document.MIME_TYPE_DIR.equals(cursor.getString(2))));
            }
        }
        return result;
    }

    private void copyChildren(Uri tree, String parentId, File destination) throws Exception {
        if (!destination.isDirectory() && !destination.mkdirs()) {
            throw new Exception("Cannot create " + destination.getName());
        }
        for (Doc doc : children(tree, parentId)) {
            copyDocument(tree, doc, new File(destination, doc.name));
        }
        if (Thread.currentThread().isInterrupted()) throw new Exception("Import cancelled.");
    }

    private void copyDocument(Uri tree, Doc doc, File destination) throws Exception {
        if (doc.directory) {
            copyChildren(tree, doc.id, destination);
            return;
        }
        Uri uri = DocumentsContract.buildDocumentUriUsingTree(tree, doc.id);
        try (InputStream in = getContentResolver().openInputStream(uri);
             OutputStream out = new FileOutputStream(destination)) {
            if (in == null) throw new Exception("Cannot read " + doc.name);
            byte[] buffer = new byte[256 * 1024];
            int read;
            while ((read = in.read(buffer)) >= 0) {
                if (Thread.currentThread().isInterrupted()) throw new Exception("Import cancelled.");
                out.write(buffer, 0, read);
            }
        } catch (Exception e) {
            destination.delete();
            throw new Exception("Cannot copy " + doc.name + ": " + e.getMessage(), e);
        }
    }

    private static void deleteRecursively(File file) {
        if (!file.exists()) return;
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) deleteRecursively(child);
        }
        file.delete();
    }
}
