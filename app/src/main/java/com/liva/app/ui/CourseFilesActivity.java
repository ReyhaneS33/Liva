package com.liva.app.ui;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.liva.app.R;
import com.liva.app.data.LivaRepository;
import com.liva.app.model.CourseFileItem;
import com.liva.app.provider.CourseFileProvider;
import com.liva.app.util.DateTimeUtils;
import com.liva.app.util.FileUtils;
import com.liva.app.util.LocaleHelper;
import com.liva.app.util.UiStyleUtils;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Per-course files & photos screen:
 * Allows importing images and documents for a specific course, viewing image thumbnails
 * and full previews, opening PDFs/handouts externally via CourseFileProvider, renaming, and deleting.
 */
public class CourseFilesActivity extends BaseActivity {

    public static final String EXTRA_CLASS_ID = "extra_class_id";
    public static final String EXTRA_COURSE_KEY = "extra_course_key";
    public static final String EXTRA_COURSE_NAME = "extra_course_name";
    public static final String EXTRA_COURSE_SCHEDULE = "extra_course_schedule";

    private static final int REQ_PICK_FILES = 3101;

    private LivaRepository repository;
    private long classId;
    private String courseKey;
    private String courseName;

    private LinearLayout containerChips;
    private LinearLayout containerFilesList;
    private View viewEmpty;

    private String currentCategoryFilter = "all";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_course_files);

        repository = LivaRepository.getInstance(this);

        Intent intent = getIntent();
        classId = intent != null ? intent.getLongExtra(EXTRA_CLASS_ID, 0L) : 0L;
        courseKey = intent != null ? intent.getStringExtra(EXTRA_COURSE_KEY) : "";
        courseName = intent != null ? intent.getStringExtra(EXTRA_COURSE_NAME) : "";
        String scheduleSub = intent != null ? intent.getStringExtra(EXTRA_COURSE_SCHEDULE) : "";

        if (TextUtils.isEmpty(courseKey) && !TextUtils.isEmpty(courseName)) {
            courseKey = CourseFileItem.normalizeCourseKey(courseName);
        }

        ImageButton btnBack = findViewById(R.id.btn_course_files_back);
        btnBack.setOnClickListener(v -> finish());

        TextView tvTitle = findViewById(R.id.tv_course_files_title);
        TextView tvSubtitle = findViewById(R.id.tv_course_files_subtitle);
        boolean isFa = LocaleHelper.isPersian(this);
        tvTitle.setText(LocaleHelper.localizeDigits(courseName == null ? "" : courseName, isFa));
        tvSubtitle.setText(scheduleSub == null ? "" : scheduleSub);

        View btnImportPhoto = findViewById(R.id.btn_import_course_photo);
        View btnImportFile = findViewById(R.id.btn_import_course_file);
        btnImportPhoto.setOnClickListener(v -> launchSystemPicker("image/*"));
        btnImportFile.setOnClickListener(v -> launchSystemPicker("*/*"));

        containerChips = findViewById(R.id.container_course_file_chips);
        containerFilesList = findViewById(R.id.container_course_files_list);
        viewEmpty = findViewById(R.id.view_course_files_empty);

        buildFilterChips();
        renderFiles();
    }

    private void launchSystemPicker(String mimeType) {
        Intent pickIntent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        pickIntent.addCategory(Intent.CATEGORY_OPENABLE);
        pickIntent.setType(mimeType);
        pickIntent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        startActivityForResult(pickIntent, REQ_PICK_FILES);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_FILES && resultCode == RESULT_OK && data != null) {
            int importedCount = 0;
            ClipData clipData = data.getClipData();
            if (clipData != null) {
                for (int i = 0; i < clipData.getItemCount(); i++) {
                    Uri uri = clipData.getItemAt(i).getUri();
                    if (repository.importCourseFile(uri, classId, courseKey) != null) {
                        importedCount++;
                    }
                }
            } else if (data.getData() != null) {
                if (repository.importCourseFile(data.getData(), classId, courseKey) != null) {
                    importedCount++;
                }
            }

            if (importedCount == 1) {
                Toast.makeText(this, R.string.course_file_imported_one, Toast.LENGTH_SHORT).show();
            } else if (importedCount > 1) {
                Toast.makeText(this,
                        getString(R.string.course_file_imported_many_fmt,
                                LocaleHelper.formatNumber(this, importedCount)),
                        Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, R.string.course_file_import_failed, Toast.LENGTH_SHORT).show();
            }
            renderFiles();
        }
    }

    private void buildFilterChips() {
        containerChips.removeAllViews();
        String[] keys = {"all", "images", "docs"};
        int[] labels = {
                R.string.course_files_filter_all,
                R.string.course_files_filter_images,
                R.string.course_files_filter_docs
        };
        for (int i = 0; i < keys.length; i++) {
            final String key = keys[i];
            TextView chip = UiStyleUtils.buildFilterChip(
                    this,
                    getString(labels[i]),
                    key.equals(currentCategoryFilter)
            );
            chip.setOnClickListener(v -> {
                currentCategoryFilter = key;
                buildFilterChips();
                renderFiles();
            });
            containerChips.addView(chip);
        }
    }

    private void renderFiles() {
        containerFilesList.removeAllViews();
        List<CourseFileItem> files = repository.getFilesForCourse(courseKey, currentCategoryFilter);

        if (files.isEmpty()) {
            viewEmpty.setVisibility(View.VISIBLE);
            return;
        }
        viewEmpty.setVisibility(View.GONE);

        boolean isFa = LocaleHelper.isPersian(this);
        for (CourseFileItem item : files) {
            containerFilesList.addView(buildFileCard(item, isFa));
        }
    }

    private View buildFileCard(CourseFileItem item, boolean isFa) {
        LinearLayout card = new LinearLayout(this);
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        cardLp.bottomMargin = UiStyleUtils.dp(this, 10);
        card.setLayoutParams(cardLp);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card_clickable);
        int pad = UiStyleUtils.dp(this, 12);
        card.setPaddingRelative(pad, pad, UiStyleUtils.dp(this, 10), pad);
        card.setOnClickListener(v -> handleOpenItem(item));

        // Thumbnail (for photos) or Icon box (for documents/files)
        int thumbSize = UiStyleUtils.dp(this, 48);
        boolean isImage = FileUtils.CAT_IMAGES.equals(item.category);
        Bitmap thumbBmp = isImage ? decodeSampledBitmap(item.storedPath, 160, 160) : null;

        if (thumbBmp != null) {
            ImageView thumbView = new ImageView(this);
            LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(thumbSize, thumbSize);
            tLp.setMarginEnd(UiStyleUtils.dp(this, 12));
            thumbView.setLayoutParams(tLp);
            thumbView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            thumbView.setImageBitmap(thumbBmp);
            thumbView.setBackground(UiStyleUtils.makeRoundedRect(
                    this, getColor(R.color.liva_surface_variant), 10f, getColor(R.color.liva_outline)));
            thumbView.setClipToOutline(true);
            card.addView(thumbView);
        } else {
            LinearLayout iconBox = new LinearLayout(this);
            LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(thumbSize, thumbSize);
            bLp.setMarginEnd(UiStyleUtils.dp(this, 12));
            iconBox.setLayoutParams(bLp);
            iconBox.setGravity(Gravity.CENTER);
            int tint = isImage ? getColor(R.color.liva_primary) : getColor(R.color.task_type_assignment);
            iconBox.setBackground(UiStyleUtils.makeRoundedRect(
                    this, (tint & 0x00FFFFFF) | 0x1A000000, 10f, 0));

            ImageView iv = new ImageView(this);
            int icSz = UiStyleUtils.dp(this, 24);
            iv.setLayoutParams(new LinearLayout.LayoutParams(icSz, icSz));
            iv.setImageResource(isImage ? R.drawable.ic_image_file : R.drawable.ic_doc_file);
            iv.setColorFilter(tint);
            iconBox.addView(iv);
            card.addView(iconBox);
        }

        // File Name + Size & Timestamp
        LinearLayout col = new LinearLayout(this);
        col.setLayoutParams(new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
        ));
        col.setOrientation(LinearLayout.VERTICAL);

        TextView nameTv = new TextView(this);
        nameTv.setText(LocaleHelper.localizeDigits(item.displayName, isFa));
        nameTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        nameTv.setTypeface(null, android.graphics.Typeface.BOLD);
        nameTv.setTextColor(getColor(R.color.liva_text_primary));
        nameTv.setMaxLines(2);
        nameTv.setEllipsize(TextUtils.TruncateAt.END);
        nameTv.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        col.addView(nameTv);

        String meta = FileUtils.formatFileSize(this, item.sizeBytes)
                + " • " + DateTimeUtils.formatTimestampDateTime(this, item.createdAt);
        TextView metaTv = new TextView(this);
        metaTv.setText(meta);
        metaTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        metaTv.setTextColor(getColor(R.color.liva_text_secondary));
        metaTv.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        mLp.topMargin = UiStyleUtils.dp(this, 3);
        metaTv.setLayoutParams(mLp);
        col.addView(metaTv);

        card.addView(col);

        // 3-Dot Action Menu (Open Externally / Rename / Delete)
        ImageButton moreBtn = new ImageButton(this);
        int sz = UiStyleUtils.dp(this, 34);
        LinearLayout.LayoutParams moreLp = new LinearLayout.LayoutParams(sz, sz);
        moreLp.setMarginStart(UiStyleUtils.dp(this, 6));
        moreBtn.setLayoutParams(moreLp);
        moreBtn.setBackgroundResource(R.drawable.bg_icon_circle);
        moreBtn.setImageResource(R.drawable.ic_more_vert);
        moreBtn.setContentDescription(getString(R.string.action_more));
        int p = UiStyleUtils.dp(this, 6);
        moreBtn.setPadding(p, p, p, p);
        moreBtn.setOnClickListener(anchor -> showFileOptionsMenu(anchor, item));
        card.addView(moreBtn);

        return card;
    }

    private void showFileOptionsMenu(View anchor, CourseFileItem item) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenu().add(0, 1, 0, R.string.course_file_open_external);
        popup.getMenu().add(0, 2, 1, R.string.course_file_rename);
        popup.getMenu().add(0, 3, 2, R.string.action_delete);
        popup.setOnMenuItemClickListener(mi -> {
            int id = mi.getItemId();
            if (id == 1) {
                openInExternalViewer(item);
                return true;
            } else if (id == 2) {
                showRenameDialog(item);
                return true;
            } else if (id == 3) {
                UiStyleUtils.confirmDeleteIfNeeded(this, item.displayName, () -> {
                    repository.deleteCourseFile(item.id);
                    Toast.makeText(this, R.string.course_file_deleted, Toast.LENGTH_SHORT).show();
                    renderFiles();
                });
                return true;
            }
            return false;
        });
        popup.show();
    }

    private void handleOpenItem(CourseFileItem item) {
        if (FileUtils.isImagePreviewable(item.mimeType, item.displayName)) {
            Bitmap fullBmp = decodeSampledBitmap(item.storedPath, 1080, 1440);
            if (fullBmp != null) {
                showImagePreviewDialog(item, fullBmp);
                return;
            }
        } else if (FileUtils.isTextPreviewable(item.mimeType, item.displayName)) {
            String snippet = readTextSnippet(item.storedPath);
            if (snippet != null) {
                showTextPreviewDialog(item, snippet);
                return;
            }
        }
        openInExternalViewer(item);
    }

    private void showImagePreviewDialog(CourseFileItem item, Bitmap bmp) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        int pad = UiStyleUtils.dp(this, 16);
        wrap.setPadding(pad, pad, pad, pad);

        ImageView iv = new ImageView(this);
        LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                UiStyleUtils.dp(this, 360)
        );
        iv.setLayoutParams(ivLp);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setImageBitmap(bmp);
        wrap.addView(iv);

        new AlertDialog.Builder(this, R.style.Theme_Liva_Dialog)
                .setTitle(item.displayName)
                .setView(wrap)
                .setNeutralButton(R.string.course_file_open_external, (d, w) -> openInExternalViewer(item))
                .setPositiveButton(R.string.action_close, null)
                .show();
    }

    private void showTextPreviewDialog(CourseFileItem item, String text) {
        ScrollView sv = new ScrollView(this);
        int pad = UiStyleUtils.dp(this, 18);
        sv.setPadding(pad, pad, pad, pad);
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        tv.setTextColor(getColor(R.color.liva_text_primary));
        sv.addView(tv);

        new AlertDialog.Builder(this, R.style.Theme_Liva_Dialog)
                .setTitle(item.displayName)
                .setView(sv)
                .setNeutralButton(R.string.course_file_open_external, (d, w) -> openInExternalViewer(item))
                .setPositiveButton(R.string.action_close, null)
                .show();
    }

    private void showRenameDialog(CourseFileItem item) {
        LinearLayout wrap = new LinearLayout(this);
        int pad = UiStyleUtils.dp(this, 20);
        wrap.setPadding(pad, UiStyleUtils.dp(this, 12), pad, UiStyleUtils.dp(this, 4));

        EditText et = new EditText(this);
        et.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                UiStyleUtils.dp(this, 44)
        ));
        et.setBackgroundResource(R.drawable.bg_input);
        int inPad = UiStyleUtils.dp(this, 12);
        et.setPaddingRelative(inPad, 0, inPad, 0);
        et.setText(item.displayName);
        et.setTextColor(getColor(R.color.liva_text_primary));
        et.setSingleLine(true);
        wrap.addView(et);

        new AlertDialog.Builder(this, R.style.Theme_Liva_Dialog)
                .setTitle(R.string.course_file_rename_title)
                .setView(wrap)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_save, (d, w) -> {
                    String nextName = et.getText().toString().trim();
                    if (!nextName.isEmpty()) {
                        repository.renameCourseFile(item.id, nextName);
                        Toast.makeText(this, R.string.course_file_renamed, Toast.LENGTH_SHORT).show();
                        renderFiles();
                    }
                })
                .show();
    }

    private void openInExternalViewer(CourseFileItem item) {
        File file = new File(item.storedPath);
        if (!file.exists()) {
            Toast.makeText(this, R.string.course_file_no_viewer, Toast.LENGTH_SHORT).show();
            return;
        }
        Uri contentUri = CourseFileProvider.buildUriForVaultFile(file);
        String mime = TextUtils.isEmpty(item.mimeType) ? "*/*" : item.mimeType;

        Intent viewIntent = new Intent(Intent.ACTION_VIEW);
        viewIntent.setDataAndType(contentUri, mime);
        viewIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(viewIntent);
        } catch (Exception e) {
            Toast.makeText(this, R.string.course_file_no_viewer, Toast.LENGTH_SHORT).show();
        }
    }

    private static Bitmap decodeSampledBitmap(String path, int reqWidth, int reqHeight) {
        if (TextUtils.isEmpty(path)) {
            return null;
        }
        File f = new File(path);
        if (!f.exists()) {
            return null;
        }
        try {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, opts);
            if (opts.outWidth <= 0 || opts.outHeight <= 0) {
                return null;
            }
            int inSampleSize = 1;
            while ((opts.outHeight / inSampleSize) > reqHeight * 2
                    || (opts.outWidth / inSampleSize) > reqWidth * 2) {
                inSampleSize *= 2;
            }
            opts.inJustDecodeBounds = false;
            opts.inSampleSize = inSampleSize;
            return BitmapFactory.decodeFile(path, opts);
        } catch (Exception e) {
            return null;
        }
    }

    private static String readTextSnippet(String path) {
        File f = new File(path);
        if (!f.exists()) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            char[] buf = new char[4096];
            int total = 0;
            int n;
            while ((n = br.read(buf)) > 0 && total < 16_384) {
                sb.append(buf, 0, n);
                total += n;
            }
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }
}
