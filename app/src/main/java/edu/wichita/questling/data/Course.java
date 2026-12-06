package edu.wichita.questling.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "Course")
public class Course {
    @PrimaryKey(autoGenerate = true) public long course_id;
    @NonNull public String course_name = "";
    public String instructor = "";
    @NonNull public String color = "#7252B9";
}
