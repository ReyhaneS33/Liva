# Liva (لیوا) — Academic & Personal Productivity for Android (v1.1.0)

**Liva** (`com.liva.app`) is a standalone, fast, 100% offline Android application built from scratch for university students and everyday personal organization. It features full **English (LTR)** and **Persian / فارسی (RTL)** localization, **Light** and **Dark** themes, dual **Gregorian & Solar Hijri (Jalali / شمسی)** calendar support, and local SQLite/SharedPreferences persistence.

---

## Key Features (v1.1.0)

1. **Home Dashboard + Embedded Monthly Calendar (`خانه`)**
   - Personalized time-of-day greeting and live Gregorian + Solar Hijri (Shamsi) date display.
   - Animated circular **Daily Activity Progress Ring** tracking task completion.
   - Summary cards for Pending Tasks, Pending Assignments & Exams, Saved Notes, and Weekly Classes.
   - **Embedded Interactive Monthly Calendar**: Renders an authentic **Solar Hijri (Jalali / شمسی)** calendar in Persian and **Gregorian** calendar in English directly inside the Home tab, complete with scheduled-day indicator dots, event creation/editing/deletion (`⋮`), and reminder alarms.
   - **Today's Tasks** with color-coded vertical rounded type bars and a 3-dot (`⋮`) Edit/Delete action menu.

2. **Tasks, Assignments & Exams (`کارها`)**
   - Choose the exact item type when creating or editing:
     - **Daily Task (`کار روزمره`)** — Teal vertical rounded indicator bar
     - **Assignment (`تکلیف`)** — Royal Blue vertical rounded indicator bar
     - **Exam (`امتحان`)** — Crimson/Rose vertical rounded indicator bar
   - Filter by status (*All, Today, Pending, Completed*), filter by type (*All, Daily Task, Assignment, Exam*), and search instantly.
   - Manage items cleanly with a **3-dot (`⋮`) menu** (*Edit / Delete*), completion checkboxes, priority badges, categories, and optional Android reminder notifications.

3. **Auto-Saving Notes (`یادداشت‌ها`)**
   - Create, edit, pin, color-tag, and delete notes.
   - **Automatic Saving**: Notes save automatically as you type (with live timestamp indicator and word/character count) and upon leaving the editor.
   - Instant real-time search across note titles and content.

4. **Weekly University Class Schedule (`برنامه هفتگی`)**
   - Dedicated weekly timetable for university courses grouped and filterable by weekday (*Saturday / شنبه* through *Friday / جمعه*).
   - Supports **Course Name**, **Day of Week**, **Professor Name (`نام استاد`)**, **Start & End Time (`ساعت`)**, **Building / Faculty (`ساختمان`)**, **Room / Class Number (`شماره کلاس`)**, **Professor ID (`آیدی استاد`)** (tap to copy to clipboard), and **Channel / Group Link (`لینک کانال یا گروه`)** (tap to open directly).
   - 3-dot (`⋮`) menu on every class card for quick **Edit** and **Delete**.

5. **Personal Academic Profile (`پروفایل شخصی`)**
   - Opens in clean **Read-Only View Mode** displaying Full Name, **Field of Study (`رشته تحصیلی`)**, **Academic Degree (`مقطع تحصیلی`)**, and Email, with an **Edit (`ویرایش`)** button to enter Edit Mode.
   - Displays completed task count and **Task Completion Percentage (`درصد تکمیل کارها`)** alongside active local preferences.

6. **Settings (`تنظیمات`)**
   - **Instant Language Switching**: Switch live between **English (LTR)** and **فارسی — Persian (RTL)** at any time.
   - **Application Theme**: Switch cleanly between **Light Theme (`پوسته روشن`)** and **Dark Theme (`پوسته تیره`)**.
   - **Notification Controls**: Master notifications, task/exam reminders, calendar event reminders, and a test notification button.
   - **General Preferences**: 24-hour clock format, delete confirmation prompts, configurable first day of the week, clear completed tasks, or reset all local data.

---

## Local Storage Architecture

- **SQLite (`LivaDatabaseHelper` v2)**: Persists tasks (with `task_type`), notes, calendar events, and weekly university classes locally, with seamless automatic schema upgrade from v1 to v2.
- **SharedPreferences (`UserPreferences`)**: Persists academic/personal profile fields and application settings.

---

## Deliverables Included in Root

| File / Path | Description |
| :--- | :--- |
| `Liva.apk` | Compiled, zipaligned, and V2/V3 cryptographically signed installable Android APK (`com.liva.app`, v1.1.0) |
| `Liva-Project.zip` | Complete Android Studio project archive containing all source code, resources, Gradle wrapper, and tests |
| `app/src/main/` | Complete editable Java source code, XML layouts, drawables, themes, and English/Persian resources |
| `app/src/test/` | JUnit 4 unit test suite (12 unit tests) |
| `.github/workflows/build-apk.yml` | GitHub Actions workflow for automated testing and `Liva.apk` builds |

---

## Installation & Execution (`Liva.apk`)

### Option A: Install Directly on an Android Phone or Tablet
1. Copy or download **`Liva.apk`** to your Android device (Android 8.0 / API 26 or newer).
2. Tap **`Liva.apk`** in your device's Files manager (if upgrading from an earlier test build signed with a different temporary key, uninstall the previous test build once first).
3. Tap **Install** (if Google Play Protect prompts on a self-signed app, tap **More details → Install anyway**) and **Open**.

### Option B: Install via `adb` (Device or Android Emulator)
```bash
adb install -r Liva.apk
adb shell am start -n com.liva.app/.ui.MainActivity
```

---

## Opening & Building in Android Studio

1. Open **Android Studio** (Koala / Ladybug / Meerkat or newer with JDK 17).
2. Select **File → Open** and choose the **`Liva`** project folder (or extract **`Liva-Project.zip`** first and open the extracted folder).
3. Wait for Gradle Sync (`Gradle 8.7` / `Android Gradle Plugin 8.5.2`, `compileSdk = 34`) to finish.
4. Select an Android Emulator or connected physical device (API 26+) and click **Run ▶** (`Shift + F10`).

---

## Building & Testing from the Command Line

### Standard Gradle Wrapper Build (Requires JDK 17+ and Android SDK Platform 34)
```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug assembleRelease exportLivaApk
```

### Standalone SDK Pipeline Script
```bash
./scripts/build_apk_standalone.sh
```

---

## راهنمای کوتاه فارسی (نسخه ۱.۱.۰)

برنامه **لیوا (Liva)** یک ابزار مستقل و سبک برای دانشجویان و مدیریت روزانه در اندروید است که شامل **خانه به همراه تقویم شمسی/میلادی داخلی**، **مدیریت کارهای روزمره، تکالیف و امتحانات** با نوار رنگی عمودی و منوی سه‌نقطه (`⋮`)، **یادداشت‌برداری با ذخیره خودکار**، **برنامه هفتگی کلاس‌های دانشگاه**، **پروفایل تحصیلی** و **پوسته روشن و تیره** می‌باشد.
