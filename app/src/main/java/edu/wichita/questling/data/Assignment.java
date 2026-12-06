package edu.wichita.questling.data;

import androidx.annotation.NonNull;
import androidx.room.*;

@Entity(tableName = "Assignment", foreignKeys = @ForeignKey(
    entity = Course.class, parentColumns = "course_id", childColumns = "course_id",
    onDelete = ForeignKey.RESTRICT), indices = {
    @Index("course_id"), @Index(value = {"is_completed", "due_date"})})
public class Assignment {
    @PrimaryKey(autoGenerate = true) public long assignment_id;
    public long course_id;
    @NonNull public String title = "";
    public String description = "";
    @NonNull public String due_date = "";
    @NonNull public String priority = "Medium";
    public int is_completed;
}
