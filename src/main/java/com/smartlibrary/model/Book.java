package com.smartlibrary.model;

/** One row of the "books" table, plus what the current student has done with it. */
public class Book {
    private long id;
    private String title;
    private String author;
    private String category;
    private int quantity;
    private int available;
    /** "", "borrowed", "waiting" or "ready" - the signed-in student's status for this book. */
    private String myStatus = "";
    /** Place in the waiting list (only when myStatus is "waiting"). */
    private int myPosition;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public int getAvailable() { return available; }
    public void setAvailable(int available) { this.available = available; }
    public String getMyStatus() { return myStatus; }
    public void setMyStatus(String myStatus) { this.myStatus = myStatus; }
    public int getMyPosition() { return myPosition; }
    public void setMyPosition(int myPosition) { this.myPosition = myPosition; }

    public boolean isInStock() { return available > 0; }

    /** Picks one of 6 cover colour styles, always the same for the same category. */
    public int getTone() {
        String c = category == null ? "" : category.trim().toLowerCase();
        return Math.abs(c.hashCode() % 6);
    }
}
