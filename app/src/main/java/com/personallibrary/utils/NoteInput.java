package com.personallibrary.utils;

/**
 * Rules for what the user types in the note window. Plain Java (no Android classes), so the rules are
 * tested on the JVM (NoteInputTest). Used by the note window before saving and by backup import.
 */
public final class NoteInput {

    /** parsePage() result for a page that is not a whole number greater than 0. */
    public static final int PAGE_INVALID = -1;

    private NoteInput() {}

    /** Text without spaces and empty lines at both ends (line breaks inside stay), or null if nothing is left. */
    public static String cleanText(String raw) {
        if (raw == null) return null;
        String text = raw.trim();
        return text.isEmpty() ? null : text;
    }

    /** Page number > 0; 0 if the field is empty (page not entered); PAGE_INVALID for anything else. */
    public static int parsePage(String raw) {
        if (raw == null || raw.trim().isEmpty()) return 0;
        try {
            int page = Integer.parseInt(raw.trim());
            return page > 0 ? page : PAGE_INVALID;
        } catch (NumberFormatException e) {   // text, decimal number or too large for int
            return PAGE_INVALID;
        }
    }
}
