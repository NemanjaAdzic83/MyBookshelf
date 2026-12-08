package com.personallibrary.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/**
 * alternateForm() lets a lookup try both forms of the same ISBN
 * (a book may be listed online only under its ISBN-10 or only under its ISBN-13).
 */
public class GoogleBooksApiClientTest {

    @Test
    public void alternateForm_isbn13With978_returnsIsbn10() {
        assertEquals("0306406152", GoogleBooksApiClient.alternateForm("9780306406157"));
    }

    @Test
    public void alternateForm_isbn10_returnsIsbn13() {
        assertEquals("9780306406157", GoogleBooksApiClient.alternateForm("0306406152"));
    }

    @Test
    public void alternateForm_isbn13WhoseIsbn10CheckDigitIsX_returnsIsbn10WithX() {
        assertEquals("080442957X", GoogleBooksApiClient.alternateForm("9780804429573"));
    }

    @Test
    public void alternateForm_isbn10EndingWithX_returnsIsbn13() {
        assertEquals("9780804429573", GoogleBooksApiClient.alternateForm("080442957X"));
    }

    @Test
    public void alternateForm_recalculatesCheckDigitInsteadOfCopyingIt() {
        // ISBN-10 and ISBN-13 use different check digit formulas: "...2" becomes "...7"
        assertEquals("9780306406157", GoogleBooksApiClient.alternateForm("0306406152"));
        assertEquals("0306406152", GoogleBooksApiClient.alternateForm("9780306406157"));
    }

    @Test
    public void alternateForm_isbn13With979_returnsNull() {
        // 979 ISBNs were never issued as ISBN-10
        assertNull(GoogleBooksApiClient.alternateForm("9791032305690"));
    }

    @Test
    public void alternateForm_notAnIsbn_returnsNull() {
        assertNull(GoogleBooksApiClient.alternateForm("12345"));
        assertNull(GoogleBooksApiClient.alternateForm(""));
        assertNull(GoogleBooksApiClient.alternateForm("978030640615"));   // 12 digits
    }
}
