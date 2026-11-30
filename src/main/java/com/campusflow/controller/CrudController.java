package com.campusflow.controller;

import com.campusflow.entity.*;
import com.campusflow.repository.*;
import com.campusflow.web.Html;
import com.campusflow.web.Request;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;

/** Shared by the administrator pages: form on top, table below. */
public abstract class CrudController<T> implements Controller {
    private final String path;

    protected CrudController(String path) {
        this.path = path;
    }

    protected abstract List<T> findAll() throws SQLException;
    protected abstract int id(T item);
    protected abstract List<String> headers();
    protected abstract List<String> cells(T item);
    /** The inputs of the form; item is null when adding. */
    protected abstract String fields(T item) throws SQLException;
    /** id is null when adding. */
    protected abstract void save(Integer id, Request r) throws SQLException;
    protected abstract void delete(int id) throws SQLException;

    @Override
    public boolean allows(String role) {
        return role.equals("ADMIN");
    }

    @Override
    public String view(Request r) throws SQLException {
        List<T> items = findAll();
        T edited = items.stream().filter(i -> String.valueOf(id(i)).equals(r.query().get("edit")))
                .findFirst().orElse(null);

        String form = "<form method='post' action='" + path + "/save' class='panel grid'>"
                + Html.hidden("csrf", r.csrf())
                + (edited == null ? "" : Html.hidden("id", id(edited)))
                + fields(edited)
                + "<div class='buttons'><button>" + (edited == null ? "Ajouter" : "Enregistrer") + "</button>"
                + (edited == null ? "" : "<a href='" + path + "'>Annuler</a>") + "</div></form>";

        List<List<String>> rows = new ArrayList<>();
        for (T item : items) {
            List<String> row = new ArrayList<>(cells(item));
            row.add("<div class='actions'><a href='" + path + "?edit=" + id(item) + "'>Modifier</a>"
                    + Html.action(path + "/delete", r.csrf(), Html.hidden("id", id(item)), "Supprimer", "danger")
                    + "</div>");
            rows.add(row);
        }
        List<String> headers = new ArrayList<>(headers());
        headers.add("Actions");
        return form + Html.table(headers, rows);
    }

    @Override
    public void post(String action, Request r) throws SQLException {
        switch (action) {
            case "save" -> save(r.optionalId("id"), r);
            case "delete" -> delete(r.number("id", "id"));
            default -> throw new IllegalArgumentException("Action inconnue.");
        }
    }

    protected static String email(Request r) {
        String email = r.text("email", "Email", 150);
        if (!email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) throw new IllegalArgumentException("Email invalide.");
        return email;
    }

    /** Required when adding; empty means "keep the old one" when editing. */
    protected static String password(Request r, boolean adding) {
        String password = r.form().getOrDefault("password", "");
        if ((adding || !password.isEmpty()) && password.length() < 8) {
            throw new IllegalArgumentException("Le mot de passe doit contenir au moins 8 caractères.");
        }
        return password;
    }

    protected static String person(String first, String last, String email, boolean adding) {
        return Html.input("Prénom", "firstName", "text", first, true)
                + Html.input("Nom", "lastName", "text", last, true)
                + Html.input("Email", "email", "email", email, true)
                + Html.input(adding ? "Mot de passe" : "Nouveau mot de passe (facultatif)",
                        "password", "password", "", adding);
    }
}
