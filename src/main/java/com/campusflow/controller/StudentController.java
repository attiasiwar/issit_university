package com.campusflow.controller;

import com.campusflow.entity.*;
import com.campusflow.repository.*;
import com.campusflow.web.Html;
import com.campusflow.web.Request;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;

public class StudentController extends CrudController<Student> {
    private final StudentRepository students = new StudentRepository();

    private final ClassRepository classes = new ClassRepository();
    private final EnrollmentRepository enrollments = new EnrollmentRepository();

    public StudentController() { super("/students"); }

    protected List<Student> findAll() throws SQLException { return students.findAll(); }
    protected int id(Student s) { return s.id(); }
    protected List<String> headers() { return List.of("Prénom", "Nom", "Email", "Niveau", "Classe"); }
    protected List<String> cells(Student s) {
        String className = "";
        try {
            Integer mine = enrollments.classOfStudents().get(s.id());
            for (SchoolClass c : classes.findAll()) if (mine != null && c.id() == mine) className = c.name();
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
        return List.of(Html.esc(s.firstName()), Html.esc(s.lastName()), Html.esc(s.email()),
                "<span class='badge'>" + s.level() + "</span>", Html.esc(className));
    }
    protected String fields(Student s) throws SQLException {
        List<Option> options = classes.findAll().stream()
                .map(c -> new Option(String.valueOf(c.id()), c.name())).toList();
        Integer mine = s == null ? null : enrollments.classOfStudents().get(s.id());
        return person(s == null ? "" : s.firstName(), s == null ? "" : s.lastName(),
                s == null ? "" : s.email(), s == null)
                + Html.input("Niveau", "level", "number", s == null ? "" : s.level(), true)
                + Html.select("Classe", "classId", options, mine, false);
    }
    protected void save(Integer id, Request r) throws SQLException {
        String first = r.text("firstName", "Prénom", 100), last = r.text("lastName", "Nom", 100);
        String email = email(r), password = password(r, id == null);
        int level = r.level();
        if (id == null) students.add(first, last, email, password, level);
        else students.update(id, first, last, email, password, level);
        enrollments.setClass(email, r.optionalId("classId"));
    }
    protected void delete(int id) throws SQLException { students.delete(id); }
}
