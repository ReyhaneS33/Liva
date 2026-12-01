package com.liva.app.ui;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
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
 * Feature 7: Settings — Language switcher (Persian RTL / English LTR),
 * Light/Dark themes, Notification settings, and General application settings.
 */
public class SettingsActivity extends BaseActivity {

    private static final String[] FIRST_DAY_KEYS = {"auto", "sat", "sun", "mon"};

    private UserPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        prefs = new UserPreferences(this);

        findViewById(R.id.btn_settings_back).setOnClickListener(v -> finish());

        setupLanguageSelector();
        setupThemeSelector();
        setupNotificationControls();
        setupGeneralControls();
    }

    private void setupLanguageSelector() {
        TextView btnEn = findViewById(R.id.btn_lang_en);
        TextView btnFa = findViewById(R.id.btn_lang_fa);

        String currentLang = prefs.getLanguage();
        UiStyleUtils.styleChipState(this, btnEn, LocaleHelper.LANG_EN.equals(currentLang));
        UiStyleUtils.styleChipState(this, btnFa, LocaleHelper.LANG_FA.equals(currentLang));

        btnEn.setOnClickListener(v -> {
            if (!LocaleHelper.LANG_EN.equals(prefs.getLanguage())) {
                prefs.setLanguage(LocaleHelper.LANG_EN);
                NotificationHelper.ensureChannel(this);
                recreateSmoothly();
            }
        });

        btnFa.setOnClickListener(v -> {
            if (!LocaleHelper.LANG_FA.equals(prefs.getLanguage())) {
                prefs.setLanguage(LocaleHelper.LANG_FA);
                NotificationHelper.ensureChannel(this);
                recreateSmoothly();
            }
        });
    }

    private void setupThemeSelector() {
        TextView btnSys = findViewById(R.id.btn_theme_system);
        TextView btnLight = findViewById(R.id.btn_theme_light);
        TextView btnDark = findViewById(R.id.btn_theme_dark);

        String currentTheme = prefs.getTheme();
        UiStyleUtils.styleChipState(this, btnSys, LocaleHelper.THEME_SYSTEM.equals(currentTheme));
        UiStyleUtils.styleChipState(this, btnLight, LocaleHelper.THEME_LIGHT.equals(currentTheme));
        UiStyleUtils.styleChipState(this, btnDark, LocaleHelper.THEME_DARK.equals(currentTheme));

        View.OnClickListener listener = v -> {
            String target = LocaleHelper.THEME_SYSTEM;
            if (v.getId() == R.id.btn_theme_light) {
                target = LocaleHelper.THEME_LIGHT;
            } else if (v.getId() == R.id.btn_theme_dark) {
                target = LocaleHelper.THEME_DARK;
            }
            if (!target.equals(prefs.getTheme())) {
                prefs.setTheme(target);
                recreateSmoothly();
            }
        };

        btnSys.setOnClickListener(listener);
        btnLight.setOnClickListener(listener);
        btnDark.setOnClickListener(listener);
    }

    private void setupNotificationControls() {
        Switch swMaster = findViewById(R.id.sw_enable_notifications);
        Switch swTasks = findViewById(R.id.sw_task_reminders);
        Switch swEvents = findViewById(R.id.sw_event_reminders);
        TextView btnTest = findViewById(R.id.btn_test_notification);

        swMaster.setChecked(prefs.areNotificationsEnabled());
        swTasks.setChecked(prefs.areTaskRemindersEnabled());
        swEvents.setChecked(prefs.areEventRemindersEnabled());

        swTasks.setEnabled(swMaster.isChecked());
        swEvents.setEnabled(swMaster.isChecked());

        swMaster.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.setNotificationsEnabled(isChecked);
            swTasks.setEnabled(isChecked);
            swEvents.setEnabled(isChecked);
            if (isChecked) {
                requestNotificationPermissionIfNeeded();
                LivaRepository.getInstance(this).rescheduleAllActiveReminders();
            }
        });

        swTasks.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.setTaskRemindersEnabled(isChecked);
            LivaRepository.getInstance(this).rescheduleAllActiveReminders();
        });

        swEvents.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.setEventRemindersEnabled(isChecked);
            LivaRepository.getInstance(this).rescheduleAllActiveReminders();
        });

        btnTest.setOnClickListener(v -> {
            if (!prefs.areNotificationsEnabled()) {
                Toast.makeText(this, R.string.notif_disabled_toast, Toast.LENGTH_SHORT).show();
                return;
            }
            requestNotificationPermissionIfNeeded();
            NotificationHelper.showReminderNotification(
                    this,
                    9999,
                    getString(R.string.notif_test_title),
                    getString(R.string.notif_test_body),
                    MainActivity.TAB_HOME
            );
            Toast.makeText(this, R.string.notif_test_sent, Toast.LENGTH_SHORT).show();
        });
    }

    private void setupGeneralControls() {
        Switch sw24h = findViewById(R.id.sw_use_24h);
        Switch swConfirmDelete = findViewById(R.id.sw_confirm_delete);
        Spinner spFirstDay = findViewById(R.id.sp_first_day_of_week);
        TextView btnClearCompleted = findViewById(R.id.btn_clear_completed);
        TextView btnResetAll = findViewById(R.id.btn_reset_all_data);

        sw24h.setChecked(prefs.isUse24HourFormat());
        swConfirmDelete.setChecked(prefs.isConfirmDeleteEnabled());

        sw24h.setOnCheckedChangeListener((b, checked) -> prefs.setUse24HourFormat(checked));
        swConfirmDelete.setOnCheckedChangeListener((b, checked) -> prefs.setConfirmDeleteEnabled(checked));

        String[] dayLabels = {
                getString(R.string.first_day_auto),
                getString(R.string.first_day_sat),
                getString(R.string.first_day_sun),
                getString(R.string.first_day_mon)
        };
        spFirstDay.setAdapter(new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, dayLabels));

        String savedDay = prefs.getFirstDayOfWeekSetting();
        int idx = 0;
        for (int i = 0; i < FIRST_DAY_KEYS.length; i++) {
            if (FIRST_DAY_KEYS[i].equals(savedDay)) {
                idx = i;
                break;
            }
        }
        spFirstDay.setSelection(idx);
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
            LivaRepository.getInstance(this).clearCompletedTasks();
            Toast.makeText(this, R.string.settings_clear_completed_done, Toast.LENGTH_SHORT).show();
        });

        btnResetAll.setOnClickListener(v -> new AlertDialog.Builder(this, R.style.Theme_Liva_Dialog)
                .setTitle(R.string.settings_reset_confirm_title)
                .setMessage(R.string.settings_reset_confirm_msg)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, (d, w) -> {
                    LivaRepository.getInstance(this).resetAllLocalData();
                    Toast.makeText(this, R.string.settings_reset_done, Toast.LENGTH_SHORT).show();
                })
                .show());
    }
}
