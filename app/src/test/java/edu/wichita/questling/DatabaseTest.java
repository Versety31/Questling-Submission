package edu.wichita.questling;

import android.content.Context;
import android.database.Cursor;
import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import edu.wichita.questling.data.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.SQLiteMode;
import java.util.*;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=28)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public class DatabaseTest {
    QuestDatabase db;QuestRepository repo;long course,writing,research;
    @Before public void setup() {
        Context context=ApplicationProvider.getApplicationContext();
        db=Room.inMemoryDatabaseBuilder(context,QuestDatabase.class).allowMainThreadQueries()
            .addCallback(QuestDatabase.INTEGRITY).build();repo=new QuestRepository(db);
        Course c=new Course();c.course_name="Database";course=repo.dao.insertCourse(c);
        Tag t=new Tag();t.tag_name="Writing";writing=repo.dao.insertTag(t);
        t=new Tag();t.tag_name="Research";research=repo.dao.insertTag(t);
    }
    @After public void close(){db.close();}
    private Assignment assignment(String title,String date) {Assignment a=new Assignment();a.course_id=course;a.title=title;a.due_date=date;return a;}
    private List<QuestRow> rows(String status,long tag) {return repo.dao.quests(status,0,tag,"","2026-12-02","2026-12-09");}
    private int scalar(String sql){try(Cursor c=db.query(sql,null)){c.moveToFirst();return c.getInt(0);}}

    @Test public void savesAndEditsAssignmentAndTags() {
        long id=repo.saveAssignment(assignment("Draft","2026-12-03"),Arrays.asList(writing,research));
        Assignment a=repo.dao.assignment(id);a.title="Revised";
        repo.saveAssignment(a,Collections.singletonList(research));
        assertEquals("Revised",repo.dao.assignment(id).title);
        assertEquals(Collections.singletonList(research),repo.dao.tagIds(id));
    }
    @Test public void supportsUntaggedAssignments() {
        repo.saveAssignment(assignment("No tags","2026-12-02"),Collections.emptyList());
        assertEquals(1,rows("All",0).size());assertEquals(0,rows("All",writing).size());
    }
    @Test public void filtersExactSevenDayBoundaryAndOverdue() {
        for(String date:Arrays.asList("2026-12-01","2026-12-02","2026-12-08","2026-12-09"))
            repo.saveAssignment(assignment(date,date),Collections.emptyList());
        assertEquals(2,rows("Next 7 days",0).size());assertEquals(1,rows("Overdue",0).size());
        long today=rows("Next 7 days",0).get(0).assignment.assignment_id;repo.complete(today,true);
        assertEquals(1,rows("Next 7 days",0).size());assertEquals(1,rows("Completed",0).size());
    }
    @Test public void tagsDoNotDuplicateQuestsOrStars() {
        long id=repo.saveAssignment(assignment("Two tags","2026-12-02"),Arrays.asList(writing,research));
        repo.complete(id,true);repo.complete(id,true);
        assertEquals(1,rows("All",0).size());assertEquals(1,repo.dao.stars());
        assertEquals(1,rows("All",writing).size());repo.complete(id,false);assertEquals(0,repo.dao.stars());
    }
    @Test public void reproducesJoinFanOutRoadblock() {
        long id=repo.saveAssignment(assignment("Completed with two tags","2026-12-02"),Arrays.asList(writing,research));repo.complete(id,true);
        int naive=scalar("SELECT COUNT(*) FROM Assignment a JOIN AssignmentTag x ON x.assignment_id=a.assignment_id WHERE a.is_completed=1");
        int correct=repo.dao.stars();
        System.out.println("ROADBLOCK: joined COUNT(*)="+naive+", Assignment COUNT(*)="+correct);
        assertEquals(2,naive);assertEquals(1,correct);
    }
    @Test public void failedTagWriteRollsBackEntireEdit() {
        long id=repo.saveAssignment(assignment("Original","2026-12-02"),Collections.singletonList(writing));
        Assignment a=repo.dao.assignment(id);a.title="Should roll back";
        assertThrows(Exception.class,()->repo.saveAssignment(a,Arrays.asList(research,99999L)));
        assertEquals("Original",repo.dao.assignment(id).title);assertEquals(Collections.singletonList(writing),repo.dao.tagIds(id));
    }
    @Test public void foreignKeyRejectsUnknownCourse() {
        Assignment a=assignment("Invalid FK","2026-12-02");a.course_id=9999;
        assertThrows(Exception.class,()->repo.dao.insertAssignment(a));assertEquals(0,rows("All",0).size());
    }
    @Test public void courseDeletionRestrictedInRepositoryAndSql() {
        repo.saveAssignment(assignment("Keep course","2026-12-02"),Collections.emptyList());
        assertThrows(IllegalArgumentException.class,()->repo.deleteCourse(course));
        assertThrows(Exception.class,()->repo.dao.deleteCourse(course));assertEquals(1,repo.dao.courses().size());
    }
    @Test public void deletingTagCascadesOnlyLinks() {
        long id=repo.saveAssignment(assignment("Keep assignment","2026-12-02"),Arrays.asList(writing,research));
        repo.dao.deleteTag(writing);assertNotNull(repo.dao.assignment(id));assertEquals(Collections.singletonList(research),repo.dao.tagIds(id));
    }
    @Test public void deletingAssignmentPreservesCourseAndTags() {
        long id=repo.saveAssignment(assignment("Delete me","2026-12-02"),Collections.singletonList(writing));
        repo.dao.deleteAssignment(id);assertTrue(repo.dao.tagIds(id).isEmpty());assertEquals(2,repo.dao.tags().size());assertEquals(1,repo.dao.courses().size());
    }
    @Test public void duplicateLinksAreRejected() {
        long id=repo.saveAssignment(assignment("Unique link","2026-12-02"),Collections.singletonList(writing));
        assertThrows(Exception.class,()->repo.dao.insertLink(new AssignmentTag(id,writing)));
    }
    @Test public void duplicateTagNamesAreRejected() {
        Tag t=new Tag();t.tag_name=" writing ";assertThrows(IllegalArgumentException.class,()->repo.saveTag(t));
        t.tag_name="Writing";assertThrows(Exception.class,()->repo.dao.insertTag(t));
    }
    @Test public void triggersGuardWritesBypassingRepository() {
        Assignment a=assignment(" ","2026-12-02");assertThrows(Exception.class,()->repo.dao.insertAssignment(a));
        a.title="Quest";a.priority="Urgent";assertThrows(Exception.class,()->repo.dao.insertAssignment(a));
        a.priority="High";a.is_completed=9;assertThrows(Exception.class,()->repo.dao.insertAssignment(a));
        Course c=new Course();c.course_name=" ";assertThrows(Exception.class,()->repo.dao.insertCourse(c));
    }
    @Test public void diagnosesRoomIntegrityBoundary() {
        Context context=ApplicationProvider.getApplicationContext();
        // Diagnostic control: identical Room entities, deliberately omit the integrity callback.
        QuestDatabase control=Room.inMemoryDatabaseBuilder(context,QuestDatabase.class)
            .allowMainThreadQueries().build();
        try {
            try(Cursor c=control.query("SELECT sql FROM sqlite_master WHERE type='table' AND name='Course'",null)) {
                assertTrue(c.moveToFirst());
                System.out.println("ROOM TABLE SQL: "+c.getString(0));
            }
            Course blank=new Course();blank.course_name=" ";
            control.dao().insertCourse(blank);
            assertEquals(1,control.dao().courses().size());
            System.out.println("CONTROL: Room-only schema accepted a whitespace-only course name.");
        } finally {control.close();}
        try(Cursor c=db.query("SELECT sql FROM sqlite_master WHERE type='trigger' AND name='validate_Course_INSERT'",null)) {
            assertTrue(c.moveToFirst());
            System.out.println("INTEGRITY TRIGGER SQL: "+c.getString(0));
        }
        int before=scalar("SELECT COUNT(*) FROM Course");
        Exception rejected=assertThrows(Exception.class,()->db.getOpenHelper().getWritableDatabase()
            .execSQL("INSERT INTO Course (course_name, instructor, color) VALUES (' ', '', 'Lavender')"));
        System.out.println("DIRECT SQL REJECTED: "+rejected.getMessage());
        assertEquals(before,scalar("SELECT COUNT(*) FROM Course"));
        System.out.println("FIX VERIFIED: raw invalid insert rejected; existing course count unchanged at "+before+".");
    }
    @Test public void literalSearchDoesNotInterpretSqlOrWildcards() {
        repo.saveAssignment(assignment("100% done","2026-12-02"),Collections.emptyList());
        assertEquals(1,repo.dao.quests("All",0,0,"%","2026-12-02","2026-12-09").size());
        assertEquals(0,repo.dao.quests("All",0,0,"' OR 1=1 --","2026-12-02","2026-12-09").size());
    }
    @Test public void fileDatabaseSurvivesCloseAndReopen() {
        Context context=ApplicationProvider.getApplicationContext();String name="persistence-test.db";context.deleteDatabase(name);
        QuestDatabase disk=Room.databaseBuilder(context,QuestDatabase.class,name).allowMainThreadQueries().addCallback(QuestDatabase.INTEGRITY).build();
        Course c=new Course();c.course_name="Persistent";disk.dao().insertCourse(c);disk.close();
        disk=Room.databaseBuilder(context,QuestDatabase.class,name).allowMainThreadQueries().addCallback(QuestDatabase.INTEGRITY).build();
        assertEquals("Persistent",disk.dao().courses().get(0).course_name);disk.close();context.deleteDatabase(name);
    }
}
