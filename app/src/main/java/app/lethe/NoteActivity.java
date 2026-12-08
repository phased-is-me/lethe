package app.lethe;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipDescription;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Insets;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PersistableBundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.WindowInsets;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import android.window.OnBackInvokedDispatcher;

import java.io.IOException;

/** Обычная заметка: весь текст целиком, можно править, делиться, удалять. */
public class NoteActivity extends Activity {

    static final String EXTRA_ID = "id";

    private NoteStore store;
    private long noteId;
    private EditText editor;
    private TextView meta;
    private View retrySave;

    private boolean loading;
    private boolean dirty;
    private boolean deleted;
    private long loadedModified = -1;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable saveTask = () -> save();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        setContentView(R.layout.activity_note);
        setRecentsScreenshotEnabled(false);

        store = new NoteStore(this);
        noteId = getIntent().getLongExtra(EXTRA_ID, -1);
        if (noteId <= 0) {
            finish();
            return;
        }

        editor = findViewById(R.id.editor);
        meta = findViewById(R.id.meta);
        retrySave = findViewById(R.id.retry_save);
        retrySave.setOnClickListener(v -> save());

        editor.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (loading) return;
                dirty = true;
                updateMeta();
                handler.removeCallbacks(saveTask);
                handler.postDelayed(saveTask, 800);
            }
        });

        findViewById(R.id.back).setOnClickListener(v -> leaveNote());
        getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::leaveNote);
        findViewById(R.id.hide).setOnClickListener(v -> {
            if (!save()) return;
            if (!store.exists(noteId)) {
                finish();
                return;
            }
            startActivity(new Intent(this, WriteActivity.class)
                    .putExtra(WriteActivity.EXTRA_ID, noteId)
                    .putExtra(WriteActivity.EXTRA_FROM_NOTE, true));
        });
        findViewById(R.id.copy).setOnClickListener(v -> copyNote());
        findViewById(R.id.share).setOnClickListener(v -> share());
        findViewById(R.id.delete).setOnClickListener(v -> confirmDelete());

        findViewById(R.id.root).setOnApplyWindowInsetsListener((v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            Insets ime = insets.getInsets(WindowInsets.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, Math.max(bars.bottom, ime.bottom));
            return WindowInsets.CONSUMED;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (dirty) {
            save();
            return;
        }
        if (!store.exists(noteId)) {
            finish();
            return;
        }
        // Перечитываем, только если файл изменился (например, после «Продолжить скрытно»).
        long modified = store.modified(noteId);
        if (modified != loadedModified) {
            loading = true;
            try {
                editor.setText(store.read(noteId));
            } catch (IOException e) {
                Toast.makeText(this, R.string.read_failed, Toast.LENGTH_LONG).show();
                finish();
                return;
            } finally {
                loading = false;
            }
            loadedModified = modified;
        }
        updateMeta();
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(saveTask);
        save();
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putBoolean("unsaved", dirty);
    }

    @Override
    protected void onRestoreInstanceState(Bundle state) {
        loading = true;
        super.onRestoreInstanceState(state);
        loading = false;
        dirty = state.getBoolean("unsaved");
        updateMeta();
    }

    private void leaveNote() {
        if (save()) finish();
    }

    private boolean save() {
        if (!dirty || deleted) return true;
        String text = editor.getText().toString();
        boolean saved = text.trim().isEmpty() ? store.delete(noteId) : store.write(noteId, text);
        retrySave.setVisibility(saved ? View.GONE : View.VISIBLE);
        if (saved) {
            loadedModified = store.modified(noteId);
            dirty = false;
        }
        return saved;
    }

    private void updateMeta() {
        meta.setText(Ui.formatWhen(noteId) + "  ·  " + Ui.words(Ui.countWords(editor.getText())));
    }

    private void copyNote() {
        if (editor.length() == 0) return;
        ClipData clip = ClipData.newPlainText(getString(R.string.app_name), editor.getText().toString());
        PersistableBundle extras = new PersistableBundle();
        extras.putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true);
        clip.getDescription().setExtras(extras);
        getSystemService(ClipboardManager.class).setPrimaryClip(clip);
    }

    private void share() {
        save();
        Intent send = new Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, editor.getText().toString());
        startActivity(Intent.createChooser(send, getString(R.string.share)));
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_title)
                .setMessage(R.string.delete_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    if (store.delete(noteId)) {
                        deleted = true;
                        handler.removeCallbacks(saveTask);
                        finish();
                    } else {
                        Toast.makeText(this, R.string.delete_failed, Toast.LENGTH_LONG).show();
                    }
                })
                .show();
    }
}
