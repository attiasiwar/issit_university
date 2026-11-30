package com.campusflow.repository;

import com.campusflow.entity.*;

import java.sql.*;
import java.util.*;

public class AbsenceRepository {
    private static final String SELECT = "SELECT a.id, a.student_id, a.course_id, "
            + "CONCAT(u.first_name, ' ', u.last_name), c.name, a.absence_date, a.status, a.reason "
            + "FROM absences a JOIN students s ON s.id = a.student_id JOIN users u ON u.id = s.user_id "
            + "JOIN courses c ON c.id = a.course_id";
    private static final String ORDER = " ORDER BY a.absence_date DESC, a.id DESC";

    private static Absence map(ResultSet rs) throws SQLException {
        return new Absence(rs.getInt(1), rs.getInt(2), rs.getInt(3), rs.getString(4), rs.getString(5),
                rs.getDate(6).toLocalDate(), rs.getString(7), rs.getString(8));
    }

    public List<Absence> findAll() throws SQLException {
        return Db.query(SELECT + ORDER, AbsenceRepository::map);
    }

    public List<Absence> findByStudent(int studentId) throws SQLException {
        return Db.query(SELECT + " WHERE a.student_id = ?" + ORDER, AbsenceRepository::map, studentId);
    }

    public List<Absence> findByTeacher(int teacherId) throws SQLException {
        return Db.query(SELECT + " WHERE c.teacher_id = ?" + ORDER, AbsenceRepository::map, teacherId);
    }

    public void add(int studentId, int courseId, java.time.LocalDate date) throws SQLException {
        Db.update("INSERT INTO absences(student_id, course_id, absence_date) VALUES (?,?,?)",
                studentId, courseId, java.sql.Date.valueOf(date));
    }

    public void setStatus(int id, String status) throws SQLException {
        Db.update("UPDATE absences SET status = ? WHERE id = ?", status, id);
    }

    /** A student can only explain his own absence. */
    public void setReason(int id, int studentId, String reason) throws SQLException {
        Db.update("UPDATE absences SET reason = ?, status = 'PENDING' "
                + "WHERE id = ? AND student_id = ? AND status <> 'JUSTIFIED'", reason, id, studentId);
    }

    public void delete(int id) throws SQLException {
        Db.update("DELETE FROM absences WHERE id = ?", id);
    }

    /** Students with more than "limit" absences that are not justified. */
    public List<Option> alerts(int limit) throws SQLException {
        return Db.query("SELECT CONCAT(u.first_name, ' ', u.last_name), COUNT(*) FROM absences a "
                + "JOIN students s ON s.id = a.student_id JOIN users u ON u.id = s.user_id "
                + "WHERE a.status <> 'JUSTIFIED' GROUP BY s.id, u.first_name, u.last_name "
                + "HAVING COUNT(*) > ? ORDER BY COUNT(*) DESC",
                rs -> new Option(rs.getString(2), rs.getString(1)), limit);
    }
}
