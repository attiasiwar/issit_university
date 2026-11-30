package com.campusflow.repository;

import com.campusflow.entity.*;
import com.campusflow.database.Database;

import java.sql.*;
import java.util.*;

public class GradeRepository {
    public List<Grade> findAll() throws SQLException {
        return Db.query("SELECT g.id, g.student_id, g.course_id, CONCAT(u.first_name, ' ', u.last_name), "
                + "c.name, g.exam_type, g.score FROM grades g JOIN students s ON s.id = g.student_id "
                + "JOIN users u ON u.id = s.user_id JOIN courses c ON c.id = g.course_id "
                + "ORDER BY c.name, u.last_name, g.exam_type",
                rs -> new Grade(rs.getInt(1), rs.getInt(2), rs.getInt(3), rs.getString(4), rs.getString(5),
                        rs.getString(6), rs.getDouble(7)));
    }

    /** Saving the same exam again replaces the old mark. */
    public void save(int studentId, int courseId, String type, double score) throws SQLException {
        Db.update("INSERT INTO grades(student_id, course_id, exam_type, score) VALUES (?,?,?,?) "
                + "ON DUPLICATE KEY UPDATE score = ?", studentId, courseId, type, score, score);
    }

    public void delete(int id) throws SQLException {
        Db.update("DELETE FROM grades WHERE id = ?", id);
    }
}
