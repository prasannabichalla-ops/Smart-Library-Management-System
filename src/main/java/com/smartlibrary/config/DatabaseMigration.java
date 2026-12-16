package com.smartlibrary.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Safe, NON-destructive database check that runs every time the app starts.
 *  - Creates a table only if it does not exist (your data is never dropped or replaced).
 *  - Adds the student-detail columns to "users" only if an older database is missing them.
 *  - Adds speed-up indexes only if they do not exist.
 * With your current library.db nothing is changed except the indexes.
 */
@Component
@Order(1)
public class DatabaseMigration implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseMigration.class);
    private final JdbcTemplate jdbc;

    public DatabaseMigration(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        jdbc.execute("CREATE TABLE IF NOT EXISTS users ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, email TEXT UNIQUE NOT NULL, "
                + "password TEXT NOT NULL, role TEXT DEFAULT 'student', phone TEXT, college TEXT, branch TEXT, "
                + "student_id TEXT, year TEXT, section TEXT)");
        jdbc.execute("CREATE TABLE IF NOT EXISTS books ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, author TEXT NOT NULL, "
                + "category TEXT NOT NULL, quantity INTEGER DEFAULT 1, available INTEGER DEFAULT 1)");
        jdbc.execute("CREATE TABLE IF NOT EXISTS transactions ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, user_id INTEGER NOT NULL, book_id INTEGER NOT NULL, "
                + "borrowed_at TEXT DEFAULT CURRENT_TIMESTAMP, returned_at TEXT, status TEXT DEFAULT 'borrowed')");
        jdbc.execute("CREATE TABLE IF NOT EXISTS waitlist ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, user_id INTEGER NOT NULL, book_id INTEGER NOT NULL, "
                + "created_at TEXT DEFAULT CURRENT_TIMESTAMP, status TEXT DEFAULT 'waiting')");

        List<Map<String, Object>> columns = jdbc.queryForList("PRAGMA table_info(users)");
        for (String col : List.of("phone", "college", "branch", "student_id", "year", "section")) {
            boolean exists = columns.stream().anyMatch(c -> col.equals(c.get("name")));
            if (!exists) {
                jdbc.execute("ALTER TABLE users ADD COLUMN " + col + " TEXT");
                log.info("Database migration: added missing column users.{}", col);
            }
        }

        jdbc.execute("CREATE INDEX IF NOT EXISTS idx_tx_user_status ON transactions(user_id, status)");
        jdbc.execute("CREATE INDEX IF NOT EXISTS idx_tx_book_status ON transactions(book_id, status)");
        jdbc.execute("CREATE INDEX IF NOT EXISTS idx_wait_book_status ON waitlist(book_id, status)");
        jdbc.execute("CREATE INDEX IF NOT EXISTS idx_wait_user_status ON waitlist(user_id, status)");
        log.info("Database check finished. Your existing data was kept.");
    }
}
