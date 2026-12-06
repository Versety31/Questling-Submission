package edu.wichita.questling.data;

import androidx.room.*;

@Entity(tableName = "AssignmentTag", primaryKeys = {"assignment_id", "tag_id"},
    foreignKeys = {
        @ForeignKey(entity = Assignment.class, parentColumns = "assignment_id",
            childColumns = "assignment_id", onDelete = ForeignKey.CASCADE),
        @ForeignKey(entity = Tag.class, parentColumns = "tag_id",
            childColumns = "tag_id", onDelete = ForeignKey.CASCADE)},
    indices = @Index("tag_id"))
public class AssignmentTag {
    public long assignment_id;
    public long tag_id;
    public AssignmentTag(long assignment_id, long tag_id) {
        this.assignment_id = assignment_id;
        this.tag_id = tag_id;
    }
}
