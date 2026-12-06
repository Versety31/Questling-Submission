-- Optional teaching data from Check-in 2, for a NEW standalone database only.
-- Run schema.sql first. Dates are deliberately preserved from the earlier submission.
BEGIN TRANSACTION;
INSERT INTO Course(course_id,course_name,instructor,color) VALUES
 (10,'Introduction to Database','Dr. Lee','#8B5CF6'),
 (20,'English Composition','Prof. Rivera','#22C55E');
INSERT INTO Assignment(assignment_id,course_id,title,description,due_date,priority,is_completed) VALUES
 (101,10,'Schema Draft','Draft initial tables','2026-11-02','High',0),
 (102,10,'SQL Practice','Complete join exercises','2026-11-04','Medium',1),
 (103,20,'Essay Outline','Outline argument','2026-11-05','High',0);
INSERT INTO Tag(tag_id,tag_name) VALUES (1,'Writing'),(2,'Research'),(3,'Practice');
INSERT INTO AssignmentTag(assignment_id,tag_id) VALUES (101,1),(101,2),(102,3),(103,1);
COMMIT;

-- Returns 1, exactly as in Check-in 2.
SELECT COUNT(*) AS earned_stars FROM Assignment WHERE is_completed=1;
