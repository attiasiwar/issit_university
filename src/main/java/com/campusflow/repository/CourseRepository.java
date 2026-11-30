package com.campusflow.repository;

import com.campusflow.entity.*;

import java.sql.*;
import java.util.*;

public class CourseRepository {
    public List<Course> findAll() throws SQLException {
        return Db.query("SELECT c.id, c.name, c.teacher_id, c.class_id, "
                + "CONCAT(u.first_name, ' ', u.last_name), k.name FROM courses c "
                + "LEFT JOIN teachers t ON t.id = c.teacher_id LEFT JOIN users u ON u.id = t.user_id "
                + "LEFT JOIN classes k ON k.id = c.class_id ORDER BY c.name",
                rs -> new Course(rs.getInt(1), rs.getString(2), (Integer) rs.getObject(3, Integer.class),
                        (Integer) rs.getObject(4, Integer.class), rs.getString(5), rs.getString(6)));
    }

    public void add(String name, Integer teacherId, Integer classId) throws SQLException {
        Db.update("INSERT INTO courses(name, teacher_id, class_id) VALUES (?,?,?)", name, teacherId, classId);
    }

    public void update(int id, String name, Integer teacherId, Integer classId) throws SQLException {
        Db.update("UPDATE courses SET name = ?, teacher_id = ?, class_id = ? WHERE id = ?",
                name, teacherId, classId, id);
    }

    public void delete(int id) throws SQLException {
        Db.update("DELETE FROM courses WHERE id = ?", id);
    }
}
