package com.liva.app.ui.section;

import android.content.Intent;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.liva.app.R;
import com.liva.app.data.LivaRepository;
import com.liva.app.model.CourseFolderSummary;
import com.liva.app.ui.CourseFilesActivity;
import com.liva.app.ui.MainActivity;
import com.liva.app.util.LocaleHelper;
import com.liva.app.util.UiStyleUtils;

import java.util.List;

/**
 * Course Files ("فایل‌ها") section controller:
 * Lists every course entered in Weekly Schedule in exact schedule order
 * (day_of_week ASC, start_time ASC). Tapping a course opens its files & photos.
 */
public final class FilesSection {

    private final MainActivity activity;
    private final LinearLayout containerCourseFolders;
    private final View viewNoCourses;

    public FilesSection(MainActivity activity, View root) {
        this.activity = activity;
        this.containerCourseFolders = root.findViewById(R.id.container_course_folders_list);
        this.viewNoCourses = root.findViewById(R.id.view_files_no_courses);

        View btnGoSchedule = root.findViewById(R.id.btn_files_go_schedule);
        btnGoSchedule.setOnClickListener(v -> activity.selectTab(MainActivity.TAB_SCHEDULE));
    }

    public void refresh() {
        containerCourseFolders.removeAllViews();
        List<CourseFolderSummary> folders = LivaRepository.getInstance(activity)
                .getOrderedCourseFolders(activity);

        if (folders.isEmpty()) {
            viewNoCourses.setVisibility(View.VISIBLE);
            return;
        }
        viewNoCourses.setVisibility(View.GONE);

        boolean isFa = LocaleHelper.isPersian(activity);
        for (CourseFolderSummary folder : folders) {
            containerCourseFolders.addView(buildCourseFolderCard(folder, isFa));
        }
    }

    private View buildCourseFolderCard(CourseFolderSummary folder, boolean isFa) {
        int accentColor = UiStyleUtils.getAvatarColor(folder.colorIndex);

        LinearLayout card = new LinearLayout(activity);
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        cardLp.bottomMargin = UiStyleUtils.dp(activity, 10);
        card.setLayoutParams(cardLp);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card_clickable);
        int pad = UiStyleUtils.dp(activity, 14);
        card.setPaddingRelative(pad, pad, pad, pad);

        // Vertical rounded colored accent bar
        View accentBar = new View(activity);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                UiStyleUtils.dp(activity, 4.5f),
                LinearLayout.LayoutParams.MATCH_PARENT
        );
        barLp.setMarginEnd(UiStyleUtils.dp(activity, 12));
        accentBar.setLayoutParams(barLp);
        accentBar.setMinimumHeight(UiStyleUtils.dp(activity, 48));
        accentBar.setBackground(UiStyleUtils.makeRoundedRect(activity, accentColor, 4f, 0));
        card.addView(accentBar);

        // Folder icon badge
        LinearLayout iconBox = new LinearLayout(activity);
        int boxSz = UiStyleUtils.dp(activity, 42);
        LinearLayout.LayoutParams boxLp = new LinearLayout.LayoutParams(boxSz, boxSz);
        boxLp.setMarginEnd(UiStyleUtils.dp(activity, 12));
        iconBox.setLayoutParams(boxLp);
        iconBox.setGravity(Gravity.CENTER);
        iconBox.setBackground(UiStyleUtils.makeRoundedRect(
                activity, (accentColor & 0x00FFFFFF) | 0x1E000000, 12f, 0));

        ImageView folderIcon = new ImageView(activity);
        int icSz = UiStyleUtils.dp(activity, 22);
        folderIcon.setLayoutParams(new LinearLayout.LayoutParams(icSz, icSz));
        folderIcon.setImageResource(R.drawable.ic_files);
        folderIcon.setColorFilter(accentColor);
        iconBox.addView(folderIcon);
        card.addView(iconBox);

        // Course title + schedule time + professor
        LinearLayout infoCol = new LinearLayout(activity);
        infoCol.setLayoutParams(new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
        ));
        infoCol.setOrientation(LinearLayout.VERTICAL);

        TextView titleTv = new TextView(activity);
        titleTv.setText(LocaleHelper.localizeDigits(folder.courseName, isFa));
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        titleTv.setTypeface(null, android.graphics.Typeface.BOLD);
        titleTv.setTextColor(activity.getColor(R.color.liva_text_primary));
        titleTv.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        infoCol.addView(titleTv);

        TextView scheduleTv = new TextView(activity);
        scheduleTv.setText(folder.scheduleSummary);
        scheduleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        scheduleTv.setTextColor(activity.getColor(R.color.liva_text_secondary));
        scheduleTv.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        LinearLayout.LayoutParams schLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        schLp.topMargin = UiStyleUtils.dp(activity, 3);
        scheduleTv.setLayoutParams(schLp);
        infoCol.addView(scheduleTv);

        if (!TextUtils.isEmpty(folder.professorName)) {
            TextView profTv = new TextView(activity);
            profTv.setText(activity.getString(R.string.class_prof_fmt,
                    LocaleHelper.localizeDigits(folder.professorName, isFa)));
            profTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            profTv.setTextColor(activity.getColor(R.color.liva_text_muted));
            profTv.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
            LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            pLp.topMargin = UiStyleUtils.dp(activity, 2);
            profTv.setLayoutParams(pLp);
            infoCol.addView(profTv);
        }

        card.addView(infoCol);

        // File count badge + chevron
        TextView countBadge = new TextView(activity);
        String countLabel = folder.fileCount == 0
                ? activity.getString(R.string.files_count_zero)
                : activity.getString(R.string.files_count_fmt,
                        LocaleHelper.formatNumber(activity, folder.fileCount));
        countBadge.setText(countLabel);
        countBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        countBadge.setTypeface(null, android.graphics.Typeface.BOLD);
        if (folder.fileCount > 0) {
            countBadge.setTextColor(activity.getColor(R.color.liva_on_primary_container));
            countBadge.setBackgroundResource(R.drawable.bg_badge_soft);
        } else {
            countBadge.setTextColor(activity.getColor(R.color.liva_text_muted));
            countBadge.setBackgroundResource(R.drawable.bg_chip_unselected);
        }
        countBadge.setPaddingRelative(
                UiStyleUtils.dp(activity, 10),
                UiStyleUtils.dp(activity, 4),
                UiStyleUtils.dp(activity, 10),
                UiStyleUtils.dp(activity, 4)
        );
        LinearLayout.LayoutParams cbLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        cbLp.setMarginStart(UiStyleUtils.dp(activity, 8));
        countBadge.setLayoutParams(cbLp);
        card.addView(countBadge);

        card.setOnClickListener(v -> {
            Intent intent = new Intent(activity, CourseFilesActivity.class);
            intent.putExtra(CourseFilesActivity.EXTRA_CLASS_ID, folder.primaryClassId);
            intent.putExtra(CourseFilesActivity.EXTRA_COURSE_KEY, folder.courseKey);
            intent.putExtra(CourseFilesActivity.EXTRA_COURSE_NAME, folder.courseName);
            intent.putExtra(CourseFilesActivity.EXTRA_COURSE_SCHEDULE, folder.scheduleSummary);
            activity.startActivity(intent);
        });

        return card;
    }
}
