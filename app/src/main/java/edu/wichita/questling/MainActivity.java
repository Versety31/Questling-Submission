package edu.wichita.questling;

import android.app.*;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import android.text.InputType;
import edu.wichita.questling.data.*;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;

/** Small native Android UI. All SQL/Room work runs on one background executor. */
public class MainActivity extends Activity {
    private static final int INK=Color.rgb(48,39,64), MUTED=Color.rgb(113,105,123), PURPLE=Color.rgb(114,82,185);
    private static final ExecutorService IO=Executors.newSingleThreadExecutor();
    private static QuestDatabase database;
    private QuestRepository repo;
    private LinearLayout content;
    private String tab="Quests", status="All", search="";
    private long courseFilter,tagFilter;
    private int request;
    private List<Course> courses=new ArrayList<>();
    private List<Tag> tags=new ArrayList<>();
    private List<QuestRow> quests=new ArrayList<>();
    private final Map<Long,Integer> courseCounts=new HashMap<>(),tagCounts=new HashMap<>();
    private int stars;
    private boolean filtersOpen;

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        if(database==null) database=QuestDatabase.open(this);
        repo=new QuestRepository(database);
        if(saved!=null) {tab=saved.getString("tab","Quests");status=saved.getString("status","All");
            search=saved.getString("search","");courseFilter=saved.getLong("course");tagFilter=saved.getLong("tag");}
        LinearLayout shell=new LinearLayout(this);shell.setOrientation(LinearLayout.VERTICAL);shell.setBackgroundColor(Color.rgb(248,245,239));
        shell.setOnApplyWindowInsetsListener((v,insets)->{v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());return insets;});
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);
        content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);content.setPadding(dp(20),dp(14),dp(20),dp(24));
        scroll.addView(content);shell.addView(scroll);setContentView(shell);load();
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);out.putString("tab",tab);out.putString("status",status);out.putString("search",search);
        out.putLong("course",courseFilter);out.putLong("tag",tagFilter);
    }
    private void load() {
        int token=++request;String wanted=status,term=search;long c=courseFilter,t=tagFilter;
        IO.execute(()->{
            try {
                List<Course> cs=repo.dao.courses();List<Tag> ts=repo.dao.tags();
                List<QuestRow> rows=repo.dao.quests(wanted,c,t,term,LocalDate.now().toString(),LocalDate.now().plusDays(7).toString());
                int count=repo.dao.stars();Map<Long,Integer> cc=new HashMap<>(),tc=new HashMap<>();
                for(Course x:cs) cc.put(x.course_id,repo.dao.courseCount(x.course_id));
                for(Tag x:ts) tc.put(x.tag_id,repo.dao.tagCount(x.tag_id));
                runOnUiThread(()->{if(isDestroyed()||token!=request)return;courses=cs;tags=ts;quests=rows;stars=count;
                    courseCounts.clear();courseCounts.putAll(cc);tagCounts.clear();tagCounts.putAll(tc);render();});
            } catch(Exception e) {runOnUiThread(()->error(e));}
        });
    }
    private void write(Runnable action,String message) {
        IO.execute(()->{try {action.run();runOnUiThread(()->{if(isDestroyed())return;Toast.makeText(this,message,Toast.LENGTH_SHORT).show();load();});}
            catch(Exception e){runOnUiThread(()->error(e));}});
    }
    private void error(Exception e) {
        if(isDestroyed())return;
        String msg=e instanceof IllegalArgumentException?e.getMessage():"That change could not be saved. Check the course and tags, then try again.";
        android.util.Log.e("Questling","Database operation failed",e);
        new AlertDialog.Builder(this).setTitle("Let's fix that").setMessage(msg).setPositiveButton("OK",null).show();
    }
    private void render() {
        content.removeAllViews();
        text(content,"QUESTLING",12,PURPLE,true);
        text(content,"Your little adventure",27,INK,true);
        text(content,"Small steps. Real progress.",14,MUTED,false);
        LinearLayout hero=card(content,Color.rgb(57,43,81));hero.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout words=new LinearLayout(this);words.setOrientation(LinearLayout.VERTICAL);
        hero.addView(words,new LinearLayout.LayoutParams(0,-2,1));
        text(words,"PIP'S STAR COLLECTION",10,Color.rgb(218,202,239),true);
        text(words,"★  "+stars+" earned",26,Color.rgb(249,220,149),true);
        text(words,stars==0?"Every finished quest is a win.":"Look at you grow! Keep going.",12,Color.WHITE,false);
        hero.addView(new CompanionView(this),new LinearLayout.LayoutParams(dp(85),dp(90)));
        LinearLayout tabs=row(content);
        for(String name:new String[]{"Quests","Courses","Tags"}) button(tabs,name,tab.equals(name),()->{tab=name;render();},true);
        if(tab.equals("Quests")) showQuests(); else if(tab.equals("Courses")) showCourses(); else showTags();
        TextView about=text(content,"OFFLINE JOURNAL  ·  Saved on this device",10,MUTED,false);about.setPadding(0,dp(22),0,0);
        if(courses.isEmpty()&&tags.isEmpty()) button(content,"Try a sample adventure",false,
            ()->new AlertDialog.Builder(this).setTitle("Add sample data?").setMessage("Adds two courses, three assignments and three tags. Dates are relative to today. You can edit or delete them.")
                .setNegativeButton("Cancel",null).setPositiveButton("Add samples",(d,w)->write(repo::seedDemo,"Your sample adventure is ready.")).show(),false);
    }
    private void showQuests() {
        LinearLayout heading=row(content);text(heading,"Quest journal",20,INK,true);
        LinearLayout toolbar=row(content);
        button(toolbar,"+ New assignment",true,()->editAssignment(null,Collections.emptyList()),true);
        button(toolbar,filtersOpen?"Hide filters":"Filters",false,()->{filtersOpen=!filtersOpen;render();},true);
        if(filtersOpen) {
        LinearLayout filters=card(content,Color.WHITE);
        LinearLayout first=row(filters);
        Spinner state=spinner(Arrays.asList("All","Active","Next 7 days","Overdue","Completed"));first.addView(state,new LinearLayout.LayoutParams(-1,dp(48)));
        select(state,status);onSelect(state,()->{String value=state.getSelectedItem().toString();if(!value.equals(status)){status=value;load();}});
        List<String> cn=new ArrayList<>();cn.add("All courses");for(Course c:courses)cn.add(c.course_name);
        Spinner course=spinner(cn);filters.addView(course,new LinearLayout.LayoutParams(-1,dp(48)));
        for(int i=0;i<courses.size();i++)if(courses.get(i).course_id==courseFilter)course.setSelection(i+1);
        onSelect(course,()->{int pos=course.getSelectedItemPosition();long id=pos==0?0:courses.get(pos-1).course_id;if(id!=courseFilter){courseFilter=id;load();}});
        List<String> tn=new ArrayList<>();tn.add("All tags");for(Tag t:tags)tn.add(t.tag_name);
        Spinner tag=spinner(tn);filters.addView(tag,new LinearLayout.LayoutParams(-1,dp(48)));
        for(int i=0;i<tags.size();i++)if(tags.get(i).tag_id==tagFilter)tag.setSelection(i+1);
        onSelect(tag,()->{int pos=tag.getSelectedItemPosition();long id=pos==0?0:tags.get(pos-1).tag_id;if(id!=tagFilter){tagFilter=id;load();}});
        EditText find=field(filters,"Search titles or courses",search);find.setSingleLine(true);
        LinearLayout actions=row(filters);
        button(actions,"Search",false,()->{search=find.getText().toString().trim();load();},true);
        button(actions,"Reset filters",false,()->{status="All";courseFilter=tagFilter=0;search="";load();},true);
        }
        text(content,quests.size()+" assignment"+(quests.size()==1?"":"s"),12,MUTED,false);
        if(quests.isEmpty()) {
            LinearLayout empty=card(content,Color.WHITE);text(empty,"A fresh page awaits",20,INK,true);
            text(empty,courses.isEmpty()?"Create a course, then add your first assignment.":"No assignments match these filters. Add a quest or reset your filters.",14,MUTED,false);
        }
        for(QuestRow q:quests) {
            Assignment a=q.assignment;LinearLayout box=card(content,Color.WHITE);
            text(box,q.course_name.toUpperCase(Locale.ROOT),10,Color.parseColor(q.color),true);
            text(box,a.title,19,INK,true);
            boolean overdue=a.is_completed==0&&a.due_date.compareTo(LocalDate.now().toString())<0;
            text(box,(a.is_completed==1?"Completed":overdue?"Overdue":"Due")+" · "+a.due_date+"  ·  "+a.priority+" priority",12,overdue?Color.rgb(162,62,58):MUTED,false);
            if(a.description!=null&&!a.description.isEmpty())text(box,a.description,13,MUTED,false);
            if(q.tags!=null)text(box,"Tags: "+q.tags,12,PURPLE,false);
            LinearLayout controls=row(box);
            button(controls,a.is_completed==1?"Reopen":"Complete",true,()->write(()->repo.complete(a.assignment_id,a.is_completed==0),a.is_completed==0?"A star for you! Pip is cheering.":"Quest reopened. Stars updated."),true);
            button(controls,"Edit",false,()->IO.execute(()->{List<Long> ids=repo.dao.tagIds(a.assignment_id);runOnUiThread(()->{if(!isDestroyed())editAssignment(a,ids);});}),true);
            button(controls,"Delete",false,()->confirm("Delete assignment?","This removes the assignment and its tag links.",()->write(()->repo.dao.deleteAssignment(a.assignment_id),"Assignment deleted.")),true);
        }
    }
    private void showCourses() {
        text(content,"Your courses",22,INK,true);text(content,"A guild for every subject.",14,MUTED,false);
        button(content,"+ New course",true,()->editCourse(null),false);
        if(courses.isEmpty())text(content,"No courses yet. Add your first guild above.",14,MUTED,false);
        for(Course c:courses) {
            LinearLayout box=card(content,Color.WHITE);text(box,c.course_name,20,Color.parseColor(c.color),true);
            if(c.instructor!=null&&!c.instructor.isEmpty())text(box,c.instructor,14,MUTED,false);
            text(box,courseCounts.get(c.course_id)+" assignments",12,MUTED,false);
            LinearLayout controls=row(box);
            button(controls,"View quests",true,()->{tab="Quests";courseFilter=c.course_id;status="All";tagFilter=0;search="";load();},true);
            button(controls,"Edit",false,()->editCourse(c),true);
            button(controls,"Delete",false,()->confirm("Delete course?","Courses with assignments cannot be deleted. Move or delete those assignments first.",()->write(()->{repo.deleteCourse(c.course_id);if(courseFilter==c.course_id)courseFilter=0;},"Course deleted.")),true);
        }
    }
    private void showTags() {
        text(content,"Little labels, big clarity",22,INK,true);text(content,"Group assignments across your courses.",14,MUTED,false);
        button(content,"+ New tag",true,()->editTag(null),false);
        if(tags.isEmpty())text(content,"Try Writing, Research, or Practice.",14,MUTED,false);
        for(Tag t:tags) {
            LinearLayout box=card(content,Color.WHITE);text(box,t.tag_name,20,PURPLE,true);
            text(box,tagCounts.get(t.tag_id)+" assignments",12,MUTED,false);
            LinearLayout controls=row(box);
            button(controls,"View quests",true,()->{tab="Quests";tagFilter=t.tag_id;courseFilter=0;status="All";search="";load();},true);
            button(controls,"Rename",false,()->editTag(t),true);
            button(controls,"Delete",false,()->confirm("Delete tag?","Assignments will remain. Only this tag and its links will be removed.",()->write(()->{repo.dao.deleteTag(t.tag_id);if(tagFilter==t.tag_id)tagFilter=0;},"Tag deleted.")),true);
        }
    }
    private void editCourse(Course existing) {
        LinearLayout form=form();EditText name=field(form,"Course name",existing==null?"":existing.course_name);
        EditText instructor=field(form,"Instructor (optional)",existing==null?"":existing.instructor);
        text(form,"Course color",13,INK,true);Spinner color=spinner(Arrays.asList("Lavender","Forest","Rose","Ocean"));form.addView(color);
        String[] colors={"#7252B9","#3D8574","#B85F7D","#427EAC"};
        if(existing!=null)for(int i=0;i<colors.length;i++)if(colors[i].equalsIgnoreCase(existing.color))color.setSelection(i);
        TextView errors=text(form,"",13,Color.rgb(162,62,58),false);
        saveDialog(existing==null?"New course":"Edit course",form,errors,()->{
            Course c=new Course();c.course_id=existing==null?0:existing.course_id;
            c.course_name=Validation.required(name.getText().toString(),"Course name",80);c.instructor=instructor.getText().toString().trim();c.color=colors[color.getSelectedItemPosition()];
            if(c.instructor.length()>80)throw new IllegalArgumentException("Instructor must be 80 characters or fewer.");
            return ()->repo.saveCourse(c);
        });
    }
    private void editTag(Tag existing) {
        LinearLayout form=form();EditText name=field(form,"Tag name",existing==null?"":existing.tag_name);
        TextView errors=text(form,"",13,Color.rgb(162,62,58),false);
        saveDialog(existing==null?"New tag":"Rename tag",form,errors,()->{
            Tag t=new Tag();t.tag_id=existing==null?0:existing.tag_id;t.tag_name=Validation.required(name.getText().toString(),"Tag name",30);
            for(Tag other:tags)if(other.tag_id!=t.tag_id&&other.tag_name.equalsIgnoreCase(t.tag_name))throw new IllegalArgumentException("A tag with that name already exists.");
            return ()->repo.saveTag(t);
        });
    }
    private void editAssignment(Assignment existing,List<Long> selected) {
        if(courses.isEmpty()){new AlertDialog.Builder(this).setTitle("A course comes first").setMessage("Add a course before creating an assignment.").setPositiveButton("Add course",(d,w)->editCourse(null)).setNegativeButton("Cancel",null).show();return;}
        LinearLayout form=form();EditText title=field(form,"Assignment title",existing==null?"":existing.title);
        text(form,"Course",13,INK,true);List<String> names=new ArrayList<>();for(Course c:courses)names.add(c.course_name);
        Spinner course=spinner(names);form.addView(course);if(existing!=null)for(int i=0;i<courses.size();i++)if(courses.get(i).course_id==existing.course_id)course.setSelection(i);
        EditText date=field(form,"Due date (YYYY-MM-DD)",existing==null?LocalDate.now().toString():existing.due_date);
        date.setSingleLine(true);button(form,"Choose date",false,()->{
            LocalDate start;try{start=LocalDate.parse(date.getText().toString());}catch(Exception e){start=LocalDate.now();}
            new DatePickerDialog(this,(picker,y,m,d)->date.setText(LocalDate.of(y,m+1,d).toString()),start.getYear(),start.getMonthValue()-1,start.getDayOfMonth()).show();
        },false);
        text(form,"Priority",13,INK,true);Spinner priority=spinner(Arrays.asList("Low","Medium","High"));form.addView(priority);select(priority,existing==null?"Medium":existing.priority);
        EditText description=field(form,"Description (optional)",existing==null?"":existing.description);
        description.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);description.setMaxLines(4);
        text(form,"Tags (optional)",13,INK,true);List<CheckBox> checks=new ArrayList<>();
        if(tags.isEmpty())text(form,"Create reusable labels in the Tags tab.",12,MUTED,false);
        for(Tag t:tags){CheckBox check=new CheckBox(this);check.setText(t.tag_name);check.setChecked(selected.contains(t.tag_id));form.addView(check);checks.add(check);}
        TextView errors=text(form,"",13,Color.rgb(162,62,58),false);
        saveDialog(existing==null?"New assignment":"Edit assignment",form,errors,()->{
            Assignment a=new Assignment();a.assignment_id=existing==null?0:existing.assignment_id;a.is_completed=existing==null?0:existing.is_completed;
            a.title=title.getText().toString();a.course_id=courses.get(course.getSelectedItemPosition()).course_id;
            a.due_date=date.getText().toString();a.priority=priority.getSelectedItem().toString();a.description=description.getText().toString().trim();
            Validation.assignment(a.title,a.course_id,a.due_date,a.priority,a.description);
            List<Long> ids=new ArrayList<>();for(int i=0;i<checks.size();i++)if(checks.get(i).isChecked())ids.add(tags.get(i).tag_id);
            return ()->repo.saveAssignment(a,ids);
        });
    }
    interface Prepare { Runnable validate(); }
    private void saveDialog(String title,LinearLayout form,TextView errors,Prepare prepare) {
        ScrollView scroller=new ScrollView(this);scroller.addView(form);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(title).setView(scroller).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();
        dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            try {
                Runnable operation=prepare.validate();errors.setText("");dialog.getButton(-1).setEnabled(false);
                IO.execute(()->{try{operation.run();runOnUiThread(()->{if(isDestroyed())return;dialog.dismiss();Toast.makeText(this,"Saved to your journal",Toast.LENGTH_SHORT).show();load();});}
                    catch(Exception e){runOnUiThread(()->{if(isDestroyed())return;dialog.getButton(-1).setEnabled(true);errors.setText(e instanceof IllegalArgumentException?e.getMessage():"Could not save. Check the selected course and tags.");errors.requestFocus();android.util.Log.e("Questling","Save failed",e);});}});
            } catch(IllegalArgumentException e){errors.setText(e.getMessage());errors.setFocusableInTouchMode(true);errors.requestFocus();scroller.post(()->scroller.smoothScrollTo(0,form.getHeight()));}
        }));dialog.show();
    }
    private void confirm(String title,String message,Runnable action){new AlertDialog.Builder(this).setTitle(title).setMessage(message).setNegativeButton("Cancel",null).setPositiveButton("Delete",(d,w)->action.run()).show();}
    private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    private LinearLayout form(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);l.setPadding(dp(22),dp(8),dp(22),dp(8));return l;}
    private LinearLayout row(LinearLayout parent){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);parent.addView(l,new LinearLayout.LayoutParams(-1,-2));return l;}
    private LinearLayout card(LinearLayout parent,int color){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);l.setPadding(dp(16),dp(16),dp(16),dp(16));l.setBackground(bg(color,18));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(14),0,dp(10));parent.addView(l,lp);return l;}
    private GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private TextView text(LinearLayout parent,String value,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);t.setPadding(0,dp(3),0,dp(5));parent.addView(t);return t;}
    private EditText field(LinearLayout parent,String label,String value){text(parent,label,13,INK,true);EditText e=new EditText(this);e.setText(value);e.setTextSize(15);e.setHint(label);e.setContentDescription(label);e.setSingleLine(true);e.setSelectAllOnFocus(false);parent.addView(e,new LinearLayout.LayoutParams(-1,dp(48)));return e;}
    private Button button(LinearLayout parent,String title,boolean primary,Runnable click,boolean weighted){Button b=new Button(this);b.setText(title);b.setAllCaps(false);b.setTextSize(12);b.setTextColor(primary?Color.WHITE:PURPLE);b.setBackground(bg(primary?PURPLE:Color.rgb(238,231,247),12));b.setPadding(dp(8),0,dp(8),0);b.setMinWidth(0);b.setMinimumWidth(0);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(weighted?0:-1,dp(48),weighted?1:0);lp.setMargins(dp(2),dp(7),dp(2),dp(5));parent.addView(b,lp);b.setOnClickListener(v->click.run());return b;}
    private Spinner spinner(List<String> values){Spinner s=new Spinner(this);ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,values);adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(adapter);s.setMinimumHeight(dp(48));return s;}
    private void select(Spinner spinner,String value){for(int i=0;i<spinner.getCount();i++)if(spinner.getItemAtPosition(i).equals(value))spinner.setSelection(i);}
    private void onSelect(Spinner spinner,Runnable changed){spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> a,View v,int p,long id){changed.run();}public void onNothingSelected(AdapterView<?> a){}});}
}
