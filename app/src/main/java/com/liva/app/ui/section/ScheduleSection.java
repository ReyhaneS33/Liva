package com.liva.app.ui.section;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.liva.app.R;
import com.liva.app.data.LivaRepository;
import com.liva.app.model.CourseClassItem;
import com.liva.app.ui.MainActivity;
import com.liva.app.ui.dialog.ClassFormDialog;
import com.liva.app.util.DateTimeUtils;
import com.liva.app.util.LocaleHelper;
import com.liva.app.util.UiStyleUtils;

import java.util.List;

/**
 * Weekly University Class Schedule ("برنامه هفتگی") section controller:
 * - Day-of-week filter chips (All Days, Saturday..Friday)
 * - Displays Course Name, Day of Week, Professor Name, Time, Building, Room Number,
 *   Professor ID (tap to copy), Channel/Group Link (tap to open), and 3-dot Edit/Delete menu.
 */
public final class ScheduleSection {

    private static final int FILTER_ALL_DAYS = -1;

    private final MainActivity activity;
    private final LinearLayout containerDayChips;
    private final LinearLayout containerScheduleList;
    private final View viewEmpty;

    private int selectedDayFilter = FILTER_ALL_DAYS;

    public ScheduleSection(MainActivity activity, View root) {
        this.activity = activity;
        this.containerDayChips = root.findViewById(R.id.container_schedule_day_chips);
        this.containerScheduleList = root.findViewById(R.id.container_schedule_list);
        this.viewEmpty = root.findViewById(R.id.view_schedule_empty);

        buildDayChips();
    }

    public void openNewClassDialog() {
        ClassFormDialog.show(activity, null, selectedDayFilter, activity::refreshAllSections);
    }

    public void refresh() {
        buildDayChips();
        renderClasses();
    }

    private void buildDayChips() {
        containerDayChips.removeAllViews();

        TextView allChip = UiStyleUtils.buildFilterChip(
                activity,
                activity.getString(R.string.schedule_all_days),
                selectedDayFilter == FILTER_ALL_DAYS
        );
        allChip.setOnClickListener(v -> {
            selectedDayFilter = FILTER_ALL_DAYS;
            buildDayChips();
            renderClasses();
        });
        containerDayChips.addView(allChip);

        for (int dayIdx = 0; dayIdx < 7; dayIdx++) {
            final int targetDay = dayIdx;
            TextView dayChip = UiStyleUtils.buildFilterChip(
                    activity,
                    LocaleHelper.getClassDayLabel(activity, dayIdx),
                    selectedDayFilter == targetDay
            );
            dayChip.setOnClickListener(v -> {
                selectedDayFilter = targetDay;
                buildDayChips();
                renderClasses();
            });
            containerDayChips.addView(dayChip);
        }
    }

    private void renderClasses() {
        containerScheduleList.removeAllViews();
        List<CourseClassItem> items = LivaRepository.getInstance(activity)
                .getCourseClasses(selectedDayFilter);

        if (items.isEmpty()) {
            viewEmpty.setVisibility(View.VISIBLE);
            return;
        }
        viewEmpty.setVisibility(View.GONE);

        boolean isFa = LocaleHelper.isPersian(activity);
        int lastDay = -99;

        for (CourseClassItem item : items) {
            if (selectedDayFilter == FILTER_ALL_DAYS && item.dayOfWeek != lastDay) {
                lastDay = item.dayOfWeek;
                TextView dayHeader = new TextView(activity);
                dayHeader.setText(LocaleHelper.getClassDayLabel(activity, lastDay));
                dayHeader.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
                dayHeader.setTypeface(null, android.graphics.Typeface.BOLD);
                dayHeader.setTextColor(activity.getColor(R.color.liva_primary));
                dayHeader.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
                LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );
                hLp.topMargin = containerScheduleList.getChildCount() == 0
                        ? 0
                        : UiStyleUtils.dp(activity, 10);
                hLp.bottomMargin = UiStyleUtils.dp(activity, 6);
                dayHeader.setLayoutParams(hLp);
                containerScheduleList.addView(dayHeader);
            }
            containerScheduleList.addView(buildClassCard(item, isFa));
        }
    }

    private View buildClassCard(CourseClassItem item, boolean isFa) {
        int accentColor = UiStyleUtils.getAvatarColor(item.colorIndex);

        LinearLayout card = new LinearLayout(activity);
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        cardLp.bottomMargin = UiStyleUtils.dp(activity, 10);
        card.setLayoutParams(cardLp);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setBackgroundResource(R.drawable.bg_card_clickable);
        int pad = UiStyleUtils.dp(activity, 14);
        card.setPaddingRelative(pad, pad, UiStyleUtils.dp(activity, 10), pad);
        card.setOnClickListener(v -> openEditClassDialog(item));

        // Vertical colored rounded bar
        View accentBar = new View(activity);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                UiStyleUtils.dp(activity, 4.5f),
                LinearLayout.LayoutParams.MATCH_PARENT
        );
        barLp.setMarginEnd(UiStyleUtils.dp(activity, 12));
        accentBar.setLayoutParams(barLp);
        accentBar.setMinimumHeight(UiStyleUtils.dp(activity, 56));
        accentBar.setBackground(UiStyleUtils.makeRoundedRect(activity, accentColor, 4f, 0));
        card.addView(accentBar);

        LinearLayout col = new LinearLayout(activity);
        col.setLayoutParams(new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
        ));
        col.setOrientation(LinearLayout.VERTICAL);

        // Course Name + Time Range Badge
        LinearLayout topRow = new LinearLayout(activity);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView titleTv = new TextView(activity);
        titleTv.setLayoutParams(new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
        ));
        titleTv.setText(LocaleHelper.localizeDigits(item.courseName, isFa));
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        titleTv.setTypeface(null, android.graphics.Typeface.BOLD);
        titleTv.setTextColor(activity.getColor(R.color.liva_text_primary));
        titleTv.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        topRow.addView(titleTv);

        String timeRange = DateTimeUtils.formatTime(activity, item.startTime)
                + " – "
                + DateTimeUtils.formatTime(activity, item.endTime);
        TextView timeBadge = new TextView(activity);
        timeBadge.setText(timeRange);
        timeBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        timeBadge.setTextColor(accentColor);
        timeBadge.setTypeface(null, android.graphics.Typeface.BOLD);
        timeBadge.setPaddingRelative(
                UiStyleUtils.dp(activity, 8),
                UiStyleUtils.dp(activity, 3),
                UiStyleUtils.dp(activity, 8),
                UiStyleUtils.dp(activity, 3)
        );
        timeBadge.setBackground(UiStyleUtils.makeRoundedRect(activity, (accentColor & 0x00FFFFFF) | 0x1E000000, 8f, 0));
        topRow.addView(timeBadge);

        col.addView(topRow);

        // Professor Name
        if (!TextUtils.isEmpty(item.professorName)) {
            col.addView(buildDetailLine(
                    activity.getString(R.string.class_prof_fmt,
                            LocaleHelper.localizeDigits(item.professorName, isFa))
            ));
        }

        // Building & Room Number
        boolean hasBldg = !TextUtils.isEmpty(item.building);
        boolean hasRoom = !TextUtils.isEmpty(item.roomNumber);
        if (hasBldg && hasRoom) {
            col.addView(buildDetailLine(
                    activity.getString(R.string.class_location_fmt,
                            LocaleHelper.localizeDigits(item.building, isFa),
                            LocaleHelper.localizeDigits(item.roomNumber, isFa))
            ));
        } else if (hasBldg) {
            col.addView(buildDetailLine(
                    activity.getString(R.string.class_building_only_fmt,
                            LocaleHelper.localizeDigits(item.building, isFa))
            ));
        } else if (hasRoom) {
            col.addView(buildDetailLine(
                    activity.getString(R.string.class_room_only_fmt,
                            LocaleHelper.localizeDigits(item.roomNumber, isFa))
            ));
        }

        // Professor ID + Channel/Group Link pills
        boolean hasProfId = !TextUtils.isEmpty(item.professorId);
        boolean hasLink = !TextUtils.isEmpty(item.channelLink);
        if (hasProfId || hasLink) {
            LinearLayout actionRow = new LinearLayout(activity);
            LinearLayout.LayoutParams actLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            actLp.topMargin = UiStyleUtils.dp(activity, 8);
            actionRow.setLayoutParams(actLp);
            actionRow.setOrientation(LinearLayout.HORIZONTAL);
            actionRow.setGravity(Gravity.CENTER_VERTICAL);

            if (hasProfId) {
                TextView idPill = new TextView(activity);
                idPill.setText(activity.getString(R.string.class_prof_id_chip, item.professorId));
                idPill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
                idPill.setTextColor(activity.getColor(R.color.liva_text_primary));
                idPill.setBackgroundResource(R.drawable.bg_chip_unselected);
                idPill.setPaddingRelative(
                        UiStyleUtils.dp(activity, 10),
                        UiStyleUtils.dp(activity, 4),
                        UiStyleUtils.dp(activity, 10),
                        UiStyleUtils.dp(activity, 4)
                );
                LinearLayout.LayoutParams idLp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );
                idLp.setMarginEnd(UiStyleUtils.dp(activity, 8));
                idPill.setLayoutParams(idLp);
                idPill.setOnClickListener(v -> copyProfessorId(item.professorId));
                actionRow.addView(idPill);
            }

            if (hasLink) {
                LinearLayout linkPill = new LinearLayout(activity);
                linkPill.setOrientation(LinearLayout.HORIZONTAL);
                linkPill.setGravity(Gravity.CENTER_VERTICAL);
                linkPill.setBackgroundResource(R.drawable.bg_badge_soft);
                linkPill.setPaddingRelative(
                        UiStyleUtils.dp(activity, 10),
                        UiStyleUtils.dp(activity, 4),
                        UiStyleUtils.dp(activity, 10),
                        UiStyleUtils.dp(activity, 4)
                );

                ImageView linkIcon = new ImageView(activity);
                int icSz = UiStyleUtils.dp(activity, 14);
                LinearLayout.LayoutParams icLp = new LinearLayout.LayoutParams(icSz, icSz);
                icLp.setMarginEnd(UiStyleUtils.dp(activity, 5));
                linkIcon.setLayoutParams(icLp);
                linkIcon.setImageResource(R.drawable.ic_link);
                linkIcon.setColorFilter(activity.getColor(R.color.liva_on_primary_container));
                linkPill.addView(linkIcon);

                TextView linkTv = new TextView(activity);
                linkTv.setText(R.string.class_open_link_chip);
                linkTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
                linkTv.setTypeface(null, android.graphics.Typeface.BOLD);
                linkTv.setTextColor(activity.getColor(R.color.liva_on_primary_container));
                linkPill.addView(linkTv);

                linkPill.setOnClickListener(v -> openChannelLink(item.channelLink));
                actionRow.addView(linkPill);
            }

            col.addView(actionRow);
        }

        card.addView(col);

        // 3-Dot More Options Menu (Edit / Delete)
        ImageButton moreBtn = UiStyleUtils.buildMoreOptionsButton(
                activity,
                () -> openEditClassDialog(item),
                () -> UiStyleUtils.confirmDeleteIfNeeded(activity, item.courseName, () -> {
                    LivaRepository.getInstance(activity).deleteCourseClass(item.id);
                    Toast.makeText(activity, R.string.class_deleted, Toast.LENGTH_SHORT).show();
                    activity.refreshAllSections();
                })
        );
        card.addView(moreBtn);

        return card;
    }

    private TextView buildDetailLine(String text) {
        TextView tv = new TextView(activity);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        tv.setTextColor(activity.getColor(R.color.liva_text_secondary));
        tv.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.topMargin = UiStyleUtils.dp(activity, 4);
        tv.setLayoutParams(lp);
        return tv;
    }

    private void openEditClassDialog(CourseClassItem item) {
        ClassFormDialog.show(activity, item, item.dayOfWeek, activity::refreshAllSections);
    }

    private void copyProfessorId(String profId) {
        ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("Professor ID", profId));
            Toast.makeText(activity, R.string.class_prof_id_copied, Toast.LENGTH_SHORT).show();
        }
    }

    private void openChannelLink(String rawLink) {
        if (TextUtils.isEmpty(rawLink)) {
            return;
        }
        String normalized = rawLink.trim();
        if (normalized.startsWith("@")) {
            normalized = "https://t.me/" + normalized.substring(1);
        } else if (!normalized.startsWith("http://") && !normalized.startsWith("https://")) {
            normalized = "https://" + normalized;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(normalized));
            activity.startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(activity, R.string.class_link_invalid, Toast.LENGTH_SHORT).show();
        }
    }
}
