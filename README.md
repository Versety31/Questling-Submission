# Questling

An offline Android assignment journal with courses, reusable tags, and Pip, a little companion who celebrates completed work.

**Student:** Pascal Mukomene  
**Course:** Introduction to Database · **Submission:** Check-in 3

## Open and run

1. Open this **Questling** folder in Android Studio (not the parent Documents folder).
2. Let Gradle sync. Use JDK 17, Android SDK 35 and Build Tools 35.0.0. Dependencies are pinned in `app/build.gradle`.
3. In Device Manager, create an Android virtual phone running API 26 or later. No physical Android device is needed.
4. Select the emulator and press Run. The app starts empty. Use **Try a sample adventure** if you want optional editable examples.

Command-line build, with JDK 17 and a configured Android SDK:

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug
```

On macOS/Linux, use `./gradlew` instead. Set `ANDROID_HOME` or let Android Studio create `local.properties`. The file is intentionally not distributed because it contains a machine-specific path.

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`. It is for classroom demonstration and local testing, not a signed store release.

The packaged build is also included as `distribution/Questling.apk`. On the original prepared Windows workspace, `scripts/Run-Questling.ps1` can launch it using the emulator already configured during development. On another computer, use Android Studio's Device Manager and the setup steps above.

## What works

- Create, edit and delete courses; prevent deletion while assignments reference a course.
- Create, edit, delete, complete and reopen assignments.
- Validate names, real calendar dates, course selection, priority and length limits before saving.
- Create, rename and delete reusable tags; attach several tags to an assignment or leave it untagged.
- Filter by status, course and tag; search titles and courses literally using bound parameters.
- Show active, completed, overdue and next-seven-days assignments.
- Calculate one star per currently completed assignment. Reopening removes the star; repeated completion and multiple tags cannot multiply it.
- Persist to a private on-device SQLite database using the Room ORM. No account, server, Internet permission or tracking SDK.

## Read the code in this order

1. `app/src/main/java/edu/wichita/questling/data/Course.java` and the other entities: what is stored.
2. `data/QuestDao.java`: the actual SQL queries Room checks at build time.
3. `data/QuestDatabase.java`: database construction and additional integrity triggers.
4. `Validation.java`: input rules shared by the forms and repository.
5. `data/QuestRepository.java`: transactions and business rules.
6. `MainActivity.java`: forms, lists and background operations.
7. `app/src/test/java/edu/wichita/questling/DatabaseTest.java`: evidence that the rules work.

Read `docs/CHECKIN3.md` for the architecture, ER diagram, demo cases and SQL debugging explanation. `docs/TEST_RESULTS.md` records the checks actually run.

## Check-in 3 submission

- [Project explanation, SQL investigation, reflection, and presentation answers](docs/CHECKIN3.md)
- [Recorded Android emulator demonstration](evidence/Questling_Demo.mp4)
- [Verified results: 24 unit tests and 11 UI demo cases](docs/TEST_RESULTS.md)
- [Installable Android APK](distribution/Questling.apk)
- [ER diagram](docs/ER_DIAGRAM.png)

To repeat the recorded UI test on a **dedicated emulator**, build and install both APKs, then run:

```powershell
.\gradlew.bat assembleDebug assembleDebugAndroidTest
adb -s emulator-5554 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5554 install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
python scripts/run_demo.py --serial emulator-5554 --reset-demo-data
```

The final command explicitly clears Questling's data on that emulator. It runs D01-D09, force-stops the app, then runs D10-D11 in a fresh process. It saves the real screen recording and assertion logs in `evidence/`. Do not run the test class as an unordered group: the second stage depends on the first stage's saved data.

## Data and limitations

The database is private to the app. Uninstalling or clearing app data removes the journal; automatic backup is disabled. Dates are local calendar dates stored as ISO text. “Next 7 days” means today through today + 6 days. Search is case-insensitive for ASCII text using SQLite's built-in `lower`; full Unicode search is outside scope. Tag names are trimmed and checked case-insensitively through the repository; SQLite additionally enforces exact-name uniqueness.

The schema is version 1 of the implemented app, because Check-ins 1 and 2 were designs, not deployed databases. No destructive migration fallback is enabled. Future schema changes require an explicit migration and migration tests.

See [GitHub handoff](docs/GITHUB_HANDOFF.md) for the private-repository submission steps.

## Reference

The instructor's public [CS665Project repository](https://github.com/codyfarlow1/CS665Project) contains the Check-in 3 requirements. This is a separate student app project, not a modification of that repository.
