package com.campusflow.controller;

import com.campusflow.entity.*;
import com.campusflow.repository.*;
import com.campusflow.web.Html;
import com.campusflow.web.Request;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;

public class TeacherController extends CrudController<Teacher> {
    private final TeacherRepository teachers = new TeacherRepository();

    public TeacherController() { super("/teachers"); }

    protected List<Teacher> findAll() throws SQLException { return teachers.findAll(); }
    protected int id(Teacher t) { return t.id(); }
    protected List<String> headers() { return List.of("Prénom", "Nom", "Email", "Spécialité"); }
    protected List<String> cells(Teacher t) {
        return List.of(Html.esc(t.firstName()), Html.esc(t.lastName()), Html.esc(t.email()), Html.esc(t.specialty()));
    }
    protected String fields(Teacher t) {
        return person(t == null ? "" : t.firstName(), t == null ? "" : t.lastName(),
                t == null ? "" : t.email(), t == null)
                + Html.input("Spécialité", "specialty", "text", t == null ? "" : t.specialty(), true);
    }
    protected void save(Integer id, Request r) throws SQLException {
        String first = r.text("firstName", "Prénom", 100), last = r.text("lastName", "Nom", 100);
        String email = email(r), password = password(r, id == null);
        String specialty = r.text("specialty", "Spécialité", 100);
        if (id == null) teachers.add(first, last, email, password, specialty);
        else teachers.update(id, first, last, email, password, specialty);
    }
    protected void delete(int id) throws SQLException { teachers.delete(id); }
}
