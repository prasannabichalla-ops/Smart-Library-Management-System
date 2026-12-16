package com.smartlibrary.service;

import com.smartlibrary.model.Book;
import com.smartlibrary.model.LoanRow;
import com.smartlibrary.repository.BookRepository;
import com.smartlibrary.repository.TransactionRepository;
import com.smartlibrary.repository.WaitlistRepository;
import com.smartlibrary.repository.WaitlistRepository.Entry;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * The core library rules: borrow, return, and the first-come-first-served (FIFO) waiting list.
 *
 * How the waiting list works:
 *  1. Student joins the list when a book has no copies left (status "waiting").
 *  2. When someone returns the book, the OLDEST waiting student becomes "ready".
 *     The returned copy is held for that student (it does NOT go back on the shelf).
 *  3. The student presses "Borrow now" - the entry becomes "fulfilled" and a loan is created.
 *  4. If nobody is waiting when a copy comes back, it simply goes back on the shelf.
 *
 * Every method is @Transactional: if anything fails, all database changes are undone.
 */
@Service
public class LibraryService {

    private final BookRepository books;
    private final TransactionRepository transactions;
    private final WaitlistRepository waitlist;

    public LibraryService(BookRepository books, TransactionRepository transactions, WaitlistRepository waitlist) {
        this.books = books;
        this.transactions = transactions;
        this.waitlist = waitlist;
    }

    @Transactional
    public String borrow(long userId, long bookId) {
        Book book = books.findById(bookId)
                .orElseThrow(() -> new LibraryException("That book could not be found."));
        if (transactions.hasActiveLoan(userId, bookId)) {
            throw new LibraryException("You have already borrowed \"" + book.getTitle() + "\".");
        }
        Optional<Entry> open = waitlist.findOpen(userId, bookId);
        if (open.isPresent() && "ready".equals(open.get().status)) {
            return claimWaitlist(userId, open.get().id);   // a copy is being held for this student
        }
        if (!books.takeCopy(bookId)) {
            throw new LibraryException("No copies of \"" + book.getTitle()
                    + "\" are available right now. You can join the waiting list.");
        }
        open.ifPresent(e -> waitlist.setStatus(e.id, "fulfilled"));
        transactions.insertBorrow(userId, bookId);
        return "You borrowed \"" + book.getTitle() + "\". Enjoy your reading!";
    }

    @Transactional
    public String returnBook(long userId, long transactionId) {
        LoanRow loan = transactions.findActiveById(transactionId)
                .filter(l -> transactions.findOwnerOfActive(transactionId).map(o -> o == userId).orElse(false))
                .orElseThrow(() -> new LibraryException("That borrowed book could not be found."));
        return finishReturn(loan, "Thank you! \"" + loan.getTitle() + "\" was returned.");
    }

    /** Admin marks a loan as returned on behalf of the student. */
    @Transactional
    public String adminReturn(long transactionId) {
        LoanRow loan = transactions.findActiveById(transactionId)
                .orElseThrow(() -> new LibraryException("That transaction is not an active loan."));
        return finishReturn(loan, "\"" + loan.getTitle() + "\" was marked as returned.");
    }

    private String finishReturn(LoanRow loan, String message) {
        if (!transactions.markReturned(loan.getTransactionId())) {
            throw new LibraryException("That book was already returned.");
        }
        boolean heldForNext = releaseCopy(loan.getBookId());
        return heldForNext ? message + " The next student in the waiting list has been notified." : message;
    }

    @Transactional
    public String joinWaitlist(long userId, long bookId) {
        Book book = books.findById(bookId)
                .orElseThrow(() -> new LibraryException("That book could not be found."));
        if (transactions.hasActiveLoan(userId, bookId)) {
            throw new LibraryException("You already have \"" + book.getTitle() + "\" borrowed.");
        }
        Optional<Entry> open = waitlist.findOpen(userId, bookId);
        if (open.isPresent()) {
            throw new LibraryException("You are already on the waiting list for \"" + book.getTitle() + "\".");
        }
        if (book.getAvailable() > 0) {
            throw new LibraryException("\"" + book.getTitle() + "\" is available right now - you can borrow it directly.");
        }
        waitlist.insert(userId, bookId);
        return "You joined the waiting list for \"" + book.getTitle() + "\". We will hold a copy for you in order.";
    }

    /** The student turns a "ready" waiting-list entry into a real loan. */
    @Transactional
    public String claimWaitlist(long userId, long waitId) {
        Entry entry = waitlist.findById(waitId)
                .filter(e -> e.userId == userId)
                .orElseThrow(() -> new LibraryException("That waiting-list entry could not be found."));
        if (!"ready".equals(entry.status)) {
            throw new LibraryException("This book is not ready for you yet. Please wait for your turn.");
        }
        Book book = books.findById(entry.bookId)
                .orElseThrow(() -> new LibraryException("That book could not be found."));
        if (transactions.hasActiveLoan(userId, entry.bookId)) {
            throw new LibraryException("You have already borrowed \"" + book.getTitle() + "\".");
        }
        waitlist.setStatus(entry.id, "fulfilled");
        transactions.insertBorrow(userId, entry.bookId);
        return "\"" + book.getTitle() + "\" is yours! It is now in My Books.";
    }

    @Transactional
    public String cancelWaitlist(long userId, long waitId) {
        Entry entry = waitlist.findById(waitId)
                .filter(e -> e.userId == userId)
                .orElseThrow(() -> new LibraryException("That waiting-list entry could not be found."));
        if ("waiting".equals(entry.status)) {
            waitlist.setStatus(entry.id, "cancelled");
        } else if ("ready".equals(entry.status)) {
            waitlist.setStatus(entry.id, "cancelled");
            releaseCopy(entry.bookId);        // pass the held copy to the next student (or back to the shelf)
        } else {
            throw new LibraryException("That waiting-list entry is no longer active.");
        }
        return "You were removed from the waiting list.";
    }

    /**
     * A copy became free. FIFO: give it to the oldest waiting student, otherwise put it back on the shelf.
     * Returns true when it was held for a waiting student.
     */
    @Transactional
    public boolean releaseCopy(long bookId) {
        Optional<Entry> next = waitlist.nextWaiting(bookId);
        if (next.isPresent()) {
            waitlist.setStatus(next.get().id, "ready");
            return true;
        }
        books.putCopyBack(bookId);
        return false;
    }
}
