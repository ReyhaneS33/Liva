# Liva (لیوا) — Academic & Personal Productivity for Android (v1.2.1)

**Liva** (`com.liva.app`) is a standalone, fast, 100% offline Android application built from scratch for university students and everyday personal organization. It features full **English (LTR)** and **Persian / فارسی (RTL)** localization, **Light** and **Dark** themes, dual **Gregorian & Solar Hijri (Jalali / شمسی)** calendar support, and local SQLite/SharedPreferences persistence.

---

## Key Features (v1.2.0)

1. **Home Dashboard + Embedded Monthly Calendar (`خانه`)**
   - Personalized time-of-day greeting and live Gregorian + Solar Hijri (Shamsi) date display.
   - Animated circular **Daily Activity Progress Ring** tracking task completion.
   - Summary cards for Pending Tasks, Pending Assignments & Exams, Course Files, and Weekly Classes.
   - **Embedded Interactive Monthly Calendar**: Renders an authentic **Solar Hijri (Jalali / شمسی)** calendar in Persian and **Gregorian** calendar in English directly inside the Home tab, complete with scheduled-day indicator dots, event creation/editing/deletion (`⋮`), and reminder alarms.
   - **Today's Tasks** with color-coded vertical rounded type bars and a 3-dot (`⋮`) Edit/Delete action menu.

2. **Tasks, Assignments & Exams (`کارها`)**
   - Choose the exact item type when creating or editing:
     - **Daily Task (`کار روزمره`)** — Teal vertical rounded indicator bar
     - **Assignment (`تکلیف`)** — Royal Blue vertical rounded indicator bar
     - **Exam (`امتحان`)** — Crimson/Rose vertical rounded indicator bar
   - Filter by status (*All, Today, Pending, Completed*), filter by type (*All, Daily Task, Assignment, Exam*), and search instantly.
   - Manage items cleanly with a **3-dot (`⋮`) menu** (*Edit / Delete*), completion checkboxes, priority badges, categories, and optional Android reminder notifications.

3. **Course Files & Photos (`فایل‌ها`)**
   - Every course entered in **Weekly Schedule (`برنامه هفتگی`)** automatically appears in the **Files (`فایل‌ها`)** tab **ordered chronologically by its weekly class schedule (`day_of_week ASC, start_time ASC`)**.
   - Tapping any course opens its dedicated **Course Files** workspace (`CourseFilesActivity`), where students can:
     - Import one or multiple **lecture/whiteboard photos (`افزودن عکس`)** or **PDFs, slides, and handouts (`افزودن فایل`)** via Android's official Scoped Storage picker (`Intent.ACTION_OPEN_DOCUMENT`).
     - Filter by *All*, *Photos*, or *Handouts & Docs*.
     - View live image thumbnails, open full-resolution in-app photo/text previews, open files in external PDF/Office/Gallery viewers via `CourseFileProvider`, rename files, or delete files via the 3-dot (`⋮`) menu.

4. **Weekly University Class Schedule (`برنامه هفتگی`)**
   - Dedicated weekly timetable filterable by weekday (**Saturday / شنبه** through **Friday / جمعه**).
   - Supports **Course Name**, **Day of Week**, **Professor Name (`نام استاد`)**, **Start & End Time (`ساعت`)**, **Building / Faculty (`ساختمان`)**, **Room / Class Number (`شماره کلاس`)**, **Professor ID (`آیدی استاد`)** (tap to open professor's direct chat / PV, long-press to copy), and **Channel / Group Link (`لینک کانال یا گروه`)** (tap to open directly).
   - 3-dot (`⋮`) menu on every class card for quick **Edit** and **Delete**.

5. **Personal Academic Profile (`پروفایل شخصی`)**
   - Unified brand-themed profile avatar (`bg_avatar_brand`) matching Liva's Teal-Cyan palette.
   - Opens in clean **Read-Only View Mode** displaying Full Name, **Field of Study (`رشته تحصیلی`)**, **Academic Degree (`مقطع تحصیلی`)**, and Email, with an **Edit (`ویرایش`)** button to enter Edit Mode.
   - Displays completed task count and **Task Completion Percentage (`درصد تکمیل کارها`)** alongside active local preferences.

6. **Settings (`تنظیمات`)**
   - **Instant Language Switching**: Switch live between **English (LTR)** and **فارسی — Persian (RTL)** at any time.
   - **Application Theme**: Switch cleanly between **Light Theme (`پوسته روشن`)** and **Dark Theme (`پوسته تیره`)**.
   - **Notification Controls**: Master notifications, task/exam reminders, calendar event reminders, and a test notification button.
   - **General Preferences**: 24-hour clock format, delete confirmation prompts, configurable first day of the week, clear completed tasks, or reset all local data.

---

## Local Storage Architecture

- **SQLite (`LivaDatabaseHelper` v3)**: Persists tasks (with `task_type`), calendar events, weekly university classes, and per-course file metadata locally, with automatic schema migration (`v1 → v2 → v3`).
- **Private Course Vault (`files/course_vault/`)**: Stores imported course photos and handouts inside private app storage, served safely via `CourseFileProvider`.
- **SharedPreferences (`UserPreferences`)**: Persists academic/personal profile fields and application settings.

---

## Deliverables Included in Root

| File / Path | Description |
| :--- | :--- |
| `Liva.apk` | Compiled, zipaligned, and V2/V3 cryptographically signed installable Android APK (`com.liva.app`, v1.2.0) |
| `Liva-Project.zip` | Complete Android Studio project archive containing all source code, resources, Gradle wrapper, and tests |
| `app/src/main/` | Complete editable Java source code, XML layouts, drawables, themes, and English/Persian resources |
| `app/src/test/` | JUnit 4 unit test suite (12 unit tests) |
| `.github/workflows/build-apk.yml` | GitHub Actions workflow for automated testing and `Liva.apk` builds |

---

## Building & Testing from the Command Line

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug assembleRelease exportLivaApk
# Or standalone SDK build:
./scripts/build_apk_standalone.sh
```

---

## راهنمای کوتاه فارسی (نسخه ۱.۲.۰)

برنامه **لیوا (Liva)** یک ابزار مستقل و سبک برای دانشجویان و مدیریت روزانه در اندروید است که شامل **خانه به همراه تقویم شمسی/میلادی داخلی**، **مدیریت کارهای روزمره، تکالیف و امتحانات** با نوار رنگی عمودی و منوی سه‌نقطه (`⋮`)، **بخش فایل‌ها و تصاویر هر درس به ترتیب برنامه هفتگی**، **برنامه هفتگی کلاس‌های دانشگاه**، **پروفایل تحصیلی** و **پوسته روشن و تیره** می‌باشد.
