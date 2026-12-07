# Verified test results

Build and lint run on December 2, 2026 (America/Chicago). All unit tests were rerun on December 4 with the added ORM integrity diagnostic. The UI walkthrough was rerun and recorded on December 4 with gradual character-by-character text entry.

| Verification | Result | Evidence |
|---|---|---|
| Debug Android APK | Build successful | `evidence/build-and-tests.txt` |
| Input-validation unit tests | 8 passed, 0 failures | `evidence/TEST-edu.wichita.questling.ValidationTest.xml` |
| Room / SQLite tests using Robolectric native SQLite | 16 passed, 0 failures | `evidence/TEST-edu.wichita.questling.DatabaseTest.xml` |
| On-device UI cases D01-D09 | Passed in one ordered walkthrough | `evidence/walkthroughD01ToD09.txt` |
| On-device cases D10-D11, after host force-stop | Passed in a fresh app process | `evidence/resumeD10ToD11.txt` |
| Android lint | 0 errors; 7 dependency-version advisory warnings | `evidence/lint-results.txt` |
| Exported standalone SQLite schema and Check-in 2 sample data | 3 assignments, 4 links, 1 star; no foreign-key violations | `docs/schema.sql`, `docs/sample_data.sql` |

## Test environment

- Windows host, JDK 17, Gradle 8.11.1, Android Gradle Plugin 8.9.2.
- App compiled against Android SDK 35; minimum supported API declared as 26.
- Real Android Emulator, Pixel 4 profile, Android 11 / API 30, x86_64 Google APIs image.
- Robolectric tests use Android API 28 and native SQLite.
- The UI walkthrough was verified on API 30, not every supported Android version or screen size.

## Recording

`evidence/Questling_Video_Demo.mp4` shows actual emulator interaction driven by the automated UI walkthrough, with gradual character-by-character text entry for readability. Captions are derived from logged test-step timestamps. It is narrated by myself; no synthetic voice or simulated app screens were used. The raw recording is retained locally as `Questling_Demo_Raw.mp4` but omitted from the submission ZIP to avoid duplication.

The host explicitly force-stopped the app between the two test stages. Log entries show separate process IDs for D01-D09 and D10-D11. The persisted edited title and remaining Writing tag are asserted after restart.

The recording uses the same app logic as the final APK. A final backup-metadata compatibility adjustment was made while packaging, followed by a successful build and lint check; it does not change the recorded UI or data flow.

## SQL roadblock evidence

The added `diagnosesRoomIntegrityBoundary` test inspected SQLite's generated table and trigger definitions, then compared an isolated Room-only control with the actual callback-protected database. Captured output:

```text
CONTROL: Room-only schema accepted a whitespace-only course name.
DIRECT SQL REJECTED: Course name is required (code 1811 SQLITE_CONSTRAINT_TRIGGER)
FIX VERIFIED: raw invalid insert rejected; existing course count unchanged at 1.
```

The full SQL definitions and output are retained in the database test XML. `roadblock-verification.txt` records the successful full unit-test run. Section 5 of `CHECKIN3.md` explains the investigation and how to reproduce it.

The executed regression test printed:

```text
ROADBLOCK: joined COUNT(*)=2, Assignment COUNT(*)=1
```

The test creates one completed assignment linked to two tags. The naïve joined aggregate returns two rows; the final DAO counts Assignment rows directly and returns one. A separate test verifies that multiple tags do not duplicate list entries and that reopening removes the star.

## Corrections made during verification

- Android lint identified an API-27 navigation-bar style in the API-26 base theme. It was removed.
- The UI automation initially dismissed forms with an unnecessary Back action and then mismatched uppercase native dialog buttons. These test-driver errors were corrected before the passing recording.
- The persistence demo was split into two explicitly ordered runs to allow an actual host-driven force-stop between them.
- Database behavior is covered by passing tests for rejected foreign keys, restricted course deletion, cascading link cleanup, duplicate prevention, exact date boundaries, rollback, persistence and literal SQL-like search text.

The remaining lint advisories report newer dependency versions. Versions are intentionally pinned for this verified classroom build; no lint errors are suppressed.
