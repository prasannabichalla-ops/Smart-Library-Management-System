package com.smartlibrary.service;

/**
 * Thrown when something is not allowed (for example "no copies left").
 * The message is written for humans and is shown on the page as a red notice.
 * Because it is a RuntimeException, any database changes made so far are rolled back automatically.
 */
public class LibraryException extends RuntimeException {
    public LibraryException(String message) {
        super(message);
    }
}
