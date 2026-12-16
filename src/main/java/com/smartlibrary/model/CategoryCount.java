package com.smartlibrary.model;

/** A category name with the number of book titles in it. */
public class CategoryCount {
    private final String name;
    private final int count;

    public CategoryCount(String name, int count) {
        this.name = name;
        this.count = count;
    }

    public String getName() { return name; }
    public int getCount() { return count; }
}
