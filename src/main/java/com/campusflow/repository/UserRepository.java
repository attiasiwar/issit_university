package com.campusflow.repository;

import com.campusflow.entity.*;

import java.sql.*;
import java.util.*;

public class UserRepository {
    private static User map(ResultSet rs) throws SQLException {
        return new User(rs.getInt("id"), rs.getString("first_name"), rs.getString("last_name"),
                rs.getString("email"), rs.getString("role"));
    }

    public boolean hasAdmin() throws SQLException {
        return !Db.query("SELECT id FROM users WHERE role = 'ADMIN' LIMIT 1", rs -> rs.getInt(1)).isEmpty();
    }

    public void createAdmin(String first, String last, String email, String password) throws SQLException {
        Db.update("INSERT INTO users(first_name, last_name, email, password_hash, role) VALUES (?,?,?,?,'ADMIN')",
                first, last, email, Passwords.hash(password));
    }

    public Optional<User> login(String email, String password) throws SQLException {
        List<String[]> found = Db.query("SELECT id, password_hash FROM users WHERE email = ?",
                rs -> new String[]{rs.getString(1), rs.getString(2)}, email);
        if (found.isEmpty() || !Passwords.matches(password, found.get(0)[1])) return Optional.empty();
        return findById(Integer.parseInt(found.get(0)[0]));
    }

    public Optional<User> findById(int id) throws SQLException {
        return Db.query("SELECT * FROM users WHERE id = ?", UserRepository::map, id).stream().findFirst();
    }

    public int count(String table) throws SQLException {
        if (!Set.of("students", "teachers", "classes", "courses", "absences").contains(table)) {
            throw new IllegalArgumentException(table);
        }
        return Db.query("SELECT COUNT(*) FROM " + table, rs -> rs.getInt(1)).get(0);
    }

    public List<User> findAll() throws SQLException {
        return Db.query("SELECT * FROM users ORDER BY role, last_name", UserRepository::map);
    }

    public void updateName(int id, String first, String last) throws SQLException {
        Db.update("UPDATE users SET first_name = ?, last_name = ? WHERE id = ?", first, last, id);
    }

    public boolean checkPassword(int id, String password) throws SQLException {
        return Db.query("SELECT password_hash FROM users WHERE id = ?", rs -> rs.getString(1), id)
                .stream().anyMatch(hash -> Passwords.matches(password, hash));
    }

    public void setPassword(int id, String password) throws SQLException {
        Db.update("UPDATE users SET password_hash = ? WHERE id = ?", Passwords.hash(password), id);
    }

    public void delete(int id) throws SQLException {
        Db.update("DELETE FROM users WHERE id = ?", id);
    }
}
