package com.liva.app.ui.section;

import android.content.Intent;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.liva.app.R;
import com.liva.app.data.LivaRepository;
import com.liva.app.model.NoteItem;
import com.liva.app.ui.MainActivity;
import com.liva.app.ui.NoteEditorActivity;
import com.liva.app.util.DateTimeUtils;
import com.liva.app.util.UiStyleUtils;

import java.util.List;

/**
 * Controller for Feature 3: Notes (creation, editing, auto-save editor launch, search, deletion).
 */
public class NotesSection {

    private final MainActivity activity;
    private final LinearLayout notesListContainer;
    private final View emptyStateView;

    private String searchQuery = "";

    public NotesSection(MainActivity activity, View root) {
        this.activity = activity;
        EditText etSearch = root.findViewById(R.id.et_notes_search);
        this.notesListContainer = root.findViewById(R.id.container_notes_list);
        this.emptyStateView = root.findViewById(R.id.view_notes_empty);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s == null ? "" : s.toString();
                refresh();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    public void openNewNote() {
        Intent intent = new Intent(activity, NoteEditorActivity.class);
        activity.startActivity(intent);
    }

    public void refresh() {
        notesListContainer.removeAllViews();
        List<NoteItem> notes = LivaRepository.getInstance(activity).getNotes(searchQuery);

        if (notes.isEmpty()) {
            emptyStateView.setVisibility(View.VISIBLE);
            return;
        }
        emptyStateView.setVisibility(View.GONE);

        for (NoteItem note : notes) {
            notesListContainer.addView(buildNoteCard(note));
        }
    }

    private View buildNoteCard(NoteItem note) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        int pad = UiStyleUtils.dp(activity, 16);
        card.setPaddingRelative(pad, pad, pad, pad);

        int safeIdx = Math.abs(note.colorIndex) % UiStyleUtils.NOTE_TINT_COLOR_RES.length;
        int fillColor = activity.getColor(UiStyleUtils.NOTE_TINT_COLOR_RES[safeIdx]);
        int strokeColor = activity.getColor(R.color.liva_outline);
        card.setBackground(UiStyleUtils.makeRoundedRect(activity, fillColor, 16f, strokeColor));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.bottomMargin = UiStyleUtils.dp(activity, 10);
        card.setLayoutParams(lp);

        // Header Row: Title + Pin Badge + Delete Button
        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvTitle = new TextView(activity);
        String titleText = (note.title == null || note.title.trim().isEmpty())
                ? activity.getString(R.string.note_untitled)
                : note.title.trim();
        tvTitle.setText(titleText);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        tvTitle.setTextColor(activity.getColor(R.color.liva_text_primary));
        tvTitle.setMaxLines(1);
        tvTitle.setEllipsize(TextUtils.TruncateAt.END);
        tvTitle.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        tvTitle.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(tvTitle);

        if (note.pinned) {
            TextView tvPinned = new TextView(activity);
            tvPinned.setText(R.string.note_pinned_badge);
            tvPinned.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
            tvPinned.setTypeface(null, android.graphics.Typeface.BOLD);
            tvPinned.setTextColor(activity.getColor(R.color.liva_on_primary_container));
            tvPinned.setBackgroundResource(R.drawable.bg_badge_soft);
            tvPinned.setPaddingRelative(
                    UiStyleUtils.dp(activity, 8), UiStyleUtils.dp(activity, 3),
                    UiStyleUtils.dp(activity, 8), UiStyleUtils.dp(activity, 3));
            LinearLayout.LayoutParams pinLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            pinLp.setMarginStart(UiStyleUtils.dp(activity, 6));
            pinLp.setMarginEnd(UiStyleUtils.dp(activity, 6));
            tvPinned.setLayoutParams(pinLp);
            header.addView(tvPinned);
        }

        ImageButton btnDelete = new ImageButton(activity);
        int delSize = UiStyleUtils.dp(activity, 32);
        btnDelete.setLayoutParams(new LinearLayout.LayoutParams(delSize, delSize));
        btnDelete.setBackgroundResource(R.drawable.bg_icon_circle);
        btnDelete.setImageResource(R.drawable.ic_delete);
        int iconPad = UiStyleUtils.dp(activity, 6);
        btnDelete.setPadding(iconPad, iconPad, iconPad, iconPad);
        btnDelete.setOnClickListener(v -> UiStyleUtils.confirmDeleteIfNeeded(activity, titleText, () -> {
            LivaRepository.getInstance(activity).deleteNote(note.id);
            Toast.makeText(activity, R.string.note_deleted, Toast.LENGTH_SHORT).show();
            activity.refreshAllSections();
        }));
        header.addView(btnDelete);

        card.addView(header);

        // Snippet
        if (note.content != null && !note.content.trim().isEmpty()) {
            TextView tvBody = new TextView(activity);
            tvBody.setText(note.content.trim());
            tvBody.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
            tvBody.setTextColor(activity.getColor(R.color.liva_text_secondary));
            tvBody.setMaxLines(4);
            tvBody.setEllipsize(TextUtils.TruncateAt.END);
            tvBody.setLineSpacing(UiStyleUtils.dp(activity, 2), 1f);
            tvBody.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
            LinearLayout.LayoutParams bodyLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            bodyLp.topMargin = UiStyleUtils.dp(activity, 8);
            tvBody.setLayoutParams(bodyLp);
            card.addView(tvBody);
        }

        // Timestamp footer
        TextView tvTime = new TextView(activity);
        tvTime.setText(DateTimeUtils.formatTimestampDateTime(activity, note.updatedAt));
        tvTime.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        tvTime.setTextColor(activity.getColor(R.color.liva_text_muted));
        tvTime.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        LinearLayout.LayoutParams timeLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        timeLp.topMargin = UiStyleUtils.dp(activity, 10);
        tvTime.setLayoutParams(timeLp);
        card.addView(tvTime);

        card.setOnClickListener(v -> {
            Intent intent = new Intent(activity, NoteEditorActivity.class);
            intent.putExtra(NoteEditorActivity.EXTRA_NOTE_ID, note.id);
            activity.startActivity(intent);
        });

        return card;
    }
}
