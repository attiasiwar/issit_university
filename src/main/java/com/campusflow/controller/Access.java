package com.campusflow.controller;

import com.campusflow.entity.*;
import com.campusflow.repository.*;
import com.campusflow.web.Html;
import com.campusflow.web.Request;

import java.sql.SQLException;
import java.time.LocalTime;
import java.util.*;

/** One place that answers: which courses and students may this user see? */
class Access {
    private final StudentRepository students = new StudentRepository();
    private final TeacherRepository teachers = new TeacherRepository();
    private final CourseRepository courses = new CourseRepository();
    private final EnrollmentRepository enrollments = new EnrollmentRepository();

    int studentId(Request r) throws SQLException {
        return students.idOfUser(r.user().id()).orElse(-1);
    }

    /** Admin: all courses. Teacher: his courses. Student: the courses of his class. */
    List<Course> courses(Request r) throws SQLException {
        List<Course> all = courses.findAll();
        return switch (r.user().role()) {
            case "ADMIN" -> all;
            case "TEACHER" -> {
                Integer me = teachers.idOfUser(r.user().id()).orElse(-1);
                yield all.stream().filter(c -> me.equals(c.teacherId())).toList();
            }
            default -> {
                Integer mine = enrollments.classOfStudents().get(studentId(r));
                yield all.stream().filter(c -> mine != null && mine.equals(c.classId())).toList();
            }
        };
    }

    List<Student> studentsOf(Course course) throws SQLException {
        Map<Integer, Integer> classes = enrollments.classOfStudents();
        return students.findAll().stream()
                .filter(s -> course.classId() != null && course.classId().equals(classes.get(s.id()))).toList();
    }

    /** "studentId:courseId" choices, so a student can only be picked with a course of his class. */
    List<Option> pairs(Request r) throws SQLException {
        List<Option> list = new ArrayList<>();
        for (Course c : courses(r)) {
            for (Student s : studentsOf(c)) {
                list.add(new Option(s.id() + ":" + c.id(), c.name() + " — " + s.firstName() + " " + s.lastName()));
            }
        }
        return list;
    }

    int[] pair(Request r) throws SQLException {
        String value = r.text("pair", "Étudiant et cours", 30);
        if (pairs(r).stream().noneMatch(o -> o.value().equals(value))) {
            throw new IllegalArgumentException("Étudiant ou cours non autorisé.");
        }
        String[] ids = value.split(":");
        return new int[]{Integer.parseInt(ids[0]), Integer.parseInt(ids[1])};
    }
}
