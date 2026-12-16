package com.smartlibrary.repository;

import com.smartlibrary.model.WaitRow;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * All SQL for the "waitlist" table.
 * Status values: waiting -> ready (a copy is held for the student) -> fulfilled (student borrowed it),
 * or cancelled.
 * "First come, first served" (FIFO) works because we always pick the lowest id among "waiting" rows.
 */
@Repository
public class WaitlistRepository {

    private final JdbcTemplate jdbc;

    public WaitlistRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Small helper object: one waitlist row without book details. */
    public static class Entry {
        public long id;
        public long userId;
        public long bookId;
        public String status;
    }

    private static final RowMapper<Entry> ENTRY_MAPPER = (rs, i) -> {
        Entry e = new Entry();
        e.id = rs.getLong("id");
        e.userId = rs.getLong("user_id");
        e.bookId = rs.getLong("book_id");
        e.status = rs.getString("status");
        return e;
    };

    private static final RowMapper<WaitRow> WAIT_MAPPER = (rs, i) -> {
        WaitRow w = new WaitRow();
        w.setId(rs.getLong("id"));
        w.setBookId(rs.getLong("book_id"));
        w.setTitle(rs.getString("title"));
        w.setAuthor(rs.getString("author"));
        w.setCategory(rs.getString("category"));
        w.setCreatedAt(rs.getString("created_at"));
        w.setStatus(rs.getString("status"));
        w.setPosition(rs.getInt("position"));
        return w;
    };

    private static final String WAIT_SELECT =
            "SELECT w.id, w.book_id, COALESCE(b.title, 'Deleted book') AS title, COALESCE(b.author, '') AS author, "
          + "COALESCE(b.category, '') AS category, w.created_at, w.status, "
          + "(SELECT COUNT(*) FROM waitlist w2 WHERE w2.book_id = w.book_id AND w2.status = 'waiting' AND w2.id <= w.id) AS position "
          + "FROM waitlist w LEFT JOIN books b ON b.id = w.book_id ";

    public void insert(long userId, long bookId) {
        jdbc.update("INSERT INTO waitlist (user_id, book_id, status) VALUES (?, ?, 'waiting')", userId, bookId);
    }

    public Optional<Entry> findById(long id) {
        return jdbc.query("SELECT id, user_id, book_id, status FROM waitlist WHERE id = ?", ENTRY_MAPPER, id)
                .stream().findFirst();
    }

    /** The student's open entry (waiting or ready) for a book, if any. */
    public Optional<Entry> findOpen(long userId, long bookId) {
        return jdbc.query("SELECT id, user_id, book_id, status FROM waitlist "
                + "WHERE user_id = ? AND book_id = ? AND status IN ('waiting','ready') ORDER BY id LIMIT 1",
                ENTRY_MAPPER, userId, bookId).stream().findFirst();
    }

    /** FIFO: the student who has waited the longest (lowest id) for this book. */
    public Optional<Entry> nextWaiting(long bookId) {
        return jdbc.query("SELECT id, user_id, book_id, status FROM waitlist "
                + "WHERE book_id = ? AND status = 'waiting' ORDER BY id ASC LIMIT 1", ENTRY_MAPPER, bookId)
                .stream().findFirst();
    }

    public void setStatus(long id, String status) {
        jdbc.update("UPDATE waitlist SET status = ? WHERE id = ?", status, id);
    }

    public List<Entry> openEntriesByUser(long userId) {
        return jdbc.query("SELECT id, user_id, book_id, status FROM waitlist "
                + "WHERE user_id = ? AND status IN ('waiting','ready') ORDER BY id", ENTRY_MAPPER, userId);
    }

    /** Active entries (waiting or ready) for the student's page, oldest first. */
    public List<WaitRow> activeByUser(long userId) {
        return jdbc.query(WAIT_SELECT + "WHERE w.user_id = ? AND w.status IN ('waiting','ready') ORDER BY w.id",
                WAIT_MAPPER, userId);
    }

    /** Map of bookId -> waiting-list row for the student (used to label cards on the Books page). */
    public Map<Long, WaitRow> activeByUserMap(long userId) {
        Map<Long, WaitRow> map = new HashMap<>();
        for (WaitRow w : activeByUser(userId)) {
            map.put(w.getBookId(), w);
        }
        return map;
    }

    public int countReadyByBook(long bookId) {
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM waitlist WHERE book_id = ? AND status = 'ready'", Integer.class, bookId);
        return n == null ? 0 : n;
    }

    public int countActiveByUser(long userId) {
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM waitlist WHERE user_id = ? AND status IN ('waiting','ready')", Integer.class, userId);
        return n == null ? 0 : n;
    }

    public int countAllWaiting() {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM waitlist WHERE status IN ('waiting','ready')", Integer.class);
        return n == null ? 0 : n;
    }

    public void deleteByUser(long userId) {
        jdbc.update("DELETE FROM waitlist WHERE user_id = ?", userId);
    }

    public void deleteByBook(long bookId) {
        jdbc.update("DELETE FROM waitlist WHERE book_id = ?", bookId);
    }
}
