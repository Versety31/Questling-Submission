# Questling  AI Workflow

**Purpose:** Illustrate the development process for the  project.    
**AI tool:** OpenAI Codex.  
**Student responsibility:** Design and implement the application, run investigations and tests, write the submission, and record the demonstration.

## A. AI log

Each entry corresponds to the numbered conversation below.

| Entry | Work completed before asking AI | Permitted assistance requested | Student action and project outcome |
|---|---|---|---|
| 01 — Scope | Defined an offline Android assignment tracker with courses, assignments, completion, and stars. | Questions about scope and consistency. | Kept accounts and synchronization outside scope; defined stars from current completion status. |
| 02 — Relationships | Designed `Course`, `Assignment`, `Tag`, and `AssignmentTag`. | Review questions about keys and cardinality. | Confirmed the linking table’s composite key and support for untagged assignments. |
| 03 — Normalization | Drafted functional dependencies and a 1NF–3NF walkthrough. | Feedback on a suspected dependency error. | Corrected the distinction between partial and transitive dependencies; independently wrote the final explanation and ERD. |
| 04 — Integration | Implemented Room entities, DAO methods, repository logic, and Android forms. | Questions to check transaction boundaries. | Made assignment edits and tag-link replacement atomic; verified rollback. |
| 05 — Integrity | Implemented form validation and tested direct DAO writes. | Hints for investigating a whitespace-name acceptance problem. | Inspected generated SQLite schema, implemented triggers, and verified rejection of invalid writes. |
| 06 — Counting | Wrote an aggregate query that returned an incorrect star count. | A debugging hint without replacement code. | Inspected joined rows and changed the query to count completed assignments directly. |
| 07 — Testing | Wrote initial validation and database tests. | Suggestions for missing edge cases. | Independently wrote and executed additional tests, including dates, foreign keys, rollback, and persistence. |
| 08 — Demonstration | Defined D01–D11 and prepared a recording plan. | Feedback on whether the demonstration showed the expected outcomes. | Personally ran and recorded the app, including a force-stop and restart. |
| 09 — Submission | Drafted the technical report and AI disclosure. | A completeness check against supplied requirements. | Submitted student-written explanations, the ERD, video, test evidence, and full AI interaction records. |

## B. Chat history

### 01 — Establishing a manageable scope

**Student**

> My project is Questling, an offline Android assignment tracker. Students create courses and assignments, mark work complete, and earn stars. I want a small fantasy companion. Ask me questions that help check the scope; do not write my proposal.

**AI**

> What happens to a star when an assignment is reopened? Will the app need accounts or synchronization? What is the smallest companion feature that supports your assignment-tracking goal?

**Student**

> Reopening should remove the star. I will calculate stars from currently completed assignments instead of storing a separate total. Accounts and synchronization are outside scope. The companion will use simple artwork and encouraging messages. I will write those decisions into my proposal.

### 02 — Checking relationships and keys

**Student**

> I designed four tables:
>
> - `Course`, with primary key `course_id`.
> - `Assignment`, with primary key `assignment_id` and foreign key `course_id`.
> - `Tag`, with primary key `tag_id`.
> - `AssignmentTag`, containing `assignment_id` and `tag_id`.
>
> Ask me questions to check whether the linking table is correct.

**AI**

> Can the same assignment receive the same tag twice? Can an assignment exist without tags? Can one tag describe assignments from different courses?

**Student**

> Duplicate assignment–tag pairs should be prohibited, so I will use both IDs as the composite primary key. Each ID will also be a foreign key. Assignments exist independently of links, so zero tags is allowed. A reusable tag can describe assignments across courses.

### 03 — Understanding normalization

**Student**

> In my teaching example, I combined assignment, course, and tag details into rows identified by `(assignment_id, tag_id)`. I called `assignment_id → course_id → instructor` a partial dependency. Is my classification correct? Please give me a hint rather than rewriting the section.

**AI**

> Separate two questions: does an attribute depend on only part of the composite key, and does one non-key attribute determine another? Trace each dependency separately.

**Student**

> Assignment details depend on only `assignment_id`, so that is a partial dependency in the combined relation. Course details depend on `course_id`, giving a transitive dependency from the assignment ID. I will separate assignment and tag details for 2NF, then separate course details for 3NF. I will retain the same sample facts and check that joins reconstruct the original associations.

**Student**

> I completed the decomposition and drew the ERD myself. It shows one course to many assignments and the assignment–tag relationship through `AssignmentTag`. I also checked that an untagged assignment remains representable.

### 04 — Integrating the database and interface

**Student**

> I implemented the Android forms and Room DAO. Saving an assignment currently updates the assignment, deletes its old tag links, and inserts the new links. What failure should I investigate before considering this finished? Do not write the implementation.

**AI**

> Consider what remains in the database if a new tag-link insert fails after the earlier operations succeed. Which changes need to succeed or fail together?

**Student**

> Otherwise, the assignment could have its new title but lose its old tags. I moved those operations into one Room transaction. I wrote a test that attempts an edit with a nonexistent tag ID. The write fails, and the original title and tag links remain.

### 05 — Investigating database integrity

**Student**

> My form rejects a course name containing only spaces, but a direct DAO insert accepted it in a test database. The entity marks the name as non-null. What should I inspect first?

**AI**

> Check whether your rule is “a value exists” or “the value contains meaningful characters.” Inspect the generated SQLite table definition rather than relying only on the Java annotation.

**Student**

> I inspected `sqlite_master`. The generated column has `NOT NULL`, but a string containing a space is not null. The table does not enforce my trimmed-name rule.

**Student**

> I implemented INSERT and UPDATE triggers that reject a name when its trimmed length is zero. I kept the form validation for helpful feedback. A direct SQL insert of a whitespace-only name now fails with “Course name is required,” and the existing course count is unchanged.

**AI**

> That checks enforcement below the form. Keep the distinction clear in your report: form validation helps the user, while the database safeguard protects other write paths.

### 06 — Diagnosing an incorrect star count

**Student**

> I wrote this query:
>
> ```sql
> SELECT COUNT(*)
> FROM Assignment a
> JOIN AssignmentTag x
>     ON x.assignment_id = a.assignment_id
> WHERE a.is_completed = 1;
> ```
>
> One completed assignment with two tags returns 2. Give me a hint without supplying the corrected query.

**AI**

> Inspect the joined rows before counting them. Does each row represent one assignment or one assignment–tag association?

**Student**

> I selected the assignment ID and tag ID. The assignment appears twice, once for each tag. I changed my query to:
>
> ```sql
> SELECT COUNT(*)
> FROM Assignment
> WHERE is_completed = 1;
> ```
>
> I tested completed assignments with zero, one, and two tags. Each contributes one star. Reopening removes its star.

### 07 — Expanding tests

**Student**

> I have written tests for valid saves and blank titles. Suggest additional cases for my existing implementation without generating the tests.

**AI**

> Consider impossible dates, whitespace-only names, nonexistent foreign keys, duplicate tag links, repeated completion, deletion behavior, transaction rollback, and persistence. For your seven-day filter, check both ends of the interval.

**Student**

> I independently wrote the additional tests. My seven-day interval includes today through today plus six days and excludes today plus seven days. I also checked that deleting a tag preserves its assignments and that a course with assignments cannot be deleted.

**Student**

> In this example’s completed implementation, my recorded run contains 8 passing validation tests and 16 passing database tests. I saved the actual test output and documented the emulator configuration. I will not claim that these tests cover every device or possible input.

### 08 — Recording the demonstration

**Student**

> My demonstration follows D01–D11: create records, reject invalid inputs, save an assignment with tags, complete and reopen it, filter, edit, reject deletion of a referenced course, delete a tag, restart, then delete the assignment and course. What should I make visible?

**AI**

> Show the expected result after each action. For persistence, demonstrate a genuine app stop and relaunch. Distinguish deleting a tag association from deleting an assignment.

**Student**

> I personally ran the app and recorded these steps. I showed the validation messages and saved results, force-stopped and relaunched the app, and confirmed that the edited assignment remained. I used the same case IDs in the video and written test table.

### 09 — Preparing the final submission and disclosure

**Student**

> I wrote the report myself. It includes the architecture, ERD, validation rules, D01–D11, and the SQL investigations I performed. I also collected this conversation. Based on the requirements I supplied, what should I check before submitting?

**AI**

> Check that each required deliverable is accessible, that your troubleshooting account distinguishes observed results from expected results, and that the disclosure records the exact assistance used. Confirm that your use falls within the written permission; a log alone does not establish authorization.

**Student**

> I will submit the source code, video, report, ERD, test evidence, AI log, and complete relevant chat records. My log credits the AI with review questions, debugging hints, and suggested tests. I will identify any generated material I actually incorporated rather than describing it as independently authored.
