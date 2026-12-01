package com.liva.app.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.animation.AnimationUtils;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.liva.app.R;
import com.liva.app.data.LivaRepository;
import com.liva.app.data.UserPreferences;
import com.liva.app.model.UserProfile;
import com.liva.app.ui.section.CalendarSection;
import com.liva.app.ui.section.FilesSection;
import com.liva.app.ui.section.HomeSection;
import com.liva.app.ui.section.NotesSection;
import com.liva.app.ui.section.TasksSection;
import com.liva.app.util.UiStyleUtils;

/**
 * Primary host Activity for Liva's 5 bottom-navigation sections plus Profile and Settings access.
 */
public class MainActivity extends BaseActivity {

    public static final String EXTRA_INITIAL_TAB = "extra_initial_tab";
    private static final String STATE_SELECTED_TAB = "state_selected_tab";
    private static final int REQ_PICK_DOCUMENT = 601;

    public static final int TAB_HOME = 0;
    public static final int TAB_TASKS = 1;
    public static final int TAB_NOTES = 2;
    public static final int TAB_CALENDAR = 3;
    public static final int TAB_FILES = 4;

    private TextView tvTopTitle;
    private TextView tvTopSubtitle;
    private TextView btnTopProfile;
    private ImageButton fabMain;

    private View[] sectionViews;
    private FrameLayout[] navPills;
    private ImageView[] navIcons;
    private TextView[] navLabels;

    private HomeSection homeSection;
    private TasksSection tasksSection;
    private NotesSection notesSection;
    private CalendarSection calendarSection;
    private FilesSection filesSection;

    private int activeTab = TAB_HOME;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        LivaRepository.getInstance(this).ensureStarterDataIfNeeded(this);

        tvTopTitle = findViewById(R.id.tv_topbar_title);
        tvTopSubtitle = findViewById(R.id.tv_topbar_subtitle);
        btnTopProfile = findViewById(R.id.btn_top_profile);
        fabMain = findViewById(R.id.fab_main);

        btnTopProfile.setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class)));
        findViewById(R.id.btn_top_settings).setOnClickListener(v ->
                startActivity(new Intent(this, SettingsActivity.class)));

        View viewHome = findViewById(R.id.view_section_home);
        View viewTasks = findViewById(R.id.view_section_tasks);
        View viewNotes = findViewById(R.id.view_section_notes);
        View viewCalendar = findViewById(R.id.view_section_calendar);
        View viewFiles = findViewById(R.id.view_section_files);

        sectionViews = new View[]{viewHome, viewTasks, viewNotes, viewCalendar, viewFiles};

        navPills = new FrameLayout[]{
                findViewById(R.id.nav_pill_home),
                findViewById(R.id.nav_pill_tasks),
                findViewById(R.id.nav_pill_notes),
                findViewById(R.id.nav_pill_calendar),
                findViewById(R.id.nav_pill_files)
        };
        navIcons = new ImageView[]{
                findViewById(R.id.nav_icon_home),
                findViewById(R.id.nav_icon_tasks),
                findViewById(R.id.nav_icon_notes),
                findViewById(R.id.nav_icon_calendar),
                findViewById(R.id.nav_icon_files)
        };
        navLabels = new TextView[]{
                findViewById(R.id.nav_label_home),
                findViewById(R.id.nav_label_tasks),
                findViewById(R.id.nav_label_notes),
                findViewById(R.id.nav_label_calendar),
                findViewById(R.id.nav_label_files)
        };

        homeSection = new HomeSection(this, viewHome);
        tasksSection = new TasksSection(this, viewTasks);
        notesSection = new NotesSection(this, viewNotes);
        calendarSection = new CalendarSection(this, viewCalendar);
        filesSection = new FilesSection(this, viewFiles);

        findViewById(R.id.nav_item_home).setOnClickListener(v -> switchTab(TAB_HOME));
        findViewById(R.id.nav_item_tasks).setOnClickListener(v -> switchTab(TAB_TASKS));
        findViewById(R.id.nav_item_notes).setOnClickListener(v -> switchTab(TAB_NOTES));
        findViewById(R.id.nav_item_calendar).setOnClickListener(v -> switchTab(TAB_CALENDAR));
        findViewById(R.id.nav_item_files).setOnClickListener(v -> switchTab(TAB_FILES));

        fabMain.setOnClickListener(v -> handleFabClick());

        int startTab = TAB_HOME;
        if (savedInstanceState != null) {
            startTab = savedInstanceState.getInt(STATE_SELECTED_TAB, TAB_HOME);
        } else if (getIntent() != null) {
            startTab = getIntent().getIntExtra(EXTRA_INITIAL_TAB, TAB_HOME);
        }
        switchTabInternal(startTab, false);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isFinishing()) {
            updateTopProfileBadge();
            refreshAllSections();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_SELECTED_TAB, activeTab);
    }

    public void switchTab(int tabIndex) {
        if (tabIndex < 0 || tabIndex >= sectionViews.length) {
            return;
        }
        if (tabIndex == activeTab) {
            return;
        }
        switchTabInternal(tabIndex, true);
    }

    private void switchTabInternal(int tabIndex, boolean animate) {
        activeTab = tabIndex;

        for (int i = 0; i < sectionViews.length; i++) {
            boolean selected = (i == tabIndex);
            sectionViews[i].setVisibility(selected ? View.VISIBLE : View.GONE);
            if (selected && animate) {
                sectionViews[i].startAnimation(
                        AnimationUtils.loadAnimation(this, R.anim.fade_slide_in));
            }

            if (selected) {
                navPills[i].setBackgroundResource(R.drawable.bg_nav_pill);
                navIcons[i].setColorFilter(getColor(R.color.liva_on_primary_container));
                navLabels[i].setTextColor(getColor(R.color.liva_primary));
                navLabels[i].setTypeface(null, android.graphics.Typeface.BOLD);
            } else {
                navPills[i].setBackground(null);
                navIcons[i].setColorFilter(getColor(R.color.liva_text_secondary));
                navLabels[i].setTextColor(getColor(R.color.liva_text_secondary));
                navLabels[i].setTypeface(null, android.graphics.Typeface.NORMAL);
            }
        }

        switch (tabIndex) {
            case TAB_TASKS:
                tvTopTitle.setText(R.string.nav_tasks);
                tvTopSubtitle.setText(R.string.tasks_header_subtitle);
                fabMain.setVisibility(View.VISIBLE);
                tasksSection.refresh();
                break;
            case TAB_NOTES:
                tvTopTitle.setText(R.string.nav_notes);
                tvTopSubtitle.setText(R.string.notes_header_subtitle);
                fabMain.setVisibility(View.VISIBLE);
                notesSection.refresh();
                break;
            case TAB_CALENDAR:
                tvTopTitle.setText(R.string.nav_calendar);
                tvTopSubtitle.setText(R.string.calendar_header_subtitle);
                fabMain.setVisibility(View.VISIBLE);
                calendarSection.refresh();
                break;
            case TAB_FILES:
                tvTopTitle.setText(R.string.nav_files);
                tvTopSubtitle.setText(R.string.files_header_subtitle);
                fabMain.setVisibility(View.VISIBLE);
                filesSection.refresh();
                break;
            case TAB_HOME:
            default:
                tvTopTitle.setText(R.string.app_name);
                tvTopSubtitle.setText(R.string.app_tagline);
                fabMain.setVisibility(View.GONE);
                homeSection.refresh(true);
                break;
        }
    }

    private void handleFabClick() {
        switch (activeTab) {
            case TAB_TASKS:
                tasksSection.openNewTaskDialog();
                break;
            case TAB_NOTES:
                notesSection.openNewNote();
                break;
            case TAB_CALENDAR:
                calendarSection.openNewEventDialog();
                break;
            case TAB_FILES:
                launchSystemFilePicker();
                break;
            default:
                break;
        }
    }

    public void launchSystemFilePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivityForResult(intent, REQ_PICK_DOCUMENT);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_DOCUMENT && resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();
            if (uri != null) {
                try {
                    LivaRepository.getInstance(this).importFileFromUri(uri);
                    Toast.makeText(this, R.string.file_imported, Toast.LENGTH_SHORT).show();
                    refreshAllSections();
                } catch (Exception e) {
                    Toast.makeText(this, R.string.file_import_error, Toast.LENGTH_SHORT).show();
                }
            }
        }
    }

    public void refreshAllSections() {
        updateTopProfileBadge();
        homeSection.refresh(false);
        tasksSection.refresh();
        notesSection.refresh();
        calendarSection.refresh();
        filesSection.refresh();
    }

    private void updateTopProfileBadge() {
        UserProfile profile = new UserPreferences(this).getUserProfile();
        btnTopProfile.setText(profile.getInitials(getString(R.string.app_name)));
        btnTopProfile.setBackground(UiStyleUtils.makeCircle(
                UiStyleUtils.getAvatarColor(profile.avatarColorIndex), 0, 0));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (activeTab != TAB_HOME) {
            switchTab(TAB_HOME);
        } else {
            super.onBackPressed();
        }
    }
}
