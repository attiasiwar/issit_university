package com.campusflow.controller;

import com.campusflow.entity.*;
import com.campusflow.repository.*;
import com.campusflow.web.Html;
import com.campusflow.web.Request;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;

public class ClassController extends CrudController<SchoolClass> {
    private final ClassRepository classes = new ClassRepository();

    public ClassController() { super("/classes"); }

    protected List<SchoolClass> findAll() throws SQLException { return classes.findAll(); }
    protected int id(SchoolClass c) { return c.id(); }
    protected List<String> headers() { return List.of("Nom", "Niveau"); }
    protected List<String> cells(SchoolClass c) {
        return List.of(Html.esc(c.name()), "<span class='badge'>" + c.level() + "</span>");
    }
    protected String fields(SchoolClass c) {
        return Html.input("Nom", "name", "text", c == null ? "" : c.name(), true)
                + Html.input("Niveau", "level", "number", c == null ? "" : c.level(), true);
    }
    protected void save(Integer id, Request r) throws SQLException {
        String name = r.text("name", "Nom", 100);
        int level = r.level();
        if (id == null) classes.add(name, level);
        else classes.update(id, name, level);
    }
    protected void delete(int id) throws SQLException { classes.delete(id); }
}
