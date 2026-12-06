-- Generated from Room schema version 1. See QuestDatabase.java for integrity triggers.
-- Calendar validity and length limits are also checked by Validation.java.
PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS `Course` (`course_id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `course_name` TEXT NOT NULL, `instructor` TEXT, `color` TEXT NOT NULL);

CREATE TABLE IF NOT EXISTS `Assignment` (`assignment_id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `course_id` INTEGER NOT NULL, `title` TEXT NOT NULL, `description` TEXT, `due_date` TEXT NOT NULL, `priority` TEXT NOT NULL, `is_completed` INTEGER NOT NULL, FOREIGN KEY(`course_id`) REFERENCES `Course`(`course_id`) ON UPDATE NO ACTION ON DELETE RESTRICT );
CREATE INDEX IF NOT EXISTS `index_Assignment_course_id` ON `Assignment` (`course_id`);
CREATE INDEX IF NOT EXISTS `index_Assignment_is_completed_due_date` ON `Assignment` (`is_completed`, `due_date`);

CREATE TABLE IF NOT EXISTS `Tag` (`tag_id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `tag_name` TEXT NOT NULL);
CREATE UNIQUE INDEX IF NOT EXISTS `index_Tag_tag_name` ON `Tag` (`tag_name`);

CREATE TABLE IF NOT EXISTS `AssignmentTag` (`assignment_id` INTEGER NOT NULL, `tag_id` INTEGER NOT NULL, PRIMARY KEY(`assignment_id`, `tag_id`), FOREIGN KEY(`assignment_id`) REFERENCES `Assignment`(`assignment_id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`tag_id`) REFERENCES `Tag`(`tag_id`) ON UPDATE NO ACTION ON DELETE CASCADE );
CREATE INDEX IF NOT EXISTS `index_AssignmentTag_tag_id` ON `AssignmentTag` (`tag_id`);

CREATE TRIGGER IF NOT EXISTS validate_Course_INSERT
BEFORE INSERT ON Course
WHEN length(trim(NEW.course_name))=0
BEGIN SELECT RAISE(ABORT, 'Course name is required'); END;

CREATE TRIGGER IF NOT EXISTS validate_Course_UPDATE
BEFORE UPDATE ON Course
WHEN length(trim(NEW.course_name))=0
BEGIN SELECT RAISE(ABORT, 'Course name is required'); END;

CREATE TRIGGER IF NOT EXISTS validate_Tag_INSERT
BEFORE INSERT ON Tag
WHEN length(trim(NEW.tag_name))=0
BEGIN SELECT RAISE(ABORT, 'Tag name is required'); END;

CREATE TRIGGER IF NOT EXISTS validate_Tag_UPDATE
BEFORE UPDATE ON Tag
WHEN length(trim(NEW.tag_name))=0
BEGIN SELECT RAISE(ABORT, 'Tag name is required'); END;

CREATE TRIGGER IF NOT EXISTS validate_Assignment_INSERT
BEFORE INSERT ON Assignment
WHEN length(trim(NEW.title))=0 OR NEW.priority NOT IN ('Low','Medium','High') OR NEW.is_completed NOT IN (0,1) OR length(NEW.due_date)!=10 OR NEW.due_date NOT GLOB '[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]'
BEGIN SELECT RAISE(ABORT, 'Invalid assignment values'); END;

CREATE TRIGGER IF NOT EXISTS validate_Assignment_UPDATE
BEFORE UPDATE ON Assignment
WHEN length(trim(NEW.title))=0 OR NEW.priority NOT IN ('Low','Medium','High') OR NEW.is_completed NOT IN (0,1) OR length(NEW.due_date)!=10 OR NEW.due_date NOT GLOB '[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]'
BEGIN SELECT RAISE(ABORT, 'Invalid assignment values'); END;
