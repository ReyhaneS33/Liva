package com.liva.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import com.liva.app.R;
import com.liva.app.data.LivaRepository;
import com.liva.app.data.UserPreferences;
import com.liva.app.model.UserProfile;
import com.liva.app.notification.NotificationHelper;
import com.liva.app.ui.section.HomeSection;
import com.liva.app.ui.section.NotesSection;
import com.liva.app.ui.section.ScheduleSection;
import com.liva.app.ui.section.TasksSection;
import com.liva.app.util.UiStyleUtils;

/**
 * Primary workspace host activity managing Liva's 4 core bottom-navigation tabs:
 * Home (with embedded Calendar), Tasks, Notes, and Weekly Class Schedule,
 * plus top-bar access to Personal Profile and Application Settings.
 */
public class MainActivity extends BaseActivity {

    public static final String EXTRA_INITIAL_TAB = "extra_initial_tab";

    public static final int TAB_HOME = 0;
    public static final int TAB_TASKS = 1;
    public static final int TAB_NOTES = 2;
    public static final int TAB_SCHEDULE = 3;

    private static final String STATE_ACTIVE_TAB = "state_active_tab";

    private LivaRepository repository;
    private UserPreferences prefs;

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
    private ScheduleSection scheduleSection;

    private int activeTab = TAB_HOME;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        NotificationHelper.ensureChannel(this);

        repository = LivaRepository.getInstance(this);
        repository.ensureStarterDataIfNeeded(this);
        prefs = new UserPreferences(this);

        bindTopBarAndNav();
        initSectionControllers();

        int initialTab = TAB_HOME;
        if (savedInstanceState != null) {
            initialTab = savedInstanceState.getInt(STATE_ACTIVE_TAB, TAB_HOME);
        } else if (getIntent() != null) {
            initialTab = getIntent().getIntExtra(EXTRA_INITIAL_TAB, TAB_HOME);
        }
        selectTab(initialTab);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent != null && intent.hasExtra(EXTRA_INITIAL_TAB)) {
            selectTab(intent.getIntExtra(EXTRA_INITIAL_TAB, TAB_HOME));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshTopBarProfileAvatar();
        refreshAllSections();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_ACTIVE_TAB, activeTab);
    }

    private void bindTopBarAndNav() {
        tvTopTitle = findViewById(R.id.tv_topbar_title);
        tvTopSubtitle = findViewById(R.id.tv_topbar_subtitle);
        btnTopProfile = findViewById(R.id.btn_top_profile);
        ImageButton btnTopSettings = findViewById(R.id.btn_top_settings);
        fabMain = findViewById(R.id.fab_main);

        btnTopProfile.setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class)));
        btnTopSettings.setOnClickListener(v ->
                startActivity(new Intent(this, SettingsActivity.class)));

        sectionViews = new View[]{
                findViewById(R.id.view_section_home),
                findViewById(R.id.view_section_tasks),
                findViewById(R.id.view_section_notes),
                findViewById(R.id.view_section_schedule)
        };

        navPills = new FrameLayout[]{
                findViewById(R.id.nav_pill_home),
                findViewById(R.id.nav_pill_tasks),
                findViewById(R.id.nav_pill_notes),
                findViewById(R.id.nav_pill_schedule)
        };

        navIcons = new ImageView[]{
                findViewById(R.id.nav_icon_home),
                findViewById(R.id.nav_icon_tasks),
                findViewById(R.id.nav_icon_notes),
                findViewById(R.id.nav_icon_schedule)
        };

        navLabels = new TextView[]{
                findViewById(R.id.nav_label_home),
                findViewById(R.id.nav_label_tasks),
                findViewById(R.id.nav_label_notes),
                findViewById(R.id.nav_label_schedule)
        };

        int[] navIds = {
                R.id.nav_item_home,
                R.id.nav_item_tasks,
                R.id.nav_item_notes,
                R.id.nav_item_schedule
        };
        for (int i = 0; i < navIds.length; i++) {
            final int tabIdx = i;
            findViewById(navIds[i]).setOnClickListener(v -> selectTab(tabIdx));
        }

        fabMain.setOnClickListener(v -> handleFabClick());
    }

    private void initSectionControllers() {
        homeSection = new HomeSection(this, sectionViews[TAB_HOME]);
        tasksSection = new TasksSection(this, sectionViews[TAB_TASKS]);
        notesSection = new NotesSection(this, sectionViews[TAB_NOTES]);
        scheduleSection = new ScheduleSection(this, sectionViews[TAB_SCHEDULE]);
    }

    public void selectTab(int tabIndex) {
        if (tabIndex < TAB_HOME || tabIndex > TAB_SCHEDULE) {
            tabIndex = TAB_HOME;
        }
        activeTab = tabIndex;

        for (int i = 0; i < sectionViews.length; i++) {
            boolean selected = (i == activeTab);
            sectionViews[i].setVisibility(selected ? View.VISIBLE : View.GONE);

            if (selected) {
                navPills[i].setBackgroundResource(R.drawable.bg_nav_pill);
                navIcons[i].setColorFilter(getColor(R.color.liva_primary));
                navLabels[i].setTextColor(getColor(R.color.liva_primary));
                navLabels[i].setTypeface(null, android.graphics.Typeface.BOLD);
            } else {
                navPills[i].setBackground(null);
                navIcons[i].setColorFilter(getColor(R.color.liva_text_secondary));
                navLabels[i].setTextColor(getColor(R.color.liva_text_secondary));
                navLabels[i].setTypeface(null, android.graphics.Typeface.NORMAL);
            }
        }

        updateTopBarForTab(activeTab);
        refreshActiveSection(activeTab);
    }

    private void updateTopBarForTab(int tab) {
        switch (tab) {
            case TAB_TASKS:
                tvTopTitle.setText(R.string.nav_tasks);
                tvTopSubtitle.setText(R.string.tasks_header_subtitle);
                fabMain.setVisibility(View.VISIBLE);
                fabMain.setImageResource(R.drawable.ic_add);
                break;
            case TAB_NOTES:
                tvTopTitle.setText(R.string.nav_notes);
                tvTopSubtitle.setText(R.string.notes_header_subtitle);
                fabMain.setVisibility(View.VISIBLE);
                fabMain.setImageResource(R.drawable.ic_add);
                break;
            case TAB_SCHEDULE:
                tvTopTitle.setText(R.string.nav_schedule);
                tvTopSubtitle.setText(R.string.schedule_header_subtitle);
                fabMain.setVisibility(View.VISIBLE);
                fabMain.setImageResource(R.drawable.ic_add);
                break;
            case TAB_HOME:
            default:
                tvTopTitle.setText(R.string.app_name);
                tvTopSubtitle.setText(R.string.app_tagline);
                fabMain.setVisibility(View.GONE);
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
            case TAB_SCHEDULE:
                scheduleSection.openNewClassDialog();
                break;
            default:
                break;
        }
    }

    private void refreshActiveSection(int tab) {
        switch (tab) {
            case TAB_TASKS:
                tasksSection.refresh();
                break;
            case TAB_NOTES:
                notesSection.refresh();
                break;
            case TAB_SCHEDULE:
                scheduleSection.refresh();
                break;
            case TAB_HOME:
            default:
                homeSection.refresh();
                break;
        }
    }

    public void refreshAllSections() {
        if (homeSection != null) {
            homeSection.refresh();
        }
        if (tasksSection != null) {
            tasksSection.refresh();
        }
        if (notesSection != null) {
            notesSection.refresh();
        }
        if (scheduleSection != null) {
            scheduleSection.refresh();
        }
    }

    private void refreshTopBarProfileAvatar() {
        UserProfile profile = prefs.getUserProfile();
        String initials = profile.getInitials(getString(R.string.profile_default_name));
        btnTopProfile.setText(initials);
        int color = UiStyleUtils.getAvatarColor(profile.avatarColorIndex);
        btnTopProfile.setBackground(UiStyleUtils.makeCircle(color, 0, 0));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (activeTab != TAB_HOME) {
            selectTab(TAB_HOME);
            return;
        }
        super.onBackPressed();
    }

    public void onQuickCreateTask() {
        selectTab(TAB_TASKS);
        tasksSection.openNewTaskDialog();
    }

    public void onQuickCreateNote() {
        notesSection.openNewNote();
    }

    public void onQuickCreateClass() {
        selectTab(TAB_SCHEDULE);
        scheduleSection.openNewClassDialog();
    }
}
