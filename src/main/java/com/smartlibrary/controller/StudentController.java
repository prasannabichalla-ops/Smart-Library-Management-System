package com.smartlibrary.controller;

import com.smartlibrary.config.AppUserDetails;
import com.smartlibrary.model.Book;
import com.smartlibrary.model.User;
import com.smartlibrary.repository.TransactionRepository;
import com.smartlibrary.repository.UserRepository;
import com.smartlibrary.repository.WaitlistRepository;
import com.smartlibrary.service.BookService;
import com.smartlibrary.service.LibraryService;
import com.smartlibrary.service.RecommendationService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Map;

/**
 * Everything a signed-in STUDENT can do. (Security rules in SecurityConfig make sure
 * only students reach these URLs.)
 */
@Controller
public class StudentController {

    /** After a button press we only go back to one of these pages (prevents "open redirect" tricks). */
    private static final Map<String, String> RETURN_PAGES = Map.of(
            "dashboard", "/dashboard", "books", "/books", "my-books", "/my-books",
            "waitlist", "/waitlist", "recommendations", "/recommendations", "history", "/history");

    private final BookService bookService;
    private final LibraryService library;
    private final RecommendationService recommendations;
    private final TransactionRepository transactions;
    private final WaitlistRepository waitlist;
    private final UserRepository users;

    public StudentController(BookService bookService, LibraryService library, RecommendationService recommendations,
                             TransactionRepository transactions, WaitlistRepository waitlist, UserRepository users) {
        this.bookService = bookService;
        this.library = library;
        this.recommendations = recommendations;
        this.transactions = transactions;
        this.waitlist = waitlist;
        this.users = users;
    }

    // ---------------- Pages ----------------

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal AppUserDetails me, Model model) {
        long id = me.getId();
        List<Book> inStock = bookService.search(null, null).stream().filter(Book::isInStock).limit(6).toList();
        bookService.decorate(inStock, id);
        model.addAttribute("borrowed", transactions.activeByUser(id));
        model.addAttribute("waits", waitlist.activeByUser(id));
        model.addAttribute("recent", transactions.historyByUser(id, 6));
        model.addAttribute("availableBooks", inStock);
        model.addAttribute("recs", recommendations.forStudent(id));
        model.addAttribute("titleCount", bookService.countTitles());
        model.addAttribute("totalBorrowed", transactions.countByUser(id));
        return "student/dashboard";
    }

    @GetMapping("/books")
    public String books(@AuthenticationPrincipal AppUserDetails me,
                        @RequestParam(required = false) String q,
                        @RequestParam(required = false) String category, Model model) {
        List<Book> list = bookService.search(q, category);
        bookService.decorate(list, me.getId());
        model.addAttribute("books", list);
        model.addAttribute("categories", bookService.categories());
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("category", category == null ? "" : category);
        return "student/books";
    }

    @GetMapping("/my-books")
    public String myBooks(@AuthenticationPrincipal AppUserDetails me, Model model) {
        model.addAttribute("borrowed", transactions.activeByUser(me.getId()));
        return "student/my-books";
    }

    @GetMapping("/history")
    public String history(@AuthenticationPrincipal AppUserDetails me, Model model) {
        model.addAttribute("history", transactions.historyByUser(me.getId(), 0));
        return "student/history";
    }

    @GetMapping("/waitlist")
    public String waitlistPage(@AuthenticationPrincipal AppUserDetails me, Model model) {
        model.addAttribute("waits", waitlist.activeByUser(me.getId()));
        return "student/waitlist";
    }

    @GetMapping("/recommendations")
    public String recommendationsPage(@AuthenticationPrincipal AppUserDetails me, Model model) {
        model.addAttribute("recs", recommendations.forStudent(me.getId()));
        return "student/recommendations";
    }

    @GetMapping("/profile")
    public String profile(@AuthenticationPrincipal AppUserDetails me, Model model) {
        User u = users.findById(me.getId()).orElseThrow();
        model.addAttribute("profile", u);
        model.addAttribute("borrowedNow", transactions.countActiveByUser(me.getId()));
        model.addAttribute("totalBorrowed", transactions.countByUser(me.getId()));
        model.addAttribute("onWaitlist", waitlist.countActiveByUser(me.getId()));
        return "student/profile";
    }

    // ---------------- Actions (forms) ----------------

    @PostMapping("/borrow/{bookId}")
    public String borrow(@PathVariable long bookId, @RequestParam(defaultValue = "books") String next,
                         @AuthenticationPrincipal AppUserDetails me, RedirectAttributes ra) {
        Flash.run(ra, () -> library.borrow(me.getId(), bookId));
        return back(next);
    }

    @PostMapping("/return/{transactionId}")
    public String returnBook(@PathVariable long transactionId, @RequestParam(defaultValue = "my-books") String next,
                             @AuthenticationPrincipal AppUserDetails me, RedirectAttributes ra) {
        Flash.run(ra, () -> library.returnBook(me.getId(), transactionId));
        return back(next);
    }

    @PostMapping("/join-waitlist/{bookId}")
    public String join(@PathVariable long bookId, @RequestParam(defaultValue = "books") String next,
                       @AuthenticationPrincipal AppUserDetails me, RedirectAttributes ra) {
        boolean ok = Flash.run(ra, () -> library.joinWaitlist(me.getId(), bookId));
        return ok ? "redirect:/waitlist" : back(next);
    }

    @PostMapping("/claim-waitlist/{waitId}")
    public String claim(@PathVariable long waitId, @RequestParam(defaultValue = "waitlist") String next,
                        @AuthenticationPrincipal AppUserDetails me, RedirectAttributes ra) {
        boolean ok = Flash.run(ra, () -> library.claimWaitlist(me.getId(), waitId));
        return ok ? "redirect:/my-books" : back(next);
    }

    @PostMapping("/cancel-waitlist/{waitId}")
    public String cancel(@PathVariable long waitId, @RequestParam(defaultValue = "waitlist") String next,
                         @AuthenticationPrincipal AppUserDetails me, RedirectAttributes ra) {
        Flash.run(ra, () -> library.cancelWaitlist(me.getId(), waitId));
        return back(next);
    }

    private static String back(String next) {
        return "redirect:" + RETURN_PAGES.getOrDefault(next, "/dashboard");
    }
}
