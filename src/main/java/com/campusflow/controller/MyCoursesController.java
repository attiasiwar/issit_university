package com.campusflow.controller;

import com.campusflow.entity.*;
import com.campusflow.repository.*;
import com.campusflow.web.Html;
import com.campusflow.web.Request;

import java.sql.SQLException;
import java.time.LocalTime;
import java.util.*;

/** Teacher: his courses and their students. Student: the courses of his class. */
public class MyCoursesController implements Controller {
    private final Access access = new Access();

    public boolean allows(String role) { return !role.equals("ADMIN"); }

    public String view(Request r) throws SQLException {
        boolean teacher = r.user().role().equals("TEACHER");
        List<List<String>> rows = new ArrayList<>();
        for (Course c : access.courses(r)) {
            String last = teacher
                    ? Html.esc(String.join(", ", access.studentsOf(c).stream()
                            .map(s -> s.firstName() + " " + s.lastName()).toList()))
                    : Html.esc(c.teacherName());
            rows.add(List.of(Html.esc(c.name()), Html.esc(c.className()), last));
        }
        return Html.table(List.of("Cours", "Classe", teacher ? "Étudiants" : "Enseignant"), rows);
    }

    public void post(String action, Request r) {
        throw new IllegalArgumentException("Action non autorisée.");
    }
}
