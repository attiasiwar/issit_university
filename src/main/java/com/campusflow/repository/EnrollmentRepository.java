package com.campusflow.repository;

import com.campusflow.entity.*;
import com.campusflow.database.Database;

import java.sql.*;
import java.util.*;

/** Which class each student belongs to. */
public class EnrollmentRepository {
    public Map<Integer, Integer> classOfStudents() throws SQLException {
        Map<Integer, Integer> map = new HashMap<>();
        Db.query("SELECT student_id, class_id FROM student_classes",
                rs -> map.put(rs.getInt(1), rs.getInt(2)));
        return map;
    }

    public void setClass(String studentEmail, Integer classId) throws SQLException {
        Db.update("DELETE FROM student_classes WHERE student_id IN (SELECT s.id FROM students s "
                + "JOIN users u ON u.id = s.user_id WHERE u.email = ?)", studentEmail);
        if (classId != null) {
            Db.update("INSERT INTO student_classes(student_id, class_id) SELECT s.id, ? FROM students s "
                    + "JOIN users u ON u.id = s.user_id WHERE u.email = ?", classId, studentEmail);
        }
    }
}
