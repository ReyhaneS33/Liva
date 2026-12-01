package com.liva.app.ui;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageButton;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import com.liva.app.R;
import com.liva.app.data.LivaRepository;
import com.liva.app.data.UserPreferences;
import com.liva.app.notification.NotificationHelper;
import com.liva.app.util.LocaleHelper;
import com.liva.app.util.UiStyleUtils;

/**
 * Application Settings screen:
 * - Language switcher (Persian RTL / English LTR)
 * - Application Theme switcher (Light / Dark only — System Default removed per user request)
 * - Notification & Reminder toggles + Test notification
 * - Time format, Delete confirmation, First day of week, Data management, About
 */
public class SettingsActivity extends BaseActivity {

    private static final String[] FIRST_DAY_KEYS = {"auto", "sat", "sun", "mon"};

    private UserPreferences prefs;
    private LivaRepository repository;

    private TextView btnLangEn;
    private TextView btnLangFa;
    private TextView btnThemeLight;
    private TextView btnThemeDark;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        prefs = new UserPreferences(this);
        repository = LivaRepository.getInstance(this);

        ImageButton btnBack = findViewById(R.id.btn_settings_back);
        btnBack.setOnClickListener(v -> finish());

        bindLanguageAndThemeControls();
        bindNotificationControls();
        bindGeneralControls();
    }

    private void bindLanguageAndThemeControls() {
        btnLangEn = findViewById(R.id.btn_lang_en);
        btnLangFa = findViewById(R.id.btn_lang_fa);

        btnThemeLight = findViewById(R.id.btn_theme_light);
        btnThemeDark = findViewById(R.id.btn_theme_dark);

        String currentLang = prefs.getLanguage();
        UiStyleUtils.styleChipState(this, btnLangEn, LocaleHelper.LANG_EN.equals(currentLang));
        UiStyleUtils.styleChipState(this, btnLangFa, LocaleHelper.LANG_FA.equals(currentLang));

        String currentTheme = prefs.getTheme();
        UiStyleUtils.styleChipState(this, btnThemeLight, LocaleHelper.THEME_LIGHT.equals(currentTheme));
        UiStyleUtils.styleChipState(this, btnThemeDark, LocaleHelper.THEME_DARK.equals(currentTheme));

        btnLangEn.setOnClickListener(v -> switchLanguage(LocaleHelper.LANG_EN));
        btnLangFa.setOnClickListener(v -> switchLanguage(LocaleHelper.LANG_FA));

        btnThemeLight.setOnClickListener(v -> switchTheme(LocaleHelper.THEME_LIGHT));
        btnThemeDark.setOnClickListener(v -> switchTheme(LocaleHelper.THEME_DARK));
    }

    private void switchLanguage(String newLang) {
        if (newLang.equals(prefs.getLanguage())) {
            return;
        }
        prefs.setLanguage(newLang);
        recreateSmoothly();
    }

    private void switchTheme(String newTheme) {
        if (newTheme.equals(prefs.getTheme())) {
            return;
        }
        prefs.setTheme(newTheme);
        recreateSmoothly();
    }

    private void bindNotificationControls() {
        Switch swEnable = findViewById(R.id.sw_enable_notifications);
        Switch swTaskReminders = findViewById(R.id.sw_task_reminders);
        Switch swEventReminders = findViewById(R.id.sw_event_reminders);
        TextView btnTest = findViewById(R.id.btn_test_notification);

        swEnable.setChecked(prefs.areNotificationsEnabled());
        swTaskReminders.setChecked(prefs.areTaskRemindersEnabled());
        swEventReminders.setChecked(prefs.areEventRemindersEnabled());

        swTaskReminders.setEnabled(prefs.areNotificationsEnabled());
        swEventReminders.setEnabled(prefs.areNotificationsEnabled());

        swEnable.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.setNotificationsEnabled(isChecked);
            swTaskReminders.setEnabled(isChecked);
            swEventReminders.setEnabled(isChecked);
            if (isChecked) {
                requestNotificationPermissionIfNeeded();
                repository.rescheduleAllActiveReminders();
            }
        });

        swTaskReminders.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.setTaskRemindersEnabled(isChecked);
            if (isChecked) {
                repository.rescheduleAllActiveReminders();
            }
        });

        swEventReminders.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.setEventRemindersEnabled(isChecked);
            if (isChecked) {
                repository.rescheduleAllActiveReminders();
            }
        });

        btnTest.setOnClickListener(v -> {
            if (!prefs.areNotificationsEnabled()) {
                Toast.makeText(this, R.string.notif_disabled_toast, Toast.LENGTH_SHORT).show();
                return;
            }
            requestNotificationPermissionIfNeeded();
            NotificationHelper.showReminderNotification(
                    this,
                    9991,
                    getString(R.string.notif_test_title),
                    getString(R.string.notif_test_body),
                    MainActivity.TAB_HOME
            );
            Toast.makeText(this, R.string.notif_test_sent, Toast.LENGTH_SHORT).show();
        });
    }

    private void bindGeneralControls() {
        Switch sw24h = findViewById(R.id.sw_use_24h);
        Switch swConfirmDelete = findViewById(R.id.sw_confirm_delete);
        Spinner spFirstDay = findViewById(R.id.sp_first_day_of_week);
        TextView btnClearCompleted = findViewById(R.id.btn_clear_completed);
        TextView btnResetAll = findViewById(R.id.btn_reset_all_data);

        sw24h.setChecked(prefs.isUse24HourFormat());
        swConfirmDelete.setChecked(prefs.isConfirmDeleteEnabled());

        sw24h.setOnCheckedChangeListener((b, isChecked) -> prefs.setUse24HourFormat(isChecked));
        swConfirmDelete.setOnCheckedChangeListener((b, isChecked) -> prefs.setConfirmDeleteEnabled(isChecked));

        String[] dayLabels = {
                getString(R.string.first_day_auto),
                getString(R.string.first_day_sat),
                getString(R.string.first_day_sun),
                getString(R.string.first_day_mon)
        };
        spFirstDay.setAdapter(new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, dayLabels));

        String currentFirstDay = prefs.getFirstDayOfWeekSetting();
        int initialIndex = 0;
        for (int i = 0; i < FIRST_DAY_KEYS.length; i++) {
            if (FIRST_DAY_KEYS[i].equals(currentFirstDay)) {
                initialIndex = i;
                break;
            }
        }
        spFirstDay.setSelection(initialIndex);
        spFirstDay.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                prefs.setFirstDayOfWeekSetting(FIRST_DAY_KEYS[position]);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        btnClearCompleted.setOnClickListener(v -> {
            repository.clearCompletedTasks();
            Toast.makeText(this, R.string.settings_clear_completed_done, Toast.LENGTH_SHORT).show();
        });

        btnResetAll.setOnClickListener(v -> new AlertDialog.Builder(this, R.style.Theme_Liva_Dialog)
                .setTitle(R.string.settings_reset_confirm_title)
                .setMessage(R.string.settings_reset_confirm_msg)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, (d, w) -> {
                    repository.resetAllLocalData();
                    Toast.makeText(this, R.string.settings_reset_done, Toast.LENGTH_SHORT).show();
                })
                .show());
    }
}
