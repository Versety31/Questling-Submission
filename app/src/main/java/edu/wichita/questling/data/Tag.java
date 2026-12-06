package edu.wichita.questling.data;

import androidx.annotation.NonNull;
import androidx.room.*;

@Entity(tableName = "Tag", indices = @Index(value = "tag_name", unique = true))
public class Tag {
    @PrimaryKey(autoGenerate = true) public long tag_id;
    @NonNull public String tag_name = "";
}
