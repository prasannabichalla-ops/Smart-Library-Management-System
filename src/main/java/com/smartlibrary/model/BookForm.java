package com.smartlibrary.model;

/** Values typed into the admin "Add book" / "Edit book" form. */
public class BookForm {
    private String title = "";
    private String author = "";
    private String category = "";
    private int quantity = 1;

    public String getTitle() { return title; }
    public void setTitle(String v) { this.title = v; }
    public String getAuthor() { return author; }
    public void setAuthor(String v) { this.author = v; }
    public String getCategory() { return category; }
    public void setCategory(String v) { this.category = v; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int v) { this.quantity = v; }
}
