package com.smartlibrary.repository;

import com.smartlibrary.model.Member;
import com.smartlibrary.model.User;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** All SQL for the "users" table. Every value is passed as a ? parameter (no SQL injection). */
@Repository
public class UserRepository {

    private final JdbcTemplate jdbc;

    public UserRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<User> USER_MAPPER = (rs, i) -> {
        User u = new User();
        u.setId(rs.getLong("id"));
        u.setName(rs.getString("name"));
        u.setEmail(rs.getString("email"));
        u.setPassword(rs.getString("password"));
        u.setRole(rs.getString("role"));
        u.setPhone(rs.getString("phone"));
        u.setCollege(rs.getString("college"));
        u.setBranch(rs.getString("branch"));
        u.setStudentId(rs.getString("student_id"));
        u.setYear(rs.getString("year"));
        u.setSection(rs.getString("section"));
        return u;
    };

    private static final RowMapper<Member> MEMBER_MAPPER = (rs, i) -> {
        Member m = new Member();
        m.setId(rs.getLong("id"));
        m.setName(rs.getString("name"));
        m.setEmail(rs.getString("email"));
        m.setPhone(rs.getString("phone"));
        m.setCollege(rs.getString("college"));
        m.setBranch(rs.getString("branch"));
        m.setStudentId(rs.getString("student_id"));
        m.setYear(rs.getString("year"));
        m.setSection(rs.getString("section"));
        m.setActiveLoans(rs.getInt("active_loans"));
        m.setActiveWaits(rs.getInt("active_waits"));
        return m;
    };

    private static final String MEMBER_SELECT =
            "SELECT u.id, u.name, u.email, u.phone, u.college, u.branch, u.student_id, u.year, u.section, "
          + "(SELECT COUNT(*) FROM transactions t WHERE t.user_id = u.id AND t.status = 'borrowed') AS active_loans, "
          + "(SELECT COUNT(*) FROM waitlist w WHERE w.user_id = u.id AND w.status IN ('waiting','ready')) AS active_waits "
          + "FROM users u WHERE u.role = 'student' ";

    public Optional<User> findByEmail(String email) {
        List<User> list = jdbc.query("SELECT * FROM users WHERE lower(email) = lower(?)", USER_MAPPER, email);
        return list.stream().findFirst();
    }

    public Optional<User> findById(long id) {
        List<User> list = jdbc.query("SELECT * FROM users WHERE id = ?", USER_MAPPER, id);
        return list.stream().findFirst();
    }

    public boolean emailExists(String email) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE lower(email) = lower(?)", Integer.class, email);
        return n != null && n > 0;
    }

    public void insert(User u) {
        jdbc.update("INSERT INTO users (name, email, password, role, phone, college, branch, student_id, year, section) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                u.getName(), u.getEmail(), u.getPassword(), u.getRole(), u.getPhone(),
                u.getCollege(), u.getBranch(), u.getStudentId(), u.getYear(), u.getSection());
    }

    public void updatePassword(long id, String hash) {
        jdbc.update("UPDATE users SET password = ? WHERE id = ?", hash, id);
    }

    public void deleteById(long id) {
        jdbc.update("DELETE FROM users WHERE id = ?", id);
    }

    /** Student members with their number of borrowed books / waiting-list entries. */
    public List<Member> listMembers() {
        return jdbc.query(MEMBER_SELECT + "ORDER BY lower(u.name)", MEMBER_MAPPER);
    }

    public Optional<Member> findMember(long id) {
        return jdbc.query(MEMBER_SELECT + "AND u.id = ?", MEMBER_MAPPER, id).stream().findFirst();
    }

    public int countStudents() {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE role = 'student'", Integer.class);
        return n == null ? 0 : n;
    }
}
