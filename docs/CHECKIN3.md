# Questling Check-in 3

**Pascal Mukomene**  
High-Level Integration and Demonstration

## 1. Implemented application

Questling implements the local Android assignment tracker described in Check-in 1 and the four-table tag extension from Check-in 2. The app uses Java, native Android views, Room 2.6.1 and SQLite. Course labels remain visible alongside the whimsical quest theme. No web backend or API server is required: Room is the ORM integration layer for the on-device database.

The ER diagram deferred from Check-in 2 is included below.

![Questling ER diagram](ER_DIAGRAM.png)

```mermaid
erDiagram
    Course ||--o{ Assignment : contains
    Assignment ||--o{ AssignmentTag : has
    Tag ||--o{ AssignmentTag : labels
    Course {
        INTEGER course_id PK
        TEXT course_name
        TEXT instructor
        TEXT color
    }
    Assignment {
        INTEGER assignment_id PK
        INTEGER course_id FK
        TEXT title
        TEXT description
        TEXT due_date
        TEXT priority
        INTEGER is_completed
    }
    Tag {
        INTEGER tag_id PK
        TEXT tag_name UK
    }
    AssignmentTag {
        INTEGER assignment_id PK,FK
        INTEGER tag_id PK,FK
    }
```

Each assignment belongs to one course. A course may have zero assignments. Assignments and tags have a many-to-many relationship resolved by AssignmentTag. The pair of IDs is its primary key; individual IDs are also foreign keys. Neither course names nor instructor names are assumed unique.

## 2. Application architecture

```text
Android form / button (MainActivity)
    -> Validation (reject invalid user input)
    -> background executor (keep database work off the UI thread)
    -> QuestRepository (business rules and transactions)
    -> QuestDao (Room annotations and bound SQL parameters)
    -> Room-generated implementation
    -> SQLite tables, foreign keys, indexes and triggers
    -> result loaded back into the Android UI
```

The DAO is an interface. Room generates its implementation during compilation and verifies the queries against the entity schema. Generated code can be inspected under `app/build/generated/ap_generated_sources/debug/out/edu/wichita/questling/data/` after a build. The exported schema is in `app/schemas/`.

### Example: saving an assignment and its tags

The form checks the title, selected course, date, priority and description. The repository repeats validation because it should remain safe when called without that form. A Room transaction then:

1. Confirms that the course still exists.
2. Inserts or updates the assignment.
3. Removes the assignment's previous tag associations.
4. Inserts the selected tag associations.

If a selected tag does not exist, SQLite rejects its foreign key. The transaction rolls back the entire operation, including the assignment edit and deleted links. A test deliberately supplies an invalid tag ID and verifies that the original title and tag links survive.

### Example: marking work complete

```java
@Query("UPDATE Assignment SET is_completed=:completed WHERE assignment_id=:id")
int complete(long id, int completed);

@Query("SELECT COUNT(*) FROM Assignment WHERE is_completed=1")
int stars();
```

Completion sets a state; it does not increment a reward counter. Setting the same state twice therefore cannot add extra stars. Stars are derived from the database each time the screen refreshes.

## 3. Front-end validation and database integrity

| Rule | User interface / repository | SQLite enforcement |
|---|---|---|
| Required names | Trim; reject blank course, assignment and tag names | NOT NULL plus validation triggers |
| Name lengths | Course 80, title 120, tag 30 characters | Application boundary rule |
| Dates | ISO format and strict `LocalDate.parse`; reject February 30 | NOT NULL and ISO-shaped text trigger; calendar validity remains an app rule |
| Priority | Low, Medium or High | Validation trigger |
| Completion | 0 or 1 | Validation trigger |
| Valid course | Selected existing course required | Foreign key with ON DELETE RESTRICT |
| Valid tag links | Select existing tags | Foreign keys with ON DELETE CASCADE |
| No duplicate link | Repository deduplicates selected IDs | Composite primary key |
| Unique tag names | Trimmed and checked ignoring case | Unique index on exact tag name |
| Safe searches | User text passed as a parameter | Room binds parameters; text is not concatenated into SQL |

Room's entity annotations generate primary keys, foreign keys, indexes and NOT NULL constraints. Arbitrary CHECK constraints are not exposed by the entity annotations used here, so database callbacks install INSERT/UPDATE triggers for the additional checks. `DatabaseTest.triggersGuardWritesBypassingRepository` tests direct DAO writes that skip front-end validation.

Deletion is explicit and confirmed. Deleting a tag deletes its associations, not the assignments. Deleting an assignment deletes its links, not its course or reusable tags. A course containing assignments cannot be deleted.

## 4. Required demo test cases

Use these same cases in the video and when testing manually. Start with a fresh test installation; do not clear personal data merely to repeat a demo. Record a separate emulator. T is the device's current date.

| ID | Action | Expected visible outcome |
|---|---|---|
| D01 | Start empty; create course Database and tags Writing and Research | Course and tags appear in their lists |
| D02 | Try saving an assignment with an empty title | Required-title error; form stays open; nothing saved |
| D03 | Enter a title, then date 2026-02-30 | Invalid-date error; nothing saved |
| D04 | Save Schema Draft, course Database, date T+1, both tags | Exactly one assignment appears with both tag names |
| D05 | Complete Schema Draft, then reopen it | Stars change 0 to 1 to 0; status changes accordingly |
| D06 | Filter by Writing; show Next 7 days and Completed | Matching assignment is included; empty Completed result after reopening |
| D07 | Edit assignment title and description | Saved changes appear after refresh |
| D08 | Try deleting Database while it contains the assignment | Clear rejection; course and assignment remain |
| D09 | Delete Research | Assignment remains with Writing only |
| D10 | Force-stop and relaunch the app | Saved course, assignment, tag and status persist |
| D11 | Delete the assignment, then delete Database | Both deletions succeed; reusable Writing tag remains |

Additional automated cases cover the exact seven-day boundary, overdue classification, unknown foreign keys, duplicate links, duplicate tags, transaction rollback, SQL-like search text, and repeated completion. Check `TEST_RESULTS.md` for executed results rather than assuming that listed cases passed.

## 5. Overcoming an ORM abstraction roadblock

### Problem: generated constraints do not enforce every business rule

Questling needs to reject blank course names even when a write bypasses the Android form. Room maps the Java entities to SQLite tables, but the generated NOT NULL constraint only rejects null; a string containing a space is still a non-null value. The entity annotations used in this project do not express the `length(trim(course_name)) > 0` rule. Front-end validation alone therefore leaves a gap at the database boundary.

The implemented solution is the `QuestDatabase.INTEGRITY` callback. The following investigation was performed during Check-in 3 verification to inspect that abstraction boundary and verify the solution. It uses isolated in-memory databases and does not alter the user's journal. It is a controlled diagnosis of the existing design.

### Investigation, step by step

1. **Isolate the ORM layer.** `DatabaseTest.diagnosesRoomIntegrityBoundary` builds a control database with the same Room entities but deliberately omits the integrity callback. Inserting a course named `" "` through the DAO succeeds. This shows why generated entity constraints alone are insufficient.
2. **Inspect the underlying SQL.** Instead of relying on the Java entity or form, the test calls `RoomDatabase.query` and reads SQLite's own schema:

   ```sql
   SELECT sql FROM sqlite_master
   WHERE type = 'table' AND name = 'Course';
   ```

   The emitted table definition contains NOT NULL constraints but no trimmed-name check. The exact definition is retained in the test XML's `system-out` section.
3. **Apply the database-level fix.** The actual app registers the integrity callback when opening Room. It installs INSERT and UPDATE triggers; the course INSERT trigger is:

   ```sql
   CREATE TRIGGER IF NOT EXISTS validate_Course_INSERT
   BEFORE INSERT ON Course
   WHEN length(trim(NEW.course_name)) = 0
   BEGIN SELECT RAISE(ABORT, 'Course name is required'); END;
   ```

   The same pattern protects tag names and assignment values. Front-end and repository validation still provide friendly errors before ordinary writes reach these safeguards.
4. **Bypass the higher-level write path.** In the fixed database, the test reads the installed trigger from `sqlite_master`, then calls the writable SQLite connection directly:

   ```sql
   INSERT INTO Course (course_name, instructor, color)
   VALUES (' ', '', 'Lavender');
   ```

   SQLite rejects the insert with the trigger's message. The test checks that the existing course count is unchanged. This verifies enforcement independently of the form and DAO insert method.
5. **Keep regression coverage.** The diagnostic checks both the unprotected control and the protected database. `triggersGuardWritesBypassingRepository` additionally checks blank assignment titles, invalid priorities, invalid completion values, and blank course names through direct DAO calls.

### What the investigation establishes

Room's generated schema and type-safe interface do not establish every application invariant. The debugging method is to inspect actual SQLite schema, reproduce the questionable write below the UI layer, then verify the database rejects it after applying the constraint. The triggers complement validation; they do not replace it. For example, a date-shaped string still needs calendar validation in the application.

To repeat the investigation from the project folder with the documented Android/JDK setup:

```powershell
.\gradlew.bat testDebugUnitTest --tests "edu.wichita.questling.DatabaseTest.diagnosesRoomIntegrityBoundary"
```

Open `app/build/reports/tests/testDebugUnitTest/index.html` for the result. Submitted evidence is in `evidence/TEST-edu.wichita.questling.DatabaseTest.xml` and `evidence/roadblock-verification.txt`.

### Additional SQL example: joined rows are not assignments

The regression test `reproducesJoinFanOutRoadblock` creates one completed assignment with two tags. A naïve aggregate over a joined relation produces the wrong reward count:

```sql
SELECT COUNT(*)
FROM Assignment a
JOIN AssignmentTag x ON x.assignment_id = a.assignment_id
WHERE a.is_completed = 1;
-- Observed in the test: 2 joined rows, although there is only 1 assignment.
```

An ORM result object can make it easy to overlook the number of underlying SQL rows. To bypass that abstraction, the test calls `RoomDatabase.query` with the SQL directly and reads the cursor. The joined relation has one row per tag association, so the completed assignment appears twice.

The fix is to count the entity that earns the reward:

```sql
SELECT COUNT(*) FROM Assignment WHERE is_completed = 1;
-- Observed in the test: 1.
```

The assignment list avoids the same issue: it joins Course, which contributes one row per assignment, and filters tags with `EXISTS`. Tag names are concatenated only for display; the stored relationship stays normalized in AssignmentTag. Untagged assignments remain visible.

```sql
SELECT a.*
FROM Assignment a
WHERE EXISTS (
    SELECT 1 FROM AssignmentTag x
    WHERE x.assignment_id = a.assignment_id AND x.tag_id = :tag
);
```

This is a deliberate, executed reproduction of a development pitfall, not a claim that the final application shipped with the bug. The test output is retained with the submission evidence.

## 6. How to show the code in class

1. Open Course.java, Assignment.java, Tag.java and AssignmentTag.java beside the ER diagram. Point out the keys.
2. Open QuestDao.java. Explain `:id` as a bound parameter and show the `stars` query.
3. Open Validation.java. Explain how an impossible date is rejected before a write.
4. Open QuestRepository.java at `saveAssignment`. Explain why assignment and tag changes share one transaction.
5. Open DatabaseTest.java at `diagnosesRoomIntegrityBoundary`. Show the generated table SQL, the successful invalid insert in the control database, and the rejected raw SQL insert with the integrity trigger enabled. Then explain `reproducesJoinFanOutRoadblock` and `failedTagWriteRollsBackEntireEdit` as additional checks.
6. Run the app and walk through D01-D11.

## 7. Troubleshooting reflection

The verified investigation showed that Room's generated constraints do not enforce every application rule. A NOT NULL column can still contain whitespace, so checking only the entity definition would miss this issue. Inspecting SQLite's table definition and executing a direct SQL insert exposed the difference between a non-null value and a meaningful course name.

The solution combines front-end validation with database triggers. Front-end validation gives users clear feedback, while triggers protect data when a write bypasses the form. Comparing an unprotected test database with the protected database verified why the additional safeguard is necessary.

## 8. Presentation questions and answers

**Why is AssignmentTag needed?** An assignment can have several tags, and each tag can belong to several assignments. The linking table represents this many-to-many relationship without storing a list inside a single cell. Its composite primary key prevents duplicate assignment-tag pairs.

**How does Room connect the screens to SQLite?** The screen collects input, validation checks it, and the repository applies business rules. The repository calls DAO methods. Room generates the implementation that executes those methods against SQLite. Results return to the screen for display, with database work kept off the UI thread.

**Why does NOT NULL allow spaces?** NULL means no value. A string containing spaces is an existing text value, so it passes NOT NULL even though it is not a useful name. An empty string is also different from NULL.

**How does the trigger reject that name?** Before an insert or update, it trims the name and checks its length. If the result is zero, RAISE(ABORT, ...) rejects the write with a clear error message.

**Why save an assignment and its tags in one transaction?** They form one logical operation. If saving a tag association fails, the assignment edit and association changes must roll back together. This prevents partially saved data and preserves the previous state.

For the app presentation, follow D01-D11 in Section 4 alongside [the recorded demonstration](../evidence/Questling_Demo.mp4). Explain each action and its expected result, then use Section 5 to demonstrate the separate SQL diagnostic.

## 9. Scope

This is a local, single-user classroom Android app. It has no login, remote API, synchronization or backup.

Requirements: https://github.com/codyfarlow1/CS665Project

Technical references: https://developer.android.com/training/data-storage/room and https://developer.android.com/jetpack/androidx/releases/room
