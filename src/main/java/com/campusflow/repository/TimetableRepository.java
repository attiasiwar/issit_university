package com.campusflow.repository;

import com.campusflow.entity.*;
import com.campusflow.database.Database;

import java.sql.*;
import java.util.*;

public class TimetableRepository {
    public List<Lesson> findAll() throws SQLException {
        return Db.query("SELECT t.id, t.course_id, t.day_number, t.start_time, t.end_time, t.room, c.name, "
                + "k.name, CONCAT(u.first_name, ' ', u.last_name) FROM timetable t "
                + "JOIN courses c ON c.id = t.course_id LEFT JOIN classes k ON k.id = c.class_id "
                + "LEFT JOIN teachers p ON p.id = c.teacher_id LEFT JOIN users u ON u.id = p.user_id "
                + "ORDER BY t.day_number, t.start_time",
                rs -> new Lesson(rs.getInt(1), rs.getInt(2), rs.getInt(3), rs.getString(4).substring(0, 5),
                        rs.getString(5).substring(0, 5), rs.getString(6), rs.getString(7), rs.getString(8),
                        rs.getString(9)));
    }

    public void add(int courseId, int day, String start, String end, String room) throws SQLException {
        Db.update("INSERT INTO timetable(course_id, day_number, start_time, end_time, room) VALUES (?,?,?,?,?)",
                courseId, day, start, end, room);
    }

    public void delete(int id) throws SQLException {
        Db.update("DELETE FROM timetable WHERE id = ?", id);
    }
}
