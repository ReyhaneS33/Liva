package com.liva.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.liva.app.R;
import com.liva.app.data.LivaRepository;
import com.liva.app.data.UserPreferences;
import com.liva.app.model.UserProfile;
import com.liva.app.util.LocaleHelper;
import com.liva.app.util.UiStyleUtils;

/**
 * Personal Profile screen ("پروفایل شخصی"):
 * - Opens in Read-Only View Mode by default displaying Full Name, Field of Study (Major),
 *   Academic Degree, and Email.
 * - Includes an "Edit" ("ویرایش") button that enables Edit Mode with Save / Cancel.
 * - Displays productivity summary with "درصد تکمیل کارها" (Completion Percentage).
 */
public class ProfileActivity extends BaseActivity {

    private static final String[] DEGREE_KEYS = {
            "",
            "associate",
            "bachelor",
            "master",
            "phd",
            "prof_doc"
    };

    private UserPreferences prefs;
    private LivaRepository repository;

    private TextView tvAvatarLarge;
    private TextView tvDisplayName;
    private TextView tvDisplayAcademic;
    private View layoutAvatarPicker;
    private LinearLayout containerAvatarColors;

    private TextView btnStartEdit;
    private View cardViewMode;
    private View cardEditMode;

    // Read-only fields
    private TextView tvViewName;
    private TextView tvViewMajor;
    private TextView tvViewDegree;
    private TextView tvViewEmail;

    // Edit fields
    private EditText etName;
    private EditText etMajor;
    private Spinner spDegree;
    private EditText etEmail;

    // Stats & preferences
    private TextView tvStatDone;
    private TextView tvStatRate;
    private TextView tvPrefLang;
    private TextView tvPrefTheme;
    private TextView tvPrefNotif;

    private int selectedAvatarColorIndex = 0;
    private boolean isEditMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        prefs = new UserPreferences(this);
        repository = LivaRepository.getInstance(this);

        ImageButton btnBack = findViewById(R.id.btn_profile_back);
        btnBack.setOnClickListener(v -> finish());

        tvAvatarLarge = findViewById(R.id.tv_profile_avatar_large);
        tvDisplayName = findViewById(R.id.tv_profile_display_name);
        tvDisplayAcademic = findViewById(R.id.tv_profile_display_academic);
        layoutAvatarPicker = findViewById(R.id.layout_profile_avatar_picker);
        containerAvatarColors = findViewById(R.id.container_profile_avatar_colors);

        btnStartEdit = findViewById(R.id.btn_profile_start_edit);
        cardViewMode = findViewById(R.id.card_profile_view_mode);
        cardEditMode = findViewById(R.id.card_profile_edit_mode);

        tvViewName = findViewById(R.id.tv_view_profile_name);
        tvViewMajor = findViewById(R.id.tv_view_profile_major);
        tvViewDegree = findViewById(R.id.tv_view_profile_degree);
        tvViewEmail = findViewById(R.id.tv_view_profile_email);

        etName = findViewById(R.id.et_profile_name);
        etMajor = findViewById(R.id.et_profile_major);
        spDegree = findViewById(R.id.sp_profile_degree);
        etEmail = findViewById(R.id.et_profile_email);

        TextView btnCancelEdit = findViewById(R.id.btn_profile_cancel_edit);
        TextView btnSave = findViewById(R.id.btn_profile_save);

        tvStatDone = findViewById(R.id.tv_profile_stat_done);
        tvStatRate = findViewById(R.id.tv_profile_stat_rate);
        tvPrefLang = findViewById(R.id.tv_profile_pref_lang);
        tvPrefTheme = findViewById(R.id.tv_profile_pref_theme);
        tvPrefNotif = findViewById(R.id.tv_profile_pref_notif);

        TextView btnOpenSettings = findViewById(R.id.btn_profile_open_settings);
        btnOpenSettings.setOnClickListener(v ->
                startActivity(new Intent(this, SettingsActivity.class)));

        String[] degreeLabels = {
                getString(R.string.degree_none),
                getString(R.string.degree_associate),
                getString(R.string.degree_bachelor),
                getString(R.string.degree_master),
                getString(R.string.degree_phd),
                getString(R.string.degree_prof_doc)
        };
        spDegree.setAdapter(new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, degreeLabels));

        populateProfileData();
        setEditMode(false);

        btnStartEdit.setOnClickListener(v -> {
            populateEditInputsFromPrefs();
            setEditMode(true);
        });

        btnCancelEdit.setOnClickListener(v -> {
            populateProfileData();
            setEditMode(false);
        });

        etName.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (isEditMode) {
                    refreshAvatarPreview(s == null ? "" : s.toString());
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        btnSave.setOnClickListener(v -> saveProfile());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatsAndPreferences();
    }

    private void setEditMode(boolean editing) {
        isEditMode = editing;
        cardViewMode.setVisibility(editing ? View.GONE : View.VISIBLE);
        cardEditMode.setVisibility(editing ? View.VISIBLE : View.GONE);
        layoutAvatarPicker.setVisibility(editing ? View.VISIBLE : View.GONE);
        btnStartEdit.setVisibility(editing ? View.GONE : View.VISIBLE);
    }

    private void populateProfileData() {
        UserProfile profile = prefs.getUserProfile();
        selectedAvatarColorIndex = profile.avatarColorIndex;

        String notSet = getString(R.string.profile_not_set);
        String defaultName = getString(R.string.profile_default_name);

        String displayName = profile.fullName.trim().isEmpty()
                ? defaultName
                : profile.fullName.trim();
        tvDisplayName.setText(displayName);

        String degreeText = LocaleHelper.getDegreeLabel(this, profile.degreeKey);
        String majorText = profile.major.trim();

        StringBuilder academicLine = new StringBuilder();
        if (!TextUtils.isEmpty(degreeText)) {
            academicLine.append(degreeText);
        }
        if (!majorText.isEmpty()) {
            if (academicLine.length() > 0) {
                academicLine.append(" · ");
            }
            academicLine.append(majorText);
        }
        if (academicLine.length() > 0) {
            tvDisplayAcademic.setText(academicLine.toString());
            tvDisplayAcademic.setVisibility(View.VISIBLE);
        } else {
            tvDisplayAcademic.setVisibility(View.GONE);
        }

        tvViewName.setText(profile.fullName.trim().isEmpty() ? notSet : profile.fullName.trim());
        tvViewMajor.setText(majorText.isEmpty() ? notSet : majorText);
        tvViewDegree.setText(TextUtils.isEmpty(degreeText) ? notSet : degreeText);
        tvViewEmail.setText(profile.email.trim().isEmpty() ? notSet : profile.email.trim());

        populateEditInputsFromPrefs();
        buildAvatarColorPicker();
        refreshAvatarPreview(profile.fullName);
        refreshStatsAndPreferences();
    }

    private void populateEditInputsFromPrefs() {
        UserProfile profile = prefs.getUserProfile();
        selectedAvatarColorIndex = profile.avatarColorIndex;
        etName.setText(profile.fullName);
        etMajor.setText(profile.major);
        spDegree.setSelection(findDegreeIndex(profile.degreeKey));
        etEmail.setText(profile.email);
        buildAvatarColorPicker();
        refreshAvatarPreview(profile.fullName);
    }

    private void buildAvatarColorPicker() {
        containerAvatarColors.removeAllViews();
        for (int i = 0; i < UiStyleUtils.AVATAR_PALETTE_COLORS.length; i++) {
            final int idx = i;
            View dot = new View(this);
            int size = UiStyleUtils.dp(this, 32);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.setMargins(UiStyleUtils.dp(this, 5), 0, UiStyleUtils.dp(this, 5), 0);
            dot.setLayoutParams(lp);
            int stroke = selectedAvatarColorIndex == idx ? UiStyleUtils.dp(this, 3) : 0;
            dot.setBackground(UiStyleUtils.makeCircle(
                    UiStyleUtils.AVATAR_PALETTE_COLORS[idx],
                    stroke,
                    getColor(R.color.liva_text_primary)
            ));
            dot.setOnClickListener(v -> {
                selectedAvatarColorIndex = idx;
                buildAvatarColorPicker();
                refreshAvatarPreview(etName.getText().toString());
            });
            containerAvatarColors.addView(dot);
        }
    }

    private void refreshAvatarPreview(String nameInput) {
        UserProfile temp = new UserProfile();
        temp.fullName = nameInput;
        String defaultName = getString(R.string.profile_default_name);
        String initials = temp.getInitials(defaultName);
        tvAvatarLarge.setText(initials);
        tvAvatarLarge.setBackground(UiStyleUtils.makeCircle(
                UiStyleUtils.getAvatarColor(selectedAvatarColorIndex), 0, 0));
    }

    private void saveProfile() {
        UserProfile profile = new UserProfile();
        profile.fullName = etName.getText().toString().trim();
        profile.major = etMajor.getText().toString().trim();
        profile.degreeKey = DEGREE_KEYS[spDegree.getSelectedItemPosition()];
        profile.email = etEmail.getText().toString().trim();
        profile.avatarColorIndex = selectedAvatarColorIndex;

        prefs.saveUserProfile(profile);
        populateProfileData();
        setEditMode(false);
        Toast.makeText(this, R.string.profile_saved, Toast.LENGTH_SHORT).show();
    }

    private void refreshStatsAndPreferences() {
        boolean isFa = LocaleHelper.isPersian(this);
        int[] counts = repository.getTaskCounts(); // [total, completed, pending]
        int total = counts[0];
        int completed = counts[1];
        int rate = total == 0 ? 0 : Math.round((completed * 100f) / total);

        tvStatDone.setText(LocaleHelper.formatNumber(this, completed));
        String rateLabel = isFa
                ? (LocaleHelper.localizeDigits(String.valueOf(rate), true) + "٪")
                : (rate + "%");
        tvStatRate.setText(rateLabel);

        String langCode = prefs.getLanguage();
        String langLabel = LocaleHelper.LANG_FA.equals(langCode)
                ? getString(R.string.lang_persian)
                : getString(R.string.lang_english);
        tvPrefLang.setText(getString(R.string.profile_pref_language_fmt, langLabel));

        String themeKey = prefs.getTheme();
        String themeLabel = LocaleHelper.THEME_DARK.equals(themeKey)
                ? getString(R.string.theme_dark)
                : getString(R.string.theme_light);
        tvPrefTheme.setText(getString(R.string.profile_pref_theme_fmt, themeLabel));

        String notifState = prefs.areNotificationsEnabled()
                ? getString(R.string.state_enabled)
                : getString(R.string.state_disabled);
        tvPrefNotif.setText(getString(R.string.profile_pref_notifications_fmt, notifState));
    }

    private int findDegreeIndex(String degreeKey) {
        if (degreeKey == null) {
            return 0;
        }
        for (int i = 0; i < DEGREE_KEYS.length; i++) {
            if (DEGREE_KEYS[i].equals(degreeKey)) {
                return i;
            }
        }
        return 0;
    }
}
