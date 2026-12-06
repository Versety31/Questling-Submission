package edu.wichita.questling.data;

import androidx.room.Embedded;

/** A list projection: the stored Assignment plus its course's display fields. */
public class QuestRow {
    @Embedded public Assignment assignment;
    public String course_name;
    public String color;
    public String tags;
}
