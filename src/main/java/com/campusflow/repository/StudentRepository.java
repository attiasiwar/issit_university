package com.campusflow.repository;

import com.campusflow.entity.*;
import com.campusflow.database.Database;
import java.sql.*;
import java.util.*;

public class StudentRepository {
    private static final String SELECT = "SELECT t.id, u.first_name, u.last_name, u.email, t.level "
            + "FROM students t JOIN users u ON u.id = t.user_id";

    private static Student map(ResultSet rs) throws SQLException {
        return new Student(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getInt(5));
    }

    public List<Student> findAll() throws SQLException {
        return Db.query(SELECT + " ORDER BY u.last_name, u.first_name", StudentRepository::map);
    }

    /** The user account and the student are saved together, or not at all. */
    public void add(String first, String last, String email, String password, int level) throws SQLException {
        try (Connection c = Database.connect()) {
            c.setAutoCommit(false);
            try {
                Db.update(c, "INSERT INTO users(first_name, last_name, email, password_hash, role) "
                        + "VALUES (?,?,?,?,'STUDENT')", first, last, email, Passwords.hash(password));
                Db.update(c, "INSERT INTO students(user_id, level) VALUES (LAST_INSERT_ID(), ?)", level);
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public void update(int id, String first, String last, String email, String password, int level)
            throws SQLException {
        Db.update("UPDATE students t JOIN users u ON u.id = t.user_id "
                + "SET u.first_name = ?, u.last_name = ?, u.email = ?, t.level = ? WHERE t.id = ?",
                first, last, email, level, id);
        if (!password.isEmpty()) {
            Db.update("UPDATE users SET password_hash = ? WHERE id = (SELECT user_id FROM students WHERE id = ?)",
                    Passwords.hash(password), id);
        }
    }

    public void delete(int id) throws SQLException {
        Db.update("DELETE FROM users WHERE id = (SELECT user_id FROM students WHERE id = ?)", id);
    }

    public Optional<Integer> idOfUser(int userId) throws SQLException {
        return Db.query("SELECT id FROM students WHERE user_id = ?", rs -> rs.getInt(1), userId)
                .stream().findFirst();
    }
}
