package com.campusflow.controller;

import com.campusflow.entity.*;
import com.campusflow.repository.*;
import com.campusflow.web.Html;
import com.campusflow.web.Request;

import java.sql.SQLException;
import java.time.LocalTime;
import java.util.*;

/** Admin only: all the accounts. */
public class UserController implements Controller {
    private final UserRepository users = new UserRepository();

    public boolean allows(String role) { return role.equals("ADMIN"); }

    public String view(Request r) throws SQLException {
        List<List<String>> rows = new ArrayList<>();
        for (User u : users.findAll()) {
            rows.add(List.of(Html.esc(u.firstName() + " " + u.lastName()), Html.esc(u.email()),
                    "<span class='badge'>" + u.role() + "</span>",
                    u.id() == r.user().id() ? "<small>Vous</small>" : Html.action("/users/delete", r.csrf(),
                            Html.hidden("id", u.id()), "Supprimer", "danger")));
        }
        return Html.table(List.of("Nom", "Email", "Rôle", "Actions"), rows);
    }

    public void post(String action, Request r) throws SQLException {
        int id = r.number("id", "id");
        if (!action.equals("delete") || id == r.user().id()) {
            throw new IllegalArgumentException("Vous ne pouvez pas faire cette action.");
        }
        users.delete(id);
    }
}
