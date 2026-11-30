package com.campusflow.repository;

import com.campusflow.entity.*;
import com.campusflow.database.Database;
import java.sql.*;
import java.util.*;

public class TeacherRepository {
    private static final String SELECT = "SELECT t.id, u.first_name, u.last_name, u.email, t.specialty "
            + "FROM teachers t JOIN users u ON u.id = t.user_id";

    private static Teacher map(ResultSet rs) throws SQLException {
        return new Teacher(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5));
    }

    public List<Teacher> findAll() throws SQLException {
        return Db.query(SELECT + " ORDER BY u.last_name, u.first_name", TeacherRepository::map);
    }

    /** The user account and the teacher are saved together, or not at all. */
    public void add(String first, String last, String email, String password, String specialty) throws SQLException {
        try (Connection c = Database.connect()) {
            c.setAutoCommit(false);
            try {
                Db.update(c, "INSERT INTO users(first_name, last_name, email, password_hash, role) "
                        + "VALUES (?,?,?,?,'TEACHER')", first, last, email, Passwords.hash(password));
                Db.update(c, "INSERT INTO teachers(user_id, specialty) VALUES (LAST_INSERT_ID(), ?)", specialty);
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public void update(int id, String first, String last, String email, String password, String specialty)
            throws SQLException {
        Db.update("UPDATE teachers t JOIN users u ON u.id = t.user_id "
                + "SET u.first_name = ?, u.last_name = ?, u.email = ?, t.specialty = ? WHERE t.id = ?",
                first, last, email, specialty, id);
        if (!password.isEmpty()) {
            Db.update("UPDATE users SET password_hash = ? WHERE id = (SELECT user_id FROM teachers WHERE id = ?)",
                    Passwords.hash(password), id);
        }
    }

    public void delete(int id) throws SQLException {
        Db.update("DELETE FROM users WHERE id = (SELECT user_id FROM teachers WHERE id = ?)", id);
    }

    public Optional<Integer> idOfUser(int userId) throws SQLException {
        return Db.query("SELECT id FROM teachers WHERE user_id = ?", rs -> rs.getInt(1), userId)
                .stream().findFirst();
    }
}
