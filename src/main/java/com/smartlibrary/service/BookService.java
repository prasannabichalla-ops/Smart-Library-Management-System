package com.smartlibrary.service;

import com.smartlibrary.model.Book;
import com.smartlibrary.model.BookForm;
import com.smartlibrary.model.CategoryCount;
import com.smartlibrary.model.WaitRow;
import com.smartlibrary.repository.BookRepository;
import com.smartlibrary.repository.TransactionRepository;
import com.smartlibrary.repository.WaitlistRepository;
import com.smartlibrary.repository.WaitlistRepository.Entry;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Book catalogue: searching (students) and add / edit / delete (admin). */
@Service
public class BookService {

    /** Suggested categories (same list as the old app). Admins can also type a new one. */
    public static final List<String> SUGGESTED_CATEGORIES = List.of(
            "Programming", "Computer Science", "Artificial Intelligence", "Web Development",
            "Self Development", "Fiction", "Fantasy", "Science", "Other");

    private final BookRepository books;
    private final TransactionRepository transactions;
    private final WaitlistRepository waitlist;

    public BookService(BookRepository books, TransactionRepository transactions, WaitlistRepository waitlist) {
        this.books = books;
        this.transactions = transactions;
        this.waitlist = waitlist;
    }

    public List<Book> search(String q, String category) {
        return books.search(q, category);
    }

    public Optional<Book> find(long id) {
        return books.findById(id);
    }

    public List<CategoryCount> categories() {
        return books.categories();
    }

    public List<Book> featured(int limit) {
        return books.featured(limit);
    }

    public int countTitles() {
        return books.countTitles();
    }

    public int sumAvailable() {
        return books.sumAvailable();
    }

    public int countOutOfStock() {
        return books.countOutOfStock();
    }

    /** Adds "borrowed / waiting / ready" labels for one student to a list of books. */
    public List<Book> decorate(List<Book> list, long userId) {
        Set<Long> borrowed = transactions.activeBookIds(userId);
        Map<Long, WaitRow> waits = waitlist.activeByUserMap(userId);
        for (Book b : list) {
            if (borrowed.contains(b.getId())) {
                b.setMyStatus("borrowed");
            } else if (waits.containsKey(b.getId())) {
                WaitRow w = waits.get(b.getId());
                b.setMyStatus(w.getStatus());
                b.setMyPosition(w.getPosition());
            }
        }
        return list;
    }

    // ---------------- Admin ----------------

    public List<String> validate(BookForm f) {
        List<String> errors = new ArrayList<>();
        if (isBlank(f.getTitle())) errors.add("Please enter the book title.");
        else if (f.getTitle().trim().length() > 200) errors.add("The title is too long (maximum 200 characters).");
        if (isBlank(f.getAuthor())) errors.add("Please enter the author.");
        else if (f.getAuthor().trim().length() > 150) errors.add("The author name is too long (maximum 150 characters).");
        if (isBlank(f.getCategory())) errors.add("Please choose or type a category.");
        else if (f.getCategory().trim().length() > 80) errors.add("The category is too long (maximum 80 characters).");
        if (f.getQuantity() < 1 || f.getQuantity() > 500) errors.add("Number of copies must be between 1 and 500.");
        return errors;
    }

    @Transactional
    public void add(BookForm f) {
        List<String> errors = validate(f);
        if (!errors.isEmpty()) throw new LibraryException(String.join(" ", errors));
        books.insert(f.getTitle().trim(), f.getAuthor().trim(), f.getCategory().trim(), f.getQuantity());
    }

    /**
     * Edits a book. "Copies in use" = borrowed copies + copies held for the waiting list.
     * The new quantity cannot be smaller than that. Available copies are recalculated from real
     * records, and if copies become free, waiting students are promoted in FIFO order.
     */
    @Transactional
    public void edit(long id, BookForm f) {
        List<String> errors = validate(f);
        if (!errors.isEmpty()) throw new LibraryException(String.join(" ", errors));
        books.findById(id).orElseThrow(() -> new LibraryException("That book could not be found."));
        int inUse = transactions.countActiveByBook(id) + waitlist.countReadyByBook(id);
        if (f.getQuantity() < inUse) {
            throw new LibraryException("This book has " + inUse + " cop" + (inUse == 1 ? "y" : "ies")
                    + " borrowed or reserved, so the total cannot be less than " + inUse + ".");
        }
        int available = f.getQuantity() - inUse;
        while (available > 0) {
            Optional<Entry> next = waitlist.nextWaiting(id);
            if (next.isEmpty()) break;
            waitlist.setStatus(next.get().id, "ready");
            available--;
        }
        books.update(id, f.getTitle().trim(), f.getAuthor().trim(), f.getCategory().trim(), f.getQuantity(), available);
    }

    @Transactional
    public String delete(long id) {
        Book book = books.findById(id).orElseThrow(() -> new LibraryException("That book could not be found."));
        int inUse = transactions.countActiveByBook(id) + waitlist.countReadyByBook(id);
        if (inUse > 0) {
            throw new LibraryException("\"" + book.getTitle() + "\" cannot be deleted while " + inUse
                    + " cop" + (inUse == 1 ? "y is" : "ies are") + " borrowed or reserved.");
        }
        waitlist.deleteByBook(id);     // remove people still waiting for a book that no longer exists
        books.delete(id);
        return "\"" + book.getTitle() + "\" was deleted. Past transaction history is kept.";
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
