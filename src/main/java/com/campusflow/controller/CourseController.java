package com.campusflow.controller;

import com.campusflow.entity.*;
import com.campusflow.repository.*;
import com.campusflow.web.Html;
import com.campusflow.web.Request;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;

public class CourseController extends CrudController<Course> {
    private final CourseRepository courses = new CourseRepository();
    private final TeacherRepository teachers = new TeacherRepository();
    private final ClassRepository classes = new ClassRepository();

    public CourseController() { super("/courses"); }

    protected List<Course> findAll() throws SQLException { return courses.findAll(); }
    protected int id(Course c) { return c.id(); }
    protected List<String> headers() { return List.of("Cours", "Enseignant", "Classe"); }
    protected List<String> cells(Course c) {
        return List.of(Html.esc(c.name()), Html.esc(c.teacherName()), Html.esc(c.className()));
    }
    protected String fields(Course c) throws SQLException {
        List<Option> t = teachers.findAll().stream()
                .map(x -> new Option(String.valueOf(x.id()), x.firstName() + " " + x.lastName())).toList();
        List<Option> k = classes.findAll().stream()
                .map(x -> new Option(String.valueOf(x.id()), x.name())).toList();
        return Html.input("Nom du cours", "name", "text", c == null ? "" : c.name(), true)
                + Html.select("Enseignant", "teacherId", t, c == null ? "" : c.teacherId(), false)
                + Html.select("Classe", "classId", k, c == null ? "" : c.classId(), false);
    }
    protected void save(Integer id, Request r) throws SQLException {
        String name = r.text("name", "Nom du cours", 150);
        if (id == null) courses.add(name, r.optionalId("teacherId"), r.optionalId("classId"));
        else courses.update(id, name, r.optionalId("teacherId"), r.optionalId("classId"));
    }
    protected void delete(int id) throws SQLException { courses.delete(id); }
}
