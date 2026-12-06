package edu.wichita.questling;

import org.junit.Test;
import static org.junit.Assert.*;

public class ValidationTest {
    @Test public void trimsNames() {assertEquals("Research",Validation.required(" Research ","Tag",30));}
    @Test public void rejectsBlankName() {assertThrows(IllegalArgumentException.class,()->Validation.required("  ","Title",120));}
    @Test public void acceptsLeapDay() {assertEquals("2028-02-29",Validation.date("2028-02-29"));}
    @Test public void rejectsImpossibleDates() {assertThrows(IllegalArgumentException.class,()->Validation.date("2026-02-30"));}
    @Test public void rejectsNonIsoDates() {assertThrows(IllegalArgumentException.class,()->Validation.date("12/02/2026"));}
    @Test public void requiresCourse() {assertThrows(IllegalArgumentException.class,()->Validation.assignment("Quest",0,"2026-12-02","High",""));}
    @Test public void rejectsUnknownPriority() {assertThrows(IllegalArgumentException.class,()->Validation.assignment("Quest",1,"2026-12-02","Urgent",""));}
    @Test public void enforcesLengths() {assertThrows(IllegalArgumentException.class,()->Validation.required("x".repeat(121),"Title",120));}
}
