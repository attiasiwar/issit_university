package com.campusflow.controller;

import com.campusflow.entity.*;
import com.campusflow.repository.*;
import com.campusflow.web.Html;
import com.campusflow.web.Request;

import java.sql.SQLException;
import java.time.LocalTime;
import java.util.*;

/** Every user manages his own name and password, nothing else. */
public class ProfileController implements Controller {
    private final UserRepository users = new UserRepository();

    public boolean allows(String role) { return true; }

    public String view(Request r) {
        User u = r.user();
        return "<form method='post' action='/profile/name' class='panel grid'>" + Html.hidden("csrf", r.csrf())
                + Html.input("Prénom", "firstName", "text", u.firstName(), true)
                + Html.input("Nom", "lastName", "text", u.lastName(), true)
                + "<div class='buttons'><button>Modifier mon nom</button></div></form>"
                + "<form method='post' action='/profile/password' class='panel grid'>" + Html.hidden("csrf", r.csrf())
                + Html.input("Mot de passe actuel", "current", "password", "", true)
                + Html.input("Nouveau mot de passe", "password", "password", "", true)
                + "<div class='buttons'><button>Changer le mot de passe</button></div></form>"
                + "<div class='panel'>Email : " + Html.esc(u.email()) + "</div>";
    }

    public void post(String action, Request r) throws SQLException {
        if (action.equals("name")) {
            users.updateName(r.user().id(), r.text("firstName", "Prénom", 100), r.text("lastName", "Nom", 100));
        } else if (action.equals("password")) {
            if (!users.checkPassword(r.user().id(), r.form().getOrDefault("current", ""))) {
                throw new IllegalArgumentException("Mot de passe actuel incorrect.");
            }
            users.setPassword(r.user().id(), CrudController.password(r, true));
        } else {
            throw new IllegalArgumentException("Action inconnue.");
        }
    }
}
