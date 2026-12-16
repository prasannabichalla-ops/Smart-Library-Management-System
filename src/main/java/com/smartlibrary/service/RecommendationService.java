package com.smartlibrary.service;

import com.smartlibrary.model.Book;
import com.smartlibrary.model.Recommendations;
import com.smartlibrary.repository.BookRepository;
import com.smartlibrary.repository.TransactionRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Book recommendations - the SAME simple idea as the old Flask app. This is NOT machine learning.
 *
 *  1. Look at the categories of every book the student has borrowed before.
 *  2. Suggest other books from those categories (books they hold right now are skipped).
 *     Books from their most recent category come first.
 *  3. A student with no history just sees books A-Z.
 */
@Service
public class RecommendationService {

    private static final int LIMIT = 10;

    private final TransactionRepository transactions;
    private final BookRepository books;
    private final BookService bookService;

    public RecommendationService(TransactionRepository transactions, BookRepository books, BookService bookService) {
        this.transactions = transactions;
        this.books = books;
        this.bookService = bookService;
    }

    public Recommendations forStudent(long userId) {
        Set<String> distinct = new LinkedHashSet<>(transactions.categoriesBorrowed(userId));
        List<String> categories = new ArrayList<>(distinct);
        List<Book> list = categories.isEmpty()
                ? books.anyBooks(LIMIT)
                : books.recommendFromCategories(categories, userId, LIMIT);
        bookService.decorate(list, userId);
        return new Recommendations(list, categories);
    }
}
