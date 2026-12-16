package com.smartlibrary.model;

import java.util.List;

/** The books suggested to a student plus a short, honest explanation of why. */
public class Recommendations {
    private final List<Book> books;
    private final List<String> categories;

    public Recommendations(List<Book> books, List<String> categories) {
        this.books = books;
        this.categories = categories;
    }

    public List<Book> getBooks() { return books; }
    /** Categories from the student's borrowing history (most recent first). Empty for new students. */
    public List<String> getCategories() { return categories; }
    public boolean isPersonalised() { return !categories.isEmpty(); }
    public String getCategoryText() { return String.join(", ", categories); }
}
