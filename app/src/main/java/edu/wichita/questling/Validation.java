package edu.wichita.questling;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;

/** The same boundary rules are called by the form and by the repository. */
public final class Validation {
    private Validation() {}
    public static String required(String value,String label,int max) {
        String clean=value==null?"":value.trim();
        if(clean.isEmpty()) throw new IllegalArgumentException(label+" is required.");
        if(clean.length()>max) throw new IllegalArgumentException(label+" must be "+max+" characters or fewer.");
        return clean;
    }
    public static String date(String value) {
        String clean=required(value,"Due date",10);
        try {
            LocalDate parsed=LocalDate.parse(clean);
            if(!clean.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}") || parsed.getYear()<1)
                throw new DateTimeParseException("format",clean,0);
        } catch(DateTimeParseException e) {
            throw new IllegalArgumentException("Enter a valid date as YYYY-MM-DD.");
        }
        return clean;
    }
    public static void assignment(String title,long course,String date,String priority,String description) {
        required(title,"Assignment title",120);
        if(course<=0) throw new IllegalArgumentException("Choose a course first.");
        date(date);
        if(!Arrays.asList("Low","Medium","High").contains(priority))
            throw new IllegalArgumentException("Choose Low, Medium, or High priority.");
        if(description!=null && description.length()>2000)
            throw new IllegalArgumentException("Description must be 2000 characters or fewer.");
    }
}
