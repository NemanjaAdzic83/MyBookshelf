package com.personallibrary.models;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class BookTest {

    @Test
    public void fullName_withFirstAndLastName_returnsFullName() {
        Book book = new Book();
        book.setAuthorFirstName("Ivo");
        book.setAuthorLastName("Andrić");

        assertEquals("Ivo Andrić", book.getFullAuthorName());
    }

    @Test
    public void fullName_withoutFirstName_returnsLastName() {
        Book book = new Book();
        book.setAuthorFirstName(null);
        book.setAuthorLastName("Andrić");

        assertEquals("Andrić", book.getFullAuthorName());
    }

    @Test
    public void fullName_withEmptyFirstName_returnsLastName() {
        Book book = new Book();
        book.setAuthorFirstName("");
        book.setAuthorLastName("Andrić");

        assertEquals("Andrić", book.getFullAuthorName());
    }

    @Test
    public void fullName_withoutFirstAndLastName_returnsEmptyString() {
        Book book = new Book();
        book.setAuthorFirstName(null);
        book.setAuthorLastName(null);

        assertEquals("", book.getFullAuthorName());
    }

    @Test
    public void lastFirst_withFirstAndLastName_returnsLastFirstFormat() {
        Book book = new Book();
        book.setAuthorFirstName("Ivo");
        book.setAuthorLastName("Andrić");

        assertEquals("Andrić, Ivo", book.getAuthorLastFirst());
    }

    @Test
    public void lastFirst_withoutFirstName_returnsLastName() {
        Book book = new Book();
        book.setAuthorFirstName(null);
        book.setAuthorLastName("Andrić");

        assertEquals("Andrić", book.getAuthorLastFirst());
    }

    @Test
    public void lastFirst_withEmptyFirstName_returnsLastName() {
        Book book = new Book();
        book.setAuthorFirstName("");
        book.setAuthorLastName("Andrić");

        assertEquals("Andrić", book.getAuthorLastFirst());
    }

    @Test
    public void lastFirst_withoutFirstAndLastName_returnsEmptyString() {
        Book book = new Book();
        book.setAuthorFirstName(null);
        book.setAuthorLastName(null);

        assertEquals("", book.getAuthorLastFirst());
    }

    @Test
    public void fullName_withoutLastName_returnsFirstName() {
        Book book = new Book();
        book.setAuthorFirstName("Ivo");
        book.setAuthorLastName(null);

        assertEquals("Ivo", book.getFullAuthorName());
    }

    @Test
    public void lastFirst_withoutLastName_returnsFirstName() {
        Book book = new Book();
        book.setAuthorFirstName("Ivo");
        book.setAuthorLastName(null);

        assertEquals("Ivo", book.getAuthorLastFirst());
    }
}


