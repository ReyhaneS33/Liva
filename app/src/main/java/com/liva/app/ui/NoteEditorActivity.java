package com.liva.app.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.liva.app.R;
import com.liva.app.data.LivaRepository;
import com.liva.app.model.NoteItem;
import com.liva.app.util.DateTimeUtils;
import com.liva.app.util.FileUtils;
import com.liva.app.util.LocaleHelper;
import com.liva.app.util.UiStyleUtils;

import java.util.Calendar;

/**
 * Full-screen Note Editor featuring real-time debounced automatic saving,
 * color swatches, pinning, word/character count, and clean deletion.
 */
public class NoteEditorActivity extends BaseActivity {

    public static final String EXTRA_NOTE_ID = "extra_note_id";

    private final Handler autoSaveHandler = new Handler(Looper.getMainLooper());
    private final Runnable debouncedSaveRunnable = this::performAutoSave;

    private NoteItem note;
    private boolean dirty = false;
    private boolean deleted = false;
    private boolean bindingFields = false;

    private TextView tvAutoSaveStatus;
    private ImageButton btnPin;
    private LinearLayout colorsContainer;
    private LinearLayout cardSurface;
    private EditText etTitle;
    private EditText etContent;
    private TextView tvStats;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_note_editor);

        tvAutoSaveStatus = findViewById(R.id.tv_note_autosave_status);
        btnPin = findViewById(R.id.btn_note_pin);
        colorsContainer = findViewById(R.id.container_note_colors);
        cardSurface = findViewById(R.id.card_note_surface);
        etTitle = findViewById(R.id.et_note_title);
        etContent = findViewById(R.id.et_note_content);
        tvStats = findViewById(R.id.tv_note_stats);

        long existingId = getIntent().getLongExtra(EXTRA_NOTE_ID, -1L);
        if (existingId > 0) {
            note = LivaRepository.getInstance(this).getNoteById(existingId);
        }
        if (note == null) {
            note = new NoteItem();
        }

        bindingFields = true;
        etTitle.setText(note.title);
        etContent.setText(note.content);
        bindingFields = false;

        applySurfaceTint();
        updatePinUi();
        renderColorSwatches();
        updateStatsLabel();

        TextWatcher watcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (bindingFields) {
                    return;
                }
                dirty = true;
                tvAutoSaveStatus.setText(R.string.note_autosaving);
                updateStatsLabel();
                autoSaveHandler.removeCallbacks(debouncedSaveRunnable);
                autoSaveHandler.postDelayed(debouncedSaveRunnable, 450);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        };
        etTitle.addTextChangedListener(watcher);
        etContent.addTextChangedListener(watcher);

        findViewById(R.id.btn_note_back).setOnClickListener(v -> finish());

        btnPin.setOnClickListener(v -> {
            note.pinned = !note.pinned;
            dirty = true;
            updatePinUi();
            performAutoSave();
        });

        findViewById(R.id.btn_note_delete).setOnClickListener(v -> {
            if (note.id <= 0 && !note.hasAnyContent()) {
                deleted = true;
                finish();
                return;
            }
            String label = (note.title == null || note.title.trim().isEmpty())
                    ? getString(R.string.note_untitled)
                    : note.title.trim();
            UiStyleUtils.confirmDeleteIfNeeded(this, label, () -> {
                autoSaveHandler.removeCallbacks(debouncedSaveRunnable);
                if (note.id > 0) {
                    LivaRepository.getInstance(this).deleteNote(note.id);
                }
                deleted = true;
                Toast.makeText(this, R.string.note_deleted, Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }

    @Override
    protected void onPause() {
        super.onPause();
        autoSaveHandler.removeCallbacks(debouncedSaveRunnable);
        if (!deleted && dirty) {
            performAutoSave();
        }
    }

    private void performAutoSave() {
        if (deleted) {
            return;
        }
        note.title = etTitle.getText() == null ? "" : etTitle.getText().toString();
        note.content = etContent.getText() == null ? "" : etContent.getText().toString();

        if (!note.hasAnyContent() && note.id <= 0) {
            dirty = false;
            tvAutoSaveStatus.setText(R.string.note_autosave_ready);
            return;
        }

        LivaRepository.getInstance(this).saveNote(note);
        dirty = false;

        Calendar now = Calendar.getInstance();
        String hm = DateTimeUtils.toTime24(now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE));
        tvAutoSaveStatus.setText(getString(
                R.string.note_autosaved_at,
                DateTimeUtils.formatTime(this, hm)
        ));
    }

    private void updateStatsLabel() {
        String body = etContent.getText() == null ? "" : etContent.getText().toString();
        int words = FileUtils.countWords(body);
        int chars = body.length();
        tvStats.setText(getString(
                R.string.note_stats_fmt,
                LocaleHelper.formatNumber(this, words),
                LocaleHelper.formatNumber(this, chars)
        ));
    }

    private void updatePinUi() {
        if (note.pinned) {
            btnPin.setColorFilter(getColor(R.color.liva_primary));
            btnPin.setAlpha(1.0f);
        } else {
            btnPin.setColorFilter(getColor(R.color.liva_text_muted));
            btnPin.setAlpha(0.75f);
        }
    }

    private void applySurfaceTint() {
        int safe = Math.abs(note.colorIndex) % UiStyleUtils.NOTE_TINT_COLOR_RES.length;
        int fill = getColor(UiStyleUtils.NOTE_TINT_COLOR_RES[safe]);
        int stroke = getColor(R.color.liva_outline);
        cardSurface.setBackground(UiStyleUtils.makeRoundedRect(this, fill, 16f, stroke));
    }

    private void renderColorSwatches() {
        colorsContainer.removeAllViews();
        int size = UiStyleUtils.dp(this, 26);
        for (int i = 0; i < UiStyleUtils.NOTE_TINT_COLOR_RES.length; i++) {
            final int idx = i;
            View swatch = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.setMarginEnd(UiStyleUtils.dp(this, 8));
            swatch.setLayoutParams(lp);

            boolean selected = (note.colorIndex == idx);
            int fill = getColor(UiStyleUtils.NOTE_TINT_COLOR_RES[idx]);
            int strokeColor = selected
                    ? getColor(R.color.liva_primary)
                    : getColor(R.color.liva_outline);
            int strokeWidth = UiStyleUtils.dp(this, selected ? 2.5f : 1f);
            swatch.setBackground(UiStyleUtils.makeCircle(fill, strokeWidth, strokeColor));

            swatch.setOnClickListener(v -> {
                note.colorIndex = idx;
                dirty = true;
                applySurfaceTint();
                renderColorSwatches();
                performAutoSave();
            });
            colorsContainer.addView(swatch);
        }
    }
}
