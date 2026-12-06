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

These cases guide the demo video, in order. The demo starts from a fresh installation on an emulator. T is the device's current date.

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

Additional automated cases cover the exact seven-day boundary, overdue classification, unknown foreign keys, duplicate links, duplicate tags, transaction rollback, SQL-like search text, and repeated completion. Results are recorded in `TEST_RESULTS.md`.

## 5. Overcoming an ORM abstraction roadblock

### The roadblock: Room's constraints looked complete, but were not

> **[Pascal — replace this paragraph with how you actually noticed the problem, in your own words: when it happened, what you saw, and what you first assumed. Two or three sentences are enough.]**

Room generated the `Course` table from my entity class, and I expected its NOT NULL constraint to stop empty course names. It does not. NOT NULL only rejects a missing value. A name made only of spaces is still a value, so SQLite accepts it. The Java entity gave no hint of this; the gap was only visible in the SQL that Room actually created.

### How I got below the abstraction

1. **Reproduce it without the form.** In `DatabaseTest.diagnosesRoomIntegrityBoundary`, I built a database from the same Room entities but without my integrity callback, then inserted a course named `" "` through the DAO. The insert succeeded.
2. **Read the SQL Room generated.** Instead of trusting the entity class, I queried SQLite's own schema:

   ```sql
   SELECT sql FROM sqlite_master
   WHERE type = 'table' AND name = 'Course';
   ```

   The table definition had NOT NULL constraints but no rule about trimmed names. The exact definition is saved in the test XML's `system-out` section.
3. **Fix it in the database, not only in the form.** Room's `@Entity` annotations cannot declare a custom CHECK constraint, so the `QuestDatabase.INTEGRITY` callback installs INSERT and UPDATE triggers when the database opens:

   ```sql
   CREATE TRIGGER IF NOT EXISTS validate_Course_INSERT
   BEFORE INSERT ON Course
   WHEN length(trim(NEW.course_name)) = 0
   BEGIN SELECT RAISE(ABORT, 'Course name is required'); END;
   ```

   The same pattern protects tag names, assignment titles, priority, completion status and the date format.
4. **Verify with raw SQL.** On the protected database, the test confirms the trigger exists in `sqlite_master`, then runs an insert directly on the SQLite connection, skipping both the form and the DAO:

   ```sql
   INSERT INTO Course (course_name, instructor, color)
   VALUES (' ', '', 'Lavender');
   ```

   SQLite rejects it with `Course name is required (SQLITE_CONSTRAINT_TRIGGER)`, and the course count stays the same.
5. **Keep it covered.** `triggersGuardWritesBypassingRepository` also checks blank titles, invalid priorities and invalid completion values through direct DAO calls, so a future change cannot quietly remove the protection.

To rerun the check:

```powershell
.\gradlew.bat testDebugUnitTest --tests "edu.wichita.questling.DatabaseTest.diagnosesRoomIntegrityBoundary"
```

Evidence: `evidence/TEST-edu.wichita.questling.DatabaseTest.xml` and `evidence/roadblock-verification.txt`.

### A second pitfall: joined rows are not assignments

Stars are one per completed assignment. A count over a join with the tag table looks reasonable but is wrong:

```sql
SELECT COUNT(*)
FROM Assignment a
JOIN AssignmentTag x ON x.assignment_id = a.assignment_id
WHERE a.is_completed = 1;
-- One completed assignment with two tags returns 2.
```

The ORM hides how many SQL rows sit behind a result, so `reproducesJoinFanOutRoadblock` runs this SQL directly with `RoomDatabase.query` and reads the cursor. The join produces one row per tag link. The fix is to count the table that earns the reward:

```sql
SELECT COUNT(*) FROM Assignment WHERE is_completed = 1;
-- Returns 1.
```

The assignment list avoids the same problem by filtering tags with `EXISTS` instead of joining them, so each assignment appears once and untagged assignments stay visible.

## 6. Troubleshooting reflection

The main lesson was that a high-level framework can make a schema look safer than it is. Reading the entity class told me what Room would do with Java objects; only reading the generated SQL and writing to SQLite directly told me what the database would actually accept. I now treat front-end validation and database rules as two separate layers: the form gives the user a clear message, and the database protects the data when a write skips the form.

## 7. Scope

This is a local, single-user classroom Android app. It has no login, remote API, synchronization or backup.

Requirements: https://github.com/codyfarlow1/CS665Project

Technical references: https://developer.android.com/training/data-storage/room and https://developer.android.com/jetpack/androidx/releases/room
