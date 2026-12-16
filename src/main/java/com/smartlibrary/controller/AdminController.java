package com.smartlibrary.controller;

import com.smartlibrary.config.AppUserDetails;
import com.smartlibrary.model.Book;
import com.smartlibrary.model.BookForm;
import com.smartlibrary.model.CategoryCount;
import com.smartlibrary.model.MemberForm;
import com.smartlibrary.repository.TransactionRepository;
import com.smartlibrary.repository.WaitlistRepository;
import com.smartlibrary.service.BookService;
import com.smartlibrary.service.LibraryService;
import com.smartlibrary.service.MemberService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

/** Everything the ADMINISTRATOR can do. All URLs start with /admin and require the ADMIN role. */
@Controller
public class AdminController {

    private final BookService bookService;
    private final MemberService memberService;
    private final LibraryService library;
    private final TransactionRepository transactions;
    private final WaitlistRepository waitlist;

    public AdminController(BookService bookService, MemberService memberService, LibraryService library,
                           TransactionRepository transactions, WaitlistRepository waitlist) {
        this.bookService = bookService;
        this.memberService = memberService;
        this.library = library;
        this.transactions = transactions;
        this.waitlist = waitlist;
    }

    // ---------------- Dashboard ----------------

    @GetMapping("/admin")
    public String dashboard(Model model) {
        model.addAttribute("titles", bookService.countTitles());
        model.addAttribute("copiesAvailable", bookService.sumAvailable());
        model.addAttribute("outOfStock", bookService.countOutOfStock());
        model.addAttribute("members", memberService.listMembers().size());
        model.addAttribute("activeLoans", transactions.countActive());
        model.addAttribute("waiting", waitlist.countAllWaiting());
        model.addAttribute("totalTransactions", transactions.countAll());
        model.addAttribute("recent", transactions.adminList(null, null, 8));
        List<CategoryCount> categories = bookService.categories();
        model.addAttribute("categories", categories);
        model.addAttribute("maxCategory", categories.stream().mapToInt(CategoryCount::getCount).max().orElse(1));
        return "admin/dashboard";
    }

    // ---------------- Books ----------------

    @GetMapping("/admin/books")
    public String books(@RequestParam(required = false) String q, Model model) {
        model.addAttribute("books", bookService.search(q, null));
        model.addAttribute("q", q == null ? "" : q);
        return "admin/books";
    }

    @GetMapping("/admin/books/new")
    public String newBookForm(Model model) {
        prepareBookForm(model, new BookForm(), null, false);
        return "admin/book-form";
    }

    @PostMapping("/admin/books/new")
    public String addBook(@ModelAttribute("form") BookForm form, BindingResult binding,
                          Model model, RedirectAttributes ra) {
        List<String> errors = binding.hasErrors()
                ? List.of("Number of copies must be a whole number between 1 and 500.")
                : bookService.validate(form);
        if (errors.isEmpty() && Flash.run(ra, () -> {
            bookService.add(form);
            return "\"" + form.getTitle().trim() + "\" was added to the library.";
        })) {
            return "redirect:/admin/books";
        }
        if (errors.isEmpty()) {
            return "redirect:/admin/books/new";
        }
        prepareBookForm(model, form, null, false);
        model.addAttribute("errors", errors);
        return "admin/book-form";
    }

    @GetMapping("/admin/books/{id}/edit")
    public String editBookForm(@PathVariable long id, Model model, RedirectAttributes ra) {
        Optional<Book> book = bookService.find(id);
        if (book.isEmpty()) {
            ra.addFlashAttribute("error", "That book could not be found.");
            return "redirect:/admin/books";
        }
        BookForm form = new BookForm();
        form.setTitle(book.get().getTitle());
        form.setAuthor(book.get().getAuthor());
        form.setCategory(book.get().getCategory());
        form.setQuantity(book.get().getQuantity());
        prepareBookForm(model, form, book.get(), true);
        return "admin/book-form";
    }

    @PostMapping("/admin/books/{id}/edit")
    public String editBook(@PathVariable long id, @ModelAttribute("form") BookForm form, BindingResult binding,
                           Model model, RedirectAttributes ra) {
        List<String> errors = binding.hasErrors()
                ? List.of("Number of copies must be a whole number between 1 and 500.")
                : bookService.validate(form);
        if (errors.isEmpty()) {
            boolean ok = Flash.run(ra, () -> {
                bookService.edit(id, form);
                return "\"" + form.getTitle().trim() + "\" was updated.";
            });
            return ok ? "redirect:/admin/books" : "redirect:/admin/books/" + id + "/edit";
        }
        prepareBookForm(model, form, bookService.find(id).orElse(null), true);
        model.addAttribute("errors", errors);
        return "admin/book-form";
    }

    @PostMapping("/admin/books/delete")
    public String deleteBook(@RequestParam(required = false) Long bookId, RedirectAttributes ra) {
        if (bookId == null) {
            ra.addFlashAttribute("error", "No book was selected.");
        } else {
            Flash.run(ra, () -> bookService.delete(bookId));
        }
        return "redirect:/admin/books";
    }

    private void prepareBookForm(Model model, BookForm form, Book book, boolean editing) {
        model.addAttribute("form", form);
        model.addAttribute("book", book);
        model.addAttribute("editing", editing);
        model.addAttribute("suggested", BookService.SUGGESTED_CATEGORIES);
    }

    // ---------------- Members ----------------

    @GetMapping("/admin/members")
    public String members(Model model) {
        model.addAttribute("members", memberService.listMembers());
        return "admin/members";
    }

    @GetMapping("/admin/members/new")
    public String newMemberForm(Model model) {
        model.addAttribute("form", new MemberForm());
        addMemberLists(model);
        return "admin/member-form";
    }

    @PostMapping("/admin/members/new")
    public String addMember(@ModelAttribute("form") MemberForm form, Model model, RedirectAttributes ra) {
        List<String> errors = memberService.validate(form);
        if (errors.isEmpty()) {
            boolean ok = Flash.run(ra, () -> {
                memberService.createStudent(form);
                return "Member \"" + form.getName().trim() + "\" was added. They can now sign in with the email and password you set.";
            });
            if (ok) {
                return "redirect:/admin/members";
            }
            return "redirect:/admin/members/new";
        }
        form.setPassword("");
        model.addAttribute("errors", errors);
        addMemberLists(model);
        return "admin/member-form";
    }

    /** Remove-member endpoint: POST /admin/members/remove with the member id in a hidden field. */
    @PostMapping("/admin/members/remove")
    public String removeMember(@RequestParam(required = false) Long memberId,
                               @RequestParam(defaultValue = "false") boolean returnBooks,
                               @AuthenticationPrincipal AppUserDetails admin, RedirectAttributes ra) {
        if (memberId == null) {
            ra.addFlashAttribute("error", "No member was selected, so nothing was removed.");
        } else {
            Flash.run(ra, () -> memberService.removeMember(admin.getId(), memberId, returnBooks));
        }
        return "redirect:/admin/members";
    }

    private void addMemberLists(Model model) {
        model.addAttribute("branches", MemberService.BRANCHES);
        model.addAttribute("years", MemberService.YEARS);
    }

    // ---------------- Transactions ----------------

    @GetMapping("/admin/transactions")
    public String transactionList(@RequestParam(required = false) String status,
                                  @RequestParam(required = false) String q, Model model) {
        model.addAttribute("rows", transactions.adminList(status, q, 500));
        model.addAttribute("status", status == null ? "" : status);
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("activeCount", transactions.countActive());
        return "admin/transactions";
    }

    @PostMapping("/admin/transactions/{id}/return")
    public String markReturned(@PathVariable long id, RedirectAttributes ra) {
        Flash.run(ra, () -> library.adminReturn(id));
        return "redirect:/admin/transactions";
    }
}
