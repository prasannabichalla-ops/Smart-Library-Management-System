package com.smartlibrary.service;

import com.smartlibrary.model.LoanRow;
import com.smartlibrary.model.Member;
import com.smartlibrary.model.MemberForm;
import com.smartlibrary.model.User;
import com.smartlibrary.repository.TransactionRepository;
import com.smartlibrary.repository.UserRepository;
import com.smartlibrary.repository.WaitlistRepository;
import com.smartlibrary.repository.WaitlistRepository.Entry;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Student accounts: registration, admin "add member", and safe member removal. */
@Service
public class MemberService {

    public static final List<String> BRANCHES = List.of("CSE", "ECE", "EEE", "Mechanical", "Civil", "IT", "Other");
    public static final List<String> YEARS = List.of("1st Year", "2nd Year", "3rd Year", "4th Year");

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern PHONE = Pattern.compile("^\\d{10}$");

    private final UserRepository users;
    private final TransactionRepository transactions;
    private final WaitlistRepository waitlist;
    private final LibraryService library;
    private final PasswordEncoder encoder;

    public MemberService(UserRepository users, TransactionRepository transactions, WaitlistRepository waitlist,
                         LibraryService library, PasswordEncoder encoder) {
        this.users = users;
        this.transactions = transactions;
        this.waitlist = waitlist;
        this.library = library;
        this.encoder = encoder;
    }

    public List<Member> listMembers() {
        return users.listMembers();
    }

    /** Checks the form. Returns a list of problems (empty list = everything is fine). */
    public List<String> validate(MemberForm f) {
        List<String> errors = new ArrayList<>();
        String name = trim(f.getName());
        String email = trim(f.getEmail());
        String phone = trim(f.getPhone());
        String password = f.getPassword() == null ? "" : f.getPassword();

        if (name.isEmpty()) errors.add("Please enter the full name.");
        else if (name.length() > 100) errors.add("The name is too long (maximum 100 characters).");

        if (email.isEmpty()) errors.add("Please enter an email address.");
        else if (email.length() > 150 || !EMAIL.matcher(email).matches()) errors.add("Please enter a valid email address.");
        else if (users.emailExists(email)) errors.add("That email address is already registered.");

        if (!PHONE.matcher(phone).matches()) errors.add("Phone number must be exactly 10 digits.");

        if (password.length() < 6) errors.add("Password must be at least 6 characters long.");
        else if (password.length() > 64) errors.add("Password is too long (maximum 64 characters).");

        if (trim(f.getCollege()).length() > 120) errors.add("College name is too long.");
        if (trim(f.getStudentId()).length() > 40) errors.add("Student ID is too long.");
        if (trim(f.getSection()).length() > 20) errors.add("Section is too long.");
        if (!trim(f.getBranch()).isEmpty() && !BRANCHES.contains(trim(f.getBranch()))) errors.add("Please choose a branch from the list.");
        if (!trim(f.getYear()).isEmpty() && !YEARS.contains(trim(f.getYear()))) errors.add("Please choose a year from the list.");
        return errors;
    }

    /**
     * Creates a STUDENT account. The role is set here on the server - it never comes from the
     * browser, so nobody can register themselves as an administrator.
     */
    @Transactional
    public void createStudent(MemberForm f) {
        List<String> errors = validate(f);
        if (!errors.isEmpty()) {
            throw new LibraryException(String.join(" ", errors));
        }
        User u = new User();
        u.setName(trim(f.getName()));
        u.setEmail(trim(f.getEmail()).toLowerCase(Locale.ROOT));
        u.setPassword(encoder.encode(f.getPassword()));
        u.setRole("student");
        u.setPhone(trim(f.getPhone()));
        u.setCollege(trim(f.getCollege()));
        u.setBranch(trim(f.getBranch()));
        u.setStudentId(trim(f.getStudentId()));
        u.setYear(trim(f.getYear()));
        u.setSection(trim(f.getSection()));
        users.insert(u);
    }

    /**
     * Removes a student safely.
     *  - Administrator accounts (and your own account) can never be removed.
     *  - If the student still holds borrowed books, removal is refused unless returnBooks is true;
     *    then those books are marked returned first so every copy goes back to the library.
     *  - Copies held for the student on the waiting list are passed on in FIFO order.
     *  - Their waiting-list rows are deleted. Past transaction history is KEPT (shown as "Removed member").
     * Everything happens in ONE database transaction: either it all works or nothing changes.
     */
    @Transactional
    public String removeMember(long currentAdminId, long memberId, boolean returnBooks) {
        User target = users.findById(memberId)
                .orElseThrow(() -> new LibraryException("That member no longer exists. The list has been refreshed."));
        if (target.isAdmin() || target.getId() == currentAdminId) {
            throw new LibraryException("Administrator accounts cannot be removed.");
        }
        List<LoanRow> loans = transactions.activeByUser(memberId);
        if (!loans.isEmpty() && !returnBooks) {
            throw new LibraryException(target.getName() + " still has " + loans.size() + " borrowed book"
                    + (loans.size() == 1 ? "" : "s") + ". Mark the book"
                    + (loans.size() == 1 ? "" : "s") + " as returned first, or tick \"Also mark their borrowed books as returned\".");
        }

        // 1. Stop the member from receiving any more copies.
        List<Entry> open = waitlist.openEntriesByUser(memberId);
        for (Entry e : open) {
            if ("waiting".equals(e.status)) {
                waitlist.setStatus(e.id, "cancelled");
            }
        }
        // 2. Copies that were being held for them go to the next student (or back on the shelf).
        for (Entry e : open) {
            if ("ready".equals(e.status)) {
                waitlist.setStatus(e.id, "cancelled");
                library.releaseCopy(e.bookId);
            }
        }
        // 3. Return their borrowed books (only when the admin agreed).
        for (LoanRow loan : loans) {
            library.adminReturn(loan.getTransactionId());
        }
        // 4. Delete the rest of their waiting-list rows and the account itself.
        waitlist.deleteByUser(memberId);
        users.deleteById(memberId);
        return "Member \"" + target.getName() + "\" was removed.";
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
