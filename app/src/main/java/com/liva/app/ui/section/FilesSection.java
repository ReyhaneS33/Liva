package com.liva.app.ui.section;

import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.liva.app.R;
import com.liva.app.data.LivaRepository;
import com.liva.app.model.ManagedFileItem;
import com.liva.app.ui.MainActivity;
import com.liva.app.ui.dialog.FilePreviewDialog;
import com.liva.app.util.DateTimeUtils;
import com.liva.app.util.FileUtils;
import com.liva.app.util.LocaleHelper;
import com.liva.app.util.UiStyleUtils;

import java.util.List;

/**
 * Controller for Feature 5: File Management (Scoped Storage picker, view/preview, delete).
 */
public class FilesSection {

    private static final String[] FILE_CATS = {
            "all", FileUtils.CAT_DOCS, FileUtils.CAT_IMAGES, FileUtils.CAT_MEDIA, FileUtils.CAT_OTHER
    };

    private final MainActivity activity;
    private final TextView tvStorageSummary;
    private final LinearLayout categoryChipsContainer;
    private final LinearLayout filesListContainer;
    private final View emptyStateView;

    private String selectedCategory = "all";
    private String searchQuery = "";

    public FilesSection(MainActivity activity, View root) {
        this.activity = activity;
        this.tvStorageSummary = root.findViewById(R.id.tv_files_storage_summary);
        this.categoryChipsContainer = root.findViewById(R.id.container_file_category_chips);
        this.filesListContainer = root.findViewById(R.id.container_files_list);
        this.emptyStateView = root.findViewById(R.id.view_files_empty);

        root.findViewById(R.id.btn_files_select).setOnClickListener(v -> activity.launchSystemFilePicker());

        EditText etSearch = root.findViewById(R.id.et_files_search);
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

        buildCategoryChips();
    }

    private void buildCategoryChips() {
        categoryChipsContainer.removeAllViews();
        int[] labels = {
                R.string.file_cat_all,
                R.string.file_cat_docs,
                R.string.file_cat_images,
                R.string.file_cat_media,
                R.string.file_cat_other
        };
        for (int i = 0; i < FILE_CATS.length; i++) {
            final String key = FILE_CATS[i];
            TextView chip = UiStyleUtils.buildFilterChip(
                    activity, activity.getString(labels[i]), key.equals(selectedCategory));
            chip.setOnClickListener(v -> {
                selectedCategory = key;
                buildCategoryChips();
                refresh();
            });
            categoryChipsContainer.addView(chip);
        }
    }

    public void refresh() {
        LivaRepository repo = LivaRepository.getInstance(activity);
        long[] stats = repo.getFilesCountAndBytes();
        tvStorageSummary.setText(activity.getString(
                R.string.files_storage_summary_fmt,
                LocaleHelper.formatNumber(activity, stats[0]),
                FileUtils.formatFileSize(activity, stats[1])
        ));

        filesListContainer.removeAllViews();
        List<ManagedFileItem> items = repo.getManagedFiles(selectedCategory, searchQuery);

        if (items.isEmpty()) {
            emptyStateView.setVisibility(View.VISIBLE);
            return;
        }
        emptyStateView.setVisibility(View.GONE);

        for (ManagedFileItem item : items) {
            filesListContainer.addView(buildFileCard(item));
        }
    }

    private View buildFileCard(ManagedFileItem item) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card_clickable);
        int pad = UiStyleUtils.dp(activity, 14);
        card.setPaddingRelative(pad, pad, pad, pad);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = UiStyleUtils.dp(activity, 9);
        card.setLayoutParams(lp);

        // File Category Icon
        ImageView ivIcon = new ImageView(activity);
        int iconBox = UiStyleUtils.dp(activity, 40);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(iconBox, iconBox);
        iconLp.setMarginEnd(UiStyleUtils.dp(activity, 12));
        ivIcon.setLayoutParams(iconLp);
        ivIcon.setBackgroundResource(R.drawable.bg_icon_circle);
        int ip = UiStyleUtils.dp(activity, 9);
        ivIcon.setPadding(ip, ip, ip, ip);
        ivIcon.setImageResource(resolveFileIcon(item.fileCategory));
        card.addView(ivIcon);

        // Name & Meta
        LinearLayout col = new LinearLayout(activity);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvName = new TextView(activity);
        tvName.setText(item.displayName);
        tvName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        tvName.setTypeface(null, android.graphics.Typeface.BOLD);
        tvName.setTextColor(activity.getColor(R.color.liva_text_primary));
        tvName.setMaxLines(1);
        tvName.setEllipsize(TextUtils.TruncateAt.END);
        tvName.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        col.addView(tvName);

        String sub = FileUtils.formatFileSize(activity, item.sizeBytes)
                + " • " + DateTimeUtils.formatTimestampDateTime(activity, item.addedAt);
        TextView tvSub = new TextView(activity);
        tvSub.setText(sub);
        tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        tvSub.setTextColor(activity.getColor(R.color.liva_text_secondary));
        tvSub.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        col.addView(tvSub);

        card.addView(col);

        // Delete button
        ImageButton btnDel = new ImageButton(activity);
        int delSize = UiStyleUtils.dp(activity, 34);
        LinearLayout.LayoutParams delLp = new LinearLayout.LayoutParams(delSize, delSize);
        delLp.setMarginStart(UiStyleUtils.dp(activity, 8));
        btnDel.setLayoutParams(delLp);
        btnDel.setBackgroundResource(R.drawable.bg_icon_circle);
        btnDel.setImageResource(R.drawable.ic_delete);
        int dp7 = UiStyleUtils.dp(activity, 7);
        btnDel.setPadding(dp7, dp7, dp7, dp7);
        btnDel.setOnClickListener(v -> UiStyleUtils.confirmDeleteIfNeeded(activity, item.displayName, () -> {
            LivaRepository.getInstance(activity).deleteManagedFile(item.id);
            Toast.makeText(activity, R.string.file_deleted, Toast.LENGTH_SHORT).show();
            activity.refreshAllSections();
        }));
        card.addView(btnDel);

        card.setOnClickListener(v ->
                FilePreviewDialog.show(activity, item, activity::refreshAllSections));

        return card;
    }

    private int resolveFileIcon(String category) {
        if (FileUtils.CAT_IMAGES.equals(category)) {
            return R.drawable.ic_file_image;
        } else if (FileUtils.CAT_DOCS.equals(category)) {
            return R.drawable.ic_file_doc;
        } else if (FileUtils.CAT_MEDIA.equals(category)) {
            return R.drawable.ic_file_media;
        }
        return R.drawable.ic_file_generic;
    }
}
