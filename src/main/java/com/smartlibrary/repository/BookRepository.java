package com.smartlibrary.repository;

import com.smartlibrary.model.Book;
import com.smartlibrary.model.CategoryCount;
import com.smartlibrary.util.SqlText;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** All SQL for the "books" table. */
@Repository
public class BookRepository {

    private final JdbcTemplate jdbc;

    public BookRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    static final RowMapper<Book> BOOK_MAPPER = (rs, i) -> {
        Book b = new Book();
        b.setId(rs.getLong("id"));
        b.setTitle(rs.getString("title"));
        b.setAuthor(rs.getString("author"));
        b.setCategory(rs.getString("category"));
        b.setQuantity(rs.getInt("quantity"));
        b.setAvailable(rs.getInt("available"));
        return b;
    };

    /** Search by title, author or category (same fields as the old Flask app), optional category filter. */
    public List<Book> search(String q, String category) {
        StringBuilder sql = new StringBuilder("SELECT * FROM books WHERE 1 = 1");
        List<Object> args = new ArrayList<>();
        if (q != null && !q.isBlank()) {
            String like = SqlText.contains(q);
            sql.append(" AND (title LIKE ? ESCAPE '\\' OR author LIKE ? ESCAPE '\\' OR category LIKE ? ESCAPE '\\')");
            args.add(like);
            args.add(like);
            args.add(like);
        }
        if (category != null && !category.isBlank()) {
            sql.append(" AND category = ?");
            args.add(category);
        }
        sql.append(" ORDER BY title COLLATE NOCASE");
        return jdbc.query(sql.toString(), BOOK_MAPPER, args.toArray());
    }

    public Optional<Book> findById(long id) {
        return jdbc.query("SELECT * FROM books WHERE id = ?", BOOK_MAPPER, id).stream().findFirst();
    }

    public List<Book> featured(int limit) {
        return jdbc.query("SELECT * FROM books ORDER BY available DESC, id DESC LIMIT ?", BOOK_MAPPER, limit);
    }

    public List<CategoryCount> categories() {
        return jdbc.query("SELECT category, COUNT(*) AS c FROM books GROUP BY category ORDER BY c DESC, category",
                (rs, i) -> new CategoryCount(rs.getString("category"), rs.getInt("c")));
    }

    public void insert(String title, String author, String category, int quantity) {
        jdbc.update("INSERT INTO books (title, author, category, quantity, available) VALUES (?, ?, ?, ?, ?)",
                title, author, category, quantity, quantity);
    }

    public void update(long id, String title, String author, String category, int quantity, int available) {
        jdbc.update("UPDATE books SET title = ?, author = ?, category = ?, quantity = ?, available = ? WHERE id = ?",
                title, author, category, quantity, available, id);
    }

    public void delete(long id) {
        jdbc.update("DELETE FROM books WHERE id = ?", id);
    }

    /** Takes one copy off the shelf. Returns false if there was no copy left. */
    public boolean takeCopy(long id) {
        return jdbc.update("UPDATE books SET available = available - 1 WHERE id = ? AND available > 0", id) == 1;
    }

    /** Puts one copy back (never more than the total quantity). */
    public void putCopyBack(long id) {
        jdbc.update("UPDATE books SET available = MIN(available + 1, quantity) WHERE id = ?", id);
    }

    public int countTitles() {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM books", Integer.class);
        return n == null ? 0 : n;
    }

    public int sumAvailable() {
        Integer n = jdbc.queryForObject("SELECT COALESCE(SUM(available), 0) FROM books", Integer.class);
        return n == null ? 0 : n;
    }

    public int countOutOfStock() {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM books WHERE available <= 0", Integer.class);
        return n == null ? 0 : n;
    }

    /**
     * Recommendation query (same idea as the old app): books from the given categories that the student
     * does not currently hold. Books in the student's most recent category come first.
     */
    public List<Book> recommendFromCategories(List<String> categories, long userId, int limit) {
        StringBuilder in = new StringBuilder();
        for (int i = 0; i < categories.size(); i++) {
            in.append(i == 0 ? "?" : ", ?");
        }
        String sql = "SELECT * FROM books WHERE category IN (" + in + ") "
                + "AND id NOT IN (SELECT book_id FROM transactions WHERE user_id = ? AND status = 'borrowed') "
                + "ORDER BY CASE WHEN category = ? THEN 0 ELSE 1 END, title COLLATE NOCASE LIMIT ?";
        // Arguments must follow the order of the ? marks in the SQL text above.
        List<Object> args = new ArrayList<>(categories);
        args.add(userId);
        args.add(categories.get(0));   // most recent category is listed first
        args.add(limit);
        return jdbc.query(sql, BOOK_MAPPER, args.toArray());
    }

    /** For students with no history: just show books A-Z (same as the old app). */
    public List<Book> anyBooks(int limit) {
        return jdbc.query("SELECT * FROM books ORDER BY title COLLATE NOCASE LIMIT ?", BOOK_MAPPER, limit);
    }
}
