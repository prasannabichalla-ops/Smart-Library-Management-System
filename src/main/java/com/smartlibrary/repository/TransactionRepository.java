package com.smartlibrary.repository;

import com.smartlibrary.model.AdminTransaction;
import com.smartlibrary.model.LoanRow;
import com.smartlibrary.util.SqlText;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** All SQL for the "transactions" table (borrow / return records). */
@Repository
public class TransactionRepository {

    private final JdbcTemplate jdbc;

    public TransactionRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<LoanRow> LOAN_MAPPER = (rs, i) -> {
        LoanRow r = new LoanRow();
        r.setTransactionId(rs.getLong("tid"));
        r.setBookId(rs.getLong("book_id"));
        r.setTitle(rs.getString("title"));
        r.setAuthor(rs.getString("author"));
        r.setCategory(rs.getString("category"));
        r.setBorrowedAt(rs.getString("borrowed_at"));
        r.setReturnedAt(rs.getString("returned_at"));
        r.setStatus(rs.getString("status"));
        return r;
    };

    // LEFT JOIN so history stays readable even if a book was deleted later.
    private static final String LOAN_SELECT =
            "SELECT t.id AS tid, t.book_id, COALESCE(b.title, 'Deleted book') AS title, "
          + "COALESCE(b.author, '') AS author, COALESCE(b.category, '') AS category, "
          + "t.borrowed_at, t.returned_at, t.status "
          + "FROM transactions t LEFT JOIN books b ON b.id = t.book_id ";

    public void insertBorrow(long userId, long bookId) {
        jdbc.update("INSERT INTO transactions (user_id, book_id, status) VALUES (?, ?, 'borrowed')", userId, bookId);
    }

    public boolean hasActiveLoan(long userId, long bookId) {
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM transactions WHERE user_id = ? AND book_id = ? AND status = 'borrowed'",
                Integer.class, userId, bookId);
        return n != null && n > 0;
    }

    /** Finds a borrowed (not yet returned) transaction by id. */
    public Optional<LoanRow> findActiveById(long transactionId) {
        return jdbc.query(LOAN_SELECT + "WHERE t.id = ? AND t.status = 'borrowed'", LOAN_MAPPER, transactionId)
                .stream().findFirst();
    }

    public Optional<Long> findOwnerOfActive(long transactionId) {
        List<Long> list = jdbc.queryForList(
                "SELECT user_id FROM transactions WHERE id = ? AND status = 'borrowed'", Long.class, transactionId);
        return list.stream().findFirst();
    }

    /** Marks the loan as returned. Returns false if it was already returned. */
    public boolean markReturned(long transactionId) {
        return jdbc.update("UPDATE transactions SET status = 'returned', returned_at = CURRENT_TIMESTAMP "
                + "WHERE id = ? AND status = 'borrowed'", transactionId) == 1;
    }

    public List<LoanRow> activeByUser(long userId) {
        return jdbc.query(LOAN_SELECT + "WHERE t.user_id = ? AND t.status = 'borrowed' ORDER BY t.id DESC",
                LOAN_MAPPER, userId);
    }

    /** Newest first. limit <= 0 means "all rows". */
    public List<LoanRow> historyByUser(long userId, int limit) {
        if (limit > 0) {
            return jdbc.query(LOAN_SELECT + "WHERE t.user_id = ? ORDER BY t.id DESC LIMIT ?", LOAN_MAPPER, userId, limit);
        }
        return jdbc.query(LOAN_SELECT + "WHERE t.user_id = ? ORDER BY t.id DESC", LOAN_MAPPER, userId);
    }

    public Set<Long> activeBookIds(long userId) {
        return new HashSet<>(jdbc.queryForList(
                "SELECT book_id FROM transactions WHERE user_id = ? AND status = 'borrowed'", Long.class, userId));
    }

    /** Category names of everything the student ever borrowed, most recent first (duplicates included). */
    public List<String> categoriesBorrowed(long userId) {
        return jdbc.queryForList(
                "SELECT b.category FROM transactions t JOIN books b ON b.id = t.book_id "
              + "WHERE t.user_id = ? ORDER BY t.id DESC", String.class, userId);
    }

    public int countActiveByBook(long bookId) {
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM transactions WHERE book_id = ? AND status = 'borrowed'", Integer.class, bookId);
        return n == null ? 0 : n;
    }

    public int countActiveByUser(long userId) {
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM transactions WHERE user_id = ? AND status = 'borrowed'", Integer.class, userId);
        return n == null ? 0 : n;
    }

    public int countActive() {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM transactions WHERE status = 'borrowed'", Integer.class);
        return n == null ? 0 : n;
    }

    public int countAll() {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM transactions", Integer.class);
        return n == null ? 0 : n;
    }

    public int countByUser(long userId) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM transactions WHERE user_id = ?", Integer.class, userId);
        return n == null ? 0 : n;
    }

    /** Admin view: all transactions, optional status ("borrowed"/"returned") and text search. */
    public List<AdminTransaction> adminList(String status, String q, int limit) {
        StringBuilder sql = new StringBuilder(
                "SELECT t.id, u.name AS member_name, u.email AS member_email, u.student_id, b.title AS book_title, "
              + "t.borrowed_at, t.returned_at, t.status "
              + "FROM transactions t LEFT JOIN users u ON u.id = t.user_id LEFT JOIN books b ON b.id = t.book_id "
              + "WHERE 1 = 1");
        List<Object> args = new ArrayList<>();
        if ("borrowed".equals(status) || "returned".equals(status)) {
            sql.append(" AND t.status = ?");
            args.add(status);
        }
        if (q != null && !q.isBlank()) {
            String like = SqlText.contains(q);
            sql.append(" AND (u.name LIKE ? ESCAPE '\\' OR u.email LIKE ? ESCAPE '\\' "
                    + "OR u.student_id LIKE ? ESCAPE '\\' OR b.title LIKE ? ESCAPE '\\')");
            args.add(like);
            args.add(like);
            args.add(like);
            args.add(like);
        }
        sql.append(" ORDER BY t.id DESC LIMIT ?");
        args.add(limit);
        return jdbc.query(sql.toString(), (rs, i) -> {
            AdminTransaction a = new AdminTransaction();
            a.setId(rs.getLong("id"));
            a.setMemberName(rs.getString("member_name"));
            a.setMemberEmail(rs.getString("member_email"));
            a.setStudentId(rs.getString("student_id"));
            a.setBookTitle(rs.getString("book_title"));
            a.setBorrowedAt(rs.getString("borrowed_at"));
            a.setReturnedAt(rs.getString("returned_at"));
            a.setStatus(rs.getString("status"));
            return a;
        }, args.toArray());
    }
}
