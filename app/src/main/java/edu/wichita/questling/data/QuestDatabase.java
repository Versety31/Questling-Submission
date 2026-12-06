package edu.wichita.questling.data;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.room.*;
import androidx.sqlite.db.SupportSQLiteDatabase;

@Database(entities = {Course.class, Assignment.class, Tag.class, AssignmentTag.class}, version = 1, exportSchema = true)
public abstract class QuestDatabase extends RoomDatabase {
    public abstract QuestDao dao();
    public static QuestDatabase open(Context context) {
        return Room.databaseBuilder(context.getApplicationContext(), QuestDatabase.class, "questling.db")
            .addCallback(INTEGRITY).build();
    }

    // Room generates FK, NOT NULL and UNIQUE constraints. These triggers add CHECK-like
    // protection because Room's @Entity cannot declare arbitrary CHECK constraints.
    public static final Callback INTEGRITY = new Callback() {
        @Override public void onCreate(@NonNull SupportSQLiteDatabase db) { install(db); }
        @Override public void onOpen(@NonNull SupportSQLiteDatabase db) { install(db); }
        private void install(SupportSQLiteDatabase db) {
            for (String action : new String[]{"INSERT", "UPDATE"}) {
                trigger(db,"Course",action,"length(trim(NEW.course_name))=0", "Course name is required");
                trigger(db,"Tag",action,"length(trim(NEW.tag_name))=0", "Tag name is required");
                trigger(db,"Assignment",action,
                    "length(trim(NEW.title))=0 OR NEW.priority NOT IN ('Low','Medium','High') " +
                    "OR NEW.is_completed NOT IN (0,1) OR length(NEW.due_date)!=10 " +
                    "OR NEW.due_date NOT GLOB '[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]'",
                    "Invalid assignment values");
            }
        }
        private void trigger(SupportSQLiteDatabase db,String table,String action,String condition,String message) {
            db.execSQL("CREATE TRIGGER IF NOT EXISTS validate_"+table+"_"+action+
                " BEFORE "+action+" ON "+table+" WHEN "+condition+
                " BEGIN SELECT RAISE(ABORT, '"+message+"'); END");
        }
    };
}
