package com.personallibrary.viewmodel;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** extractIsbn() turns the raw text of a scanned barcode or QR code into a bare ISBN. */
public class ScannerViewModelTest {

    @Test
    public void extractIsbn_plainBarcode_returnsSameIsbn() {
        assertEquals("9780306406157", ScannerViewModel.extractIsbn("9780306406157"));
    }

    @Test
    public void extractIsbn_withIsbnPrefixAndHyphens_returnsDigitsOnly() {
        assertEquals("9780306406157", ScannerViewModel.extractIsbn("ISBN: 978-0-306-40615-7"));
    }

    @Test
    public void extractIsbn_lowercasePrefixAndX_returnsUppercaseX() {
        assertEquals("080442957X", ScannerViewModel.extractIsbn("isbn:080442957x"));
    }

    @Test
    public void extractIsbn_urlEndingWithIsbn13_returnsIsbn() {
        assertEquals("9780306406157",
                ScannerViewModel.extractIsbn("https://example.com/book/9780306406157"));
    }

    @Test
    public void extractIsbn_urlWithIsbn10_returnsIsbn10() {
        assertEquals("0306406152",
                ScannerViewModel.extractIsbn("https://example.com/book/0306406152"));
    }

    @Test
    public void extractIsbn_textWithoutDigits_returnsEmptyString() {
        assertEquals("", ScannerViewModel.extractIsbn("Hello"));
    }

    @Test
    public void extractIsbn_urlWithOtherDigits_returnsOnlyTheIsbn() {
        assertEquals("9780306406157",
                ScannerViewModel.extractIsbn("https://shop2.example.com/book/9780306406157?ref=42"));
    }

    @Test
    public void extractIsbn_textWithLetterXButNoIsbn_returnsEmptyString() {
        // "x" is kept only as the last character of an ISBN-10, never on its own
        assertEquals("", ScannerViewModel.extractIsbn("https://example.com"));
    }
}
