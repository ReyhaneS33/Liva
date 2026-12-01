# Liva (لیوا) — Personal Productivity & Organization for Android

**Liva** (`com.liva.app`) is a standalone, fast, 100% offline Android application built from scratch for personal productivity and everyday organization. It features full **English (LTR)** and **Persian / فارسی (RTL)** localization, Light and Dark themes, dual **Gregorian & Solar Hijri (Jalali / شمسی)** calendar support, and secure local storage.

---

## Key Features

1. **Home Dashboard (`خانه`)**
   - Personalized time-of-day greeting and live Gregorian + Solar Hijri (Shamsi) date display.
   - Animated circular **Daily Activity Progress Ring** tracking task completion against your daily goal.
   - Summary cards for Pending Tasks, Saved Notes, Upcoming Events, and Managed Files.
   - Quick Access shortcuts to every section of the app plus interactive previews of today's priority tasks and upcoming schedule.

2. **Daily Task Management (`کارها`)**
   - Create, edit, complete, and delete tasks with due dates and times.
   - Organize tasks into color-coded categories (*Personal, Work, Study, Health, Shopping, Finance*) and priority levels (*High, Medium, Low*).
   - Filter by status (*All, Today, Pending, Completed*), filter by category, and search tasks instantly.
   - Optional task-time reminders delivered via standard Android notifications.

3. **Auto-Saving Notes (`یادداشت‌ها`)**
   - Create, edit, pin, color-tag, and delete notes.
   - **Automatic Saving**: Notes save automatically as you type (with live timestamp indicator and word/character count) and upon leaving the editor.
   - Instant real-time search across note titles and content.

4. **Calendar & Reminders (`تقویم`)**
   - Interactive monthly calendar view: renders a **Gregorian** calendar in English and an authentic **Solar Hijri (Jalali / شمسی)** calendar in Persian.
   - Visual indicator dots on dates containing scheduled events or due tasks.
   - Create, edit, and delete events with start/end times, location, notes, and configurable reminder notifications (*At event time, 10 min, 30 min, or 1 hour before*).
   - Automatic reminder rescheduling across device reboots via `BootReceiver` and `AlarmManager`.

5. **File Management (`فایل‌ها`)**
   - Uses Android's official Scoped Storage picker (`Intent.ACTION_OPEN_DOCUMENT`) — requires **no broad external storage permissions**.
   - Copies selected documents, images, media, and other files into Liva's private offline vault with category filtering, search, and storage usage statistics.
   - Built-in preview for images and text files, secure external viewer support via `VaultFileProvider`, and clean deletion.

6. **Personal Profile (`پروفایل شخصی`)**
   - Store and edit personal information locally (Full Name, Title/Role, Email, Phone, Bio, Daily Task Goal, and Avatar Color).
   - View personal completion statistics and active local preferences.

7. **Settings (`تنظیمات`)**
   - **Instant Language Switching**: Switch live between **English (LTR)** and **فارسی — Persian (RTL)** at any time.
   - **Theme Selection**: Choose **System Default**, **Light Theme**, or **Dark Theme**.
   - **Notification Controls**: Toggle master notifications, task reminders, event reminders, and send a test notification.
   - **General Preferences**: 24-hour clock format, delete confirmation prompts, configurable first day of the week (*Automatic, Saturday, Sunday, Monday*), clear completed tasks, or reset all local data.

---

## Privacy & Offline Storage

- **SQLite (`LivaDatabaseHelper`)**: Persists tasks, notes, calendar events, and managed file metadata locally.
- **SharedPreferences (`UserPreferences`)**: Persists personal profile fields and application settings.
- **Private App Vault (`files/vault/`)**: Stores user-imported files inside private app storage.
- **100% Offline**: Liva declares **no `android.permission.INTERNET`** permission. All data stays strictly on the user's device and persists across app restarts and device reboots.

---

## Deliverables Included in Root

| File / Path | Description |
| :--- | :--- |
| `Liva.apk` | Compiled, zipaligned, and V1/V2/V3 cryptographically signed installable Android APK (`com.liva.app`) |
| `Liva-Project.zip` | Complete Android Studio project archive containing all source code, resources, Gradle wrapper, and tests |
| `app/src/main/` | Complete editable Java source code, XML layouts, drawables, themes, and English/Persian resources |
| `app/src/test/` | JUnit 4 unit test suite |
| `.github/workflows/build-apk.yml` | GitHub Actions workflow for automated testing and `Liva.apk` builds |

---

## Installation & Execution (`Liva.apk`)

### Option A: Install Directly on an Android Phone or Tablet
1. Copy **`Liva.apk`** to your Android device (Android 8.0 / API 26 or newer).
2. Tap **`Liva.apk`** in your device's Files manager.
3. Allow installation from your file manager if prompted, then tap **Install** and **Open**.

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
# Run JUnit 4 unit tests
./gradlew testDebugUnitTest

# Build Debug & Release APKs and export Liva.apk to project root
./gradlew assembleDebug assembleRelease exportLivaApk
```

### Standalone SDK Pipeline Script
If building directly with Android SDK `build-tools` (`aapt2`, `d8`, `zipalign`, `apksigner`) without Gradle daemon downloads:
```bash
./scripts/build_apk_standalone.sh
```

---

## Automated GitHub Actions Builds

The repository includes `.github/workflows/build-apk.yml`, which automatically:
1. Sets up JDK 17 and Gradle on `ubuntu-latest`.
2. Executes the unit test suite (`./gradlew testDebugUnitTest`).
3. Builds and exports `Liva.apk` (`./gradlew assembleDebug assembleRelease exportLivaApk`).
4. Publishes `Liva.apk` as a downloadable workflow artifact (`Liva-APK`) on every push, pull request, or manual `workflow_dispatch`, and attaches it to GitHub Releases on `v*` tags.

---

## راهنمای کوتاه فارسی (Persian Quick Start)

برنامه **لیوا (Liva)** یک ابزار مستقل، سبک و کاملاً آفلاین برای مدیریت کارهای روزانه، یادداشت‌برداری با ذخیره خودکار، تقویم شمسی و میلادی همراه با یادآور، مدیریت امن فایل‌ها و پروفایل شخصی در اندروید است.

- **نصب سریع**: فایل `Liva.apk` را روی گوشی اندرویدی خود (اندروید ۸ به بالا) کپی و نصب کنید یا با دستور `adb install -r Liva.apk` اجرا نمایید.
- **تغییر زبان و پوسته**: از بخش **تنظیمات (Settings)** در نوار بالای برنامه می‌توانید در هر لحظه زبان برنامه را بین **فارسی (راست‌به‌چپ)** و **انگلیسی (چپ‌به‌راست)** و همچنین پوسته **روشن / تیره** تغییر دهید.
- **ویرایش در Android Studio**: فایل `Liva-Project.zip` را استخراج کرده و پوشه پروژه را مستقیماً در Android Studio باز کنید.
