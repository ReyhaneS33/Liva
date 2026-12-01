package com.liva.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.liva.app.R;
import com.liva.app.data.LivaRepository;
import com.liva.app.data.UserPreferences;
import com.liva.app.model.UserProfile;
import com.liva.app.util.LocaleHelper;
import com.liva.app.util.UiStyleUtils;

/**
 * Feature 6: Personal Profile — view and edit local personal details, goal, avatar, and settings summary.
 */
public class ProfileActivity extends BaseActivity {

    private UserPreferences prefs;
    private UserProfile profile;

    private TextView tvAvatarLarge;
    private TextView tvDisplayName;
    private TextView tvDisplayRole;
    private LinearLayout avatarColorsContainer;

    private TextView tvStatDone;
    private TextView tvStatRate;

    private EditText etName;
    private EditText etRole;
    private EditText etEmail;
    private EditText etPhone;
    private EditText etBio;
    private TextView tvGoalValue;

    private TextView tvPrefLang;
    private TextView tvPrefTheme;
    private TextView tvPrefNotif;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        prefs = new UserPreferences(this);
        profile = prefs.getUserProfile();

        tvAvatarLarge = findViewById(R.id.tv_profile_avatar_large);
        tvDisplayName = findViewById(R.id.tv_profile_display_name);
        tvDisplayRole = findViewById(R.id.tv_profile_display_role);
        avatarColorsContainer = findViewById(R.id.container_profile_avatar_colors);

        tvStatDone = findViewById(R.id.tv_profile_stat_done);
        tvStatRate = findViewById(R.id.tv_profile_stat_rate);

        etName = findViewById(R.id.et_profile_name);
        etRole = findViewById(R.id.et_profile_role);
        etEmail = findViewById(R.id.et_profile_email);
        etPhone = findViewById(R.id.et_profile_phone);
        etBio = findViewById(R.id.et_profile_bio);
        tvGoalValue = findViewById(R.id.tv_profile_goal_value);

        tvPrefLang = findViewById(R.id.tv_profile_pref_lang);
        tvPrefTheme = findViewById(R.id.tv_profile_pref_theme);
        tvPrefNotif = findViewById(R.id.tv_profile_pref_notif);

        findViewById(R.id.btn_profile_back).setOnClickListener(v -> finish());

        etName.setText(profile.fullName);
        etRole.setText(profile.roleTitle);
        etEmail.setText(profile.email);
        etPhone.setText(profile.phone);
        etBio.setText(profile.bio);

        findViewById(R.id.btn_goal_minus).setOnClickListener(v -> {
            if (profile.dailyTaskGoal > 1) {
                profile.dailyTaskGoal--;
                updateGoalLabel();
            }
        });
        findViewById(R.id.btn_goal_plus).setOnClickListener(v -> {
            if (profile.dailyTaskGoal < 30) {
                profile.dailyTaskGoal++;
                updateGoalLabel();
            }
        });

        findViewById(R.id.btn_profile_save).setOnClickListener(v -> saveProfile());
        findViewById(R.id.btn_profile_open_settings).setOnClickListener(v ->
                startActivity(new Intent(this, SettingsActivity.class)));

        renderAvatarSwatches();
        refreshSummaryUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isFinishing()) {
            refreshSummaryUi();
        }
    }

    private void saveProfile() {
        profile.fullName = etName.getText().toString().trim();
        profile.roleTitle = etRole.getText().toString().trim();
        profile.email = etEmail.getText().toString().trim();
        profile.phone = etPhone.getText().toString().trim();
        profile.bio = etBio.getText().toString().trim();
        prefs.saveUserProfile(profile);

        refreshSummaryUi();
        Toast.makeText(this, R.string.profile_saved, Toast.LENGTH_SHORT).show();
    }

    private void updateGoalLabel() {
        tvGoalValue.setText(LocaleHelper.formatNumber(this, profile.dailyTaskGoal));
    }

    private void renderAvatarSwatches() {
        avatarColorsContainer.removeAllViews();
        int sz = UiStyleUtils.dp(this, 28);
        for (int i = 0; i < UiStyleUtils.AVATAR_PALETTE_COLORS.length; i++) {
            final int idx = i;
            View v = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(sz, sz);
            lp.setMarginStart(UiStyleUtils.dp(this, 4));
            lp.setMarginEnd(UiStyleUtils.dp(this, 4));
            v.setLayoutParams(lp);

            boolean selected = (profile.avatarColorIndex == idx);
            int stroke = selected ? 0xFFFFFFFF : 0x00000000;
            v.setBackground(UiStyleUtils.makeCircle(
                    UiStyleUtils.AVATAR_PALETTE_COLORS[idx],
                    selected ? UiStyleUtils.dp(this, 2.5f) : 0,
                    stroke));
            v.setOnClickListener(click -> {
                profile.avatarColorIndex = idx;
                prefs.saveUserProfile(profile);
                renderAvatarSwatches();
                refreshSummaryUi();
            });
            avatarColorsContainer.addView(v);
        }
    }

    private void refreshSummaryUi() {
        String dispName = (profile.fullName == null || profile.fullName.isEmpty())
                ? getString(R.string.profile_default_name)
                : profile.fullName;
        String dispRole = (profile.roleTitle == null || profile.roleTitle.isEmpty())
                ? getString(R.string.profile_default_role)
                : profile.roleTitle;

        tvDisplayName.setText(dispName);
        tvDisplayRole.setText(dispRole);
        tvAvatarLarge.setText(profile.getInitials(getString(R.string.app_name)));
        tvAvatarLarge.setBackground(UiStyleUtils.makeCircle(
                UiStyleUtils.getAvatarColor(profile.avatarColorIndex), 0, 0));

        updateGoalLabel();

        int[] counts = LivaRepository.getInstance(this).getTaskCounts();
        int total = counts[0];
        int done = counts[1];
        int pct = total == 0 ? 0 : Math.round((done * 100f) / total);
        boolean persian = LocaleHelper.isPersian(this);

        tvStatDone.setText(LocaleHelper.formatNumber(this, done));
        tvStatRate.setText(persian
                ? (LocaleHelper.localizeDigits(String.valueOf(pct), true) + "٪")
                : (pct + "%"));

        String langName = LocaleHelper.LANG_FA.equals(prefs.getLanguage())
                ? getString(R.string.lang_persian)
                : getString(R.string.lang_english);
        String themeKey = prefs.getTheme();
        String themeName;
        if (LocaleHelper.THEME_DARK.equals(themeKey)) {
            themeName = getString(R.string.theme_dark);
        } else if (LocaleHelper.THEME_LIGHT.equals(themeKey)) {
            themeName = getString(R.string.theme_light);
        } else {
            themeName = getString(R.string.theme_system);
        }
        String notifState = getString(
                prefs.areNotificationsEnabled() ? R.string.state_enabled : R.string.state_disabled);

        tvPrefLang.setText(getString(R.string.profile_pref_language_fmt, langName));
        tvPrefTheme.setText(getString(R.string.profile_pref_theme_fmt, themeName));
        tvPrefNotif.setText(getString(R.string.profile_pref_notifications_fmt, notifState));
    }
}
