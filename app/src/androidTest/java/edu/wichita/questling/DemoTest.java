package edu.wichita.questling;

import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.util.Log;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.uiautomator.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.time.LocalDate;
import static org.junit.Assert.*;

/** D01-D11 from docs/CHECKIN3.md. Run on a dedicated empty test installation. */
@RunWith(AndroidJUnit4.class)
public class DemoTest {
    private UiDevice device;
    private final String pkg="edu.wichita.questling";
    private void pause(){SystemClock.sleep(900);}
    private void step(String id){Log.i("QuestlingDemo",id);pause();}
    private UiSelector label(String value){return new UiSelector().textMatches("(?i)"+java.util.regex.Pattern.quote(value));}
    private UiObject text(String value){return device.findObject(label(value));}
    private void top() throws Exception {
        UiScrollable scroll=new UiScrollable(new UiSelector().scrollable(true));
        if(scroll.exists())scroll.scrollToBeginning(12);pause();
    }
    private void click(String value) throws Exception {
        UiObject item=text(value);
        if(!item.exists()) {
            UiScrollable scroll=new UiScrollable(new UiSelector().scrollable(true));
            if(scroll.exists())scroll.scrollIntoView(label(value));
        }
        assertTrue("Missing control: "+value,item.waitForExists(5000));item.click();pause();
    }
    private void input(String label,String value) throws Exception {
        UiSelector selector=new UiSelector().className("android.widget.EditText").description(label);
        UiObject field=device.findObject(selector);
        if(!field.exists())new UiScrollable(new UiSelector().scrollable(true)).scrollIntoView(selector);
        field.click();
        field.clearTextField();
        for (int i=0;i<value.length();i++) {
            InstrumentationRegistry.getInstrumentation().sendStringSync(value.substring(i,i+1));
            SystemClock.sleep(110);
        }
        device.pressBack(); // Dismiss the keyboard before the next control.
        pause();
    }
    private void expect(String value) throws Exception {
        if(!text(value).exists()) {
            UiScrollable scroll=new UiScrollable(new UiSelector().scrollable(true));
            if(scroll.exists())scroll.scrollIntoView(label(value));
        }
        assertTrue("Missing text: "+value,text(value).waitForExists(5000));pause();
    }
    private void tab(String name) throws Exception {top();click(name);}
    @Test public void walkthroughD01ToD09() throws Exception {
        device=UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
        Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        Intent launch=context.getPackageManager().getLaunchIntentForPackage(pkg);
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);context.startActivity(launch);
        assertTrue(device.wait(Until.hasObject(By.pkg(pkg).depth(0)),15000));

        step("D01 Create course and tags");
        tab("Courses");click("+ New course");input("Course name","Database");input("Instructor (optional)","Dr. Lee");click("Save");expect("Database");
        tab("Tags");click("+ New tag");input("Tag name","Writing");click("Save");expect("Writing");
        click("+ New tag");input("Tag name","Research");click("Save");expect("Research");

        step("D02 Reject blank title");
        tab("Quests");click("+ New assignment");click("Save");expect("Assignment title is required.");
        step("D03 Reject impossible date");
        input("Assignment title","Schema Draft");input("Due date (YYYY-MM-DD)","2026-02-30");click("Save");expect("Enter a valid date as YYYY-MM-DD.");
        step("D04 Save assignment with two tags");
        input("Due date (YYYY-MM-DD)",LocalDate.now().plusDays(1).toString());click("Research");click("Writing");click("Save");expect("Schema Draft");expect("1 assignment");

        step("D05 Complete and reopen");
        click("Complete");top();expect("★  1 earned");click("Reopen");top();expect("★  0 earned");
        step("D06 Filter by tag and status");
        click("Filters");click("All tags");click("Writing");expect("1 assignment");
        top();click("All");click("Next 7 days");expect("1 assignment");
        top();click("Next 7 days");click("Completed");expect("0 assignments");
        click("Reset filters");top();click("Hide filters");

        step("D07 Edit assignment");
        click("Edit");input("Assignment title","Schema Draft Revised");input("Description (optional)","Review primary and foreign keys");click("Save");expect("Schema Draft Revised");
        step("D08 Prevent deleting a referenced course");
        tab("Courses");click("Delete");click("Delete");expect("Move or delete this course's assignments first.");click("OK");expect("Database");
        step("D09 Delete tag without deleting assignment");
        tab("Tags");click("Delete");click("Delete");
        tab("Quests");expect("Schema Draft Revised");expect("Tags: Writing");

        step("D01-D09 PASS");
    }
    // Run after the host script force-stops the app, so this verifies a fresh process.
    @Test public void resumeD10ToD11() throws Exception {
        device=UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
        device.executeShellCommand("am start -n "+pkg+"/.MainActivity");
        assertTrue(device.wait(Until.hasObject(By.pkg(pkg).depth(0)),15000));
        step("D10 Fresh process verifies persistence");
        expect("Schema Draft Revised");expect("Tags: Writing");
        step("D11 Delete assignment then course; retain reusable tag");
        click("Delete");click("Delete");expect("0 assignments");
        tab("Courses");click("Delete");click("Delete");expect("No courses yet. Add your first guild above.");
        tab("Tags");expect("Writing");expect("0 assignments");
        step("D10-D11 PASS");
    }
}
