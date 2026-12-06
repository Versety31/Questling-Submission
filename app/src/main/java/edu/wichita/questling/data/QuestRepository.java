package edu.wichita.questling.data;

import edu.wichita.questling.Validation;
import java.time.LocalDate;
import java.util.*;

/** Called off the UI thread. Transactions keep each assignment and its tags atomic. */
public class QuestRepository {
    private final QuestDatabase db;
    public final QuestDao dao;
    public QuestRepository(QuestDatabase db) { this.db=db; dao=db.dao(); }

    public long saveAssignment(Assignment a, Collection<Long> tags) {
        Validation.assignment(a.title,a.course_id,a.due_date,a.priority,a.description);
        if(a.is_completed!=0 && a.is_completed!=1) throw new IllegalArgumentException("Invalid completion status.");
        a.title=a.title.trim(); a.due_date=Validation.date(a.due_date);
        final long[] id={a.assignment_id};
        db.runInTransaction(() -> {
            if(dao.courseExists(a.course_id)==0) throw new IllegalArgumentException("That course no longer exists.");
            if(id[0]==0) id[0]=dao.insertAssignment(a);
            else if(dao.updateAssignment(a)!=1) throw new IllegalArgumentException("That assignment no longer exists.");
            dao.clearLinks(id[0]);
            for(long tagId:new LinkedHashSet<>(tags)) dao.insertLink(new AssignmentTag(id[0],tagId));
        });
        return id[0];
    }
    public void saveCourse(Course c) {
        c.course_name=Validation.required(c.course_name,"Course name",80);
        if(c.instructor!=null && c.instructor.length()>80) throw new IllegalArgumentException("Instructor must be 80 characters or fewer.");
        if(!c.color.matches("#[0-9A-Fa-f]{6}")) throw new IllegalArgumentException("Invalid course color.");
        if(c.course_id==0) dao.insertCourse(c); else dao.updateCourse(c);
    }
    public void saveTag(Tag t) {
        t.tag_name=Validation.required(t.tag_name,"Tag name",30);
        for(Tag existing:dao.tags()) if(existing.tag_id!=t.tag_id && existing.tag_name.equalsIgnoreCase(t.tag_name))
            throw new IllegalArgumentException("A tag with that name already exists.");
        if(t.tag_id==0) dao.insertTag(t); else dao.updateTag(t);
    }
    public void deleteCourse(long id) {
        db.runInTransaction(() -> {
            if(dao.courseCount(id)>0) throw new IllegalArgumentException("Move or delete this course's assignments first.");
            dao.deleteCourse(id);
        });
    }
    public void complete(long id,boolean completed) {
        if(dao.complete(id,completed?1:0)!=1) throw new IllegalArgumentException("That assignment no longer exists.");
    }
    public void seedDemo() {
        db.runInTransaction(() -> {
            if(!dao.courses().isEmpty() || !dao.tags().isEmpty())
                throw new IllegalArgumentException("Demo data can only be added to an empty journal.");
            Course c=new Course(); c.course_name="Introduction to Database"; c.instructor="Dr. Lee";
            long first=dao.insertCourse(c);
            c=new Course(); c.course_name="English Composition"; c.instructor="Prof. Rivera"; c.color="#3D8574";
            long second=dao.insertCourse(c);
            long[] tags=new long[3]; String[] names={"Writing","Research","Practice"};
            for(int i=0;i<3;i++) {Tag t=new Tag();t.tag_name=names[i]; tags[i]=dao.insertTag(t);}
            Assignment a=new Assignment();a.course_id=first;a.title="Schema Draft";a.description="Draft initial tables";
            a.due_date=LocalDate.now().plusDays(1).toString();a.priority="High";
            saveAssignment(a,Arrays.asList(tags[0],tags[1]));
            a=new Assignment();a.course_id=first;a.title="SQL Practice";a.description="Complete join exercises";
            a.due_date=LocalDate.now().toString();a.is_completed=1;
            saveAssignment(a,Collections.singletonList(tags[2]));
            a=new Assignment();a.course_id=second;a.title="Essay Outline";a.description="Outline argument";
            a.due_date=LocalDate.now().minusDays(1).toString();a.priority="High";
            saveAssignment(a,Collections.singletonList(tags[0]));
        });
    }
}
