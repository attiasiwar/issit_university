package com.campusflow.repository;

import com.campusflow.entity.*;

import java.sql.*;
import java.util.*;

public class ClassRepository {
    public List<SchoolClass> findAll() throws SQLException {
        return Db.query("SELECT id, name, level FROM classes ORDER BY level, name",
                rs -> new SchoolClass(rs.getInt(1), rs.getString(2), rs.getInt(3)));
    }

    public void add(String name, int level) throws SQLException {
        Db.update("INSERT INTO classes(name, level) VALUES (?,?)", name, level);
    }

    public void update(int id, String name, int level) throws SQLException {
        Db.update("UPDATE classes SET name = ?, level = ? WHERE id = ?", name, level, id);
    }

    public void delete(int id) throws SQLException {
        Db.update("DELETE FROM classes WHERE id = ?", id);
    }
}
