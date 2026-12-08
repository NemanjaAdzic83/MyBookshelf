package com.personallibrary.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/** Rules for what the user types in the note window: the text and the page number. */
public class NoteInputTest {

    @Test
    public void cleanText_trimsButKeepsInnerLineBreaks() {
        assertEquals("First line\nSecond line", NoteInput.cleanText("  First line\nSecond line \n "));
        assertEquals("„Citat“ – Ђорђе", NoteInput.cleanText("„Citat“ – Ђорђе"));
    }

    @Test
    public void cleanText_blankOrNull_returnsNull() {
        assertNull(NoteInput.cleanText(null));
        assertNull(NoteInput.cleanText(""));
        assertNull(NoteInput.cleanText("   "));
        assertNull(NoteInput.cleanText(" \n\t \n"));
    }

    @Test
    public void parsePage_emptyMeansNotSet() {
        assertEquals(0, NoteInput.parsePage(null));
        assertEquals(0, NoteInput.parsePage(""));
        assertEquals(0, NoteInput.parsePage("   "));
    }

    @Test
    public void parsePage_validNumber() {
        assertEquals(45, NoteInput.parsePage("45"));
        assertEquals(45, NoteInput.parsePage(" 45 "));
        assertEquals(1, NoteInput.parsePage("1"));
    }

    @Test
    public void parsePage_zeroNegativeOrText_isInvalid() {
        assertEquals(NoteInput.PAGE_INVALID, NoteInput.parsePage("0"));
        assertEquals(NoteInput.PAGE_INVALID, NoteInput.parsePage("-3"));
        assertEquals(NoteInput.PAGE_INVALID, NoteInput.parsePage("abc"));
        assertEquals(NoteInput.PAGE_INVALID, NoteInput.parsePage("12a"));
        assertEquals(NoteInput.PAGE_INVALID, NoteInput.parsePage("4.5"));
    }

    @Test
    public void parsePage_tooLarge_isInvalid() {
        assertEquals(NoteInput.PAGE_INVALID, NoteInput.parsePage("99999999999"));
    }
}
