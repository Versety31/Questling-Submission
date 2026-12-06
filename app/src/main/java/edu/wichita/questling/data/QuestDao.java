package edu.wichita.questling.data;

import androidx.room.*;
import java.util.List;

@Dao
public interface QuestDao {
    @Query("SELECT * FROM Course ORDER BY course_name COLLATE NOCASE") List<Course> courses();
    @Query("SELECT * FROM Tag ORDER BY tag_name COLLATE NOCASE") List<Tag> tags();
    @Query("SELECT * FROM Assignment WHERE assignment_id=:id") Assignment assignment(long id);
    @Query("SELECT tag_id FROM AssignmentTag WHERE assignment_id=:id") List<Long> tagIds(long id);
    @Query("SELECT COUNT(*) FROM Assignment WHERE is_completed=1") int stars();
    @Query("SELECT COUNT(*) FROM Assignment WHERE course_id=:id") int courseCount(long id);
    @Query("SELECT COUNT(*) FROM AssignmentTag WHERE tag_id=:id") int tagCount(long id);
    @Query("SELECT COUNT(*) FROM Course WHERE course_id=:id") int courseExists(long id);

    // EXISTS filters tags without multiplying Assignment rows. GROUP_CONCAT is display only.
    @Query("SELECT a.*, c.course_name, c.color, " +
        "(SELECT GROUP_CONCAT(t.tag_name, ', ') FROM Tag t JOIN AssignmentTag x " +
        "ON x.tag_id=t.tag_id WHERE x.assignment_id=a.assignment_id) AS tags " +
        "FROM Assignment a JOIN Course c ON c.course_id=a.course_id " +
        "WHERE (:course=0 OR a.course_id=:course) " +
        "AND (:tag=0 OR EXISTS (SELECT 1 FROM AssignmentTag x " +
        "WHERE x.assignment_id=a.assignment_id AND x.tag_id=:tag)) " +
        "AND (instr(lower(a.title),lower(:search))>0 OR instr(lower(c.course_name),lower(:search))>0) " +
        "AND (:status='All' OR (:status='Active' AND a.is_completed=0) " +
        "OR (:status='Completed' AND a.is_completed=1) " +
        "OR (:status='Overdue' AND a.is_completed=0 AND a.due_date<:today) " +
        "OR (:status='Next 7 days' AND a.is_completed=0 AND a.due_date>=:today AND a.due_date<:end)) " +
        "ORDER BY a.is_completed, a.due_date, a.assignment_id")
    List<QuestRow> quests(String status, long course, long tag, String search, String today, String end);

    @Insert long insertCourse(Course course);
    @Update int updateCourse(Course course);
    @Query("DELETE FROM Course WHERE course_id=:id") void deleteCourse(long id);
    @Insert long insertTag(Tag tag);
    @Update int updateTag(Tag tag);
    @Query("DELETE FROM Tag WHERE tag_id=:id") void deleteTag(long id);
    @Insert long insertAssignment(Assignment assignment);
    @Update int updateAssignment(Assignment assignment);
    @Query("DELETE FROM Assignment WHERE assignment_id=:id") void deleteAssignment(long id);
    @Query("UPDATE Assignment SET is_completed=:completed WHERE assignment_id=:id") int complete(long id, int completed);
    @Insert void insertLink(AssignmentTag link);
    @Query("DELETE FROM AssignmentTag WHERE assignment_id=:id") void clearLinks(long id);
}
