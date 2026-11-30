package com.campusflow.controller;

import com.campusflow.entity.*;
import com.campusflow.repository.*;
import com.campusflow.web.Html;
import com.campusflow.web.Request;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;

public class DashboardController implements Controller {
    private static final int LIMIT = 5;
    private final UserRepository users = new UserRepository();
    private final AbsenceRepository absences = new AbsenceRepository();

    public boolean allows(String role) { return true; }

    public String view(Request r) throws SQLException {
        if (!r.user().role().equals("ADMIN")) {
            StringBuilder mine = new StringBuilder("<div class='cards'>");
            card(mine, "Mes cours", new Access().courses(r).size());
            return mine + "</div><div class='panel' style='margin-top:20px'><h2>Bienvenue "
                    + Html.esc(r.user().firstName()) + "</h2><p>Utilisez le menu pour voir vos cours, "
                    + "votre emploi du temps, les notes et les absences.</p></div>";
        }
        StringBuilder html = new StringBuilder("<div class='cards'>");
        card(html, "Étudiants", users.count("students"));
        card(html, "Enseignants", users.count("teachers"));
        card(html, "Classes", users.count("classes"));
        card(html, "Cours", users.count("courses"));
        card(html, "Absences", users.count("absences"));
        html.append("</div><h2>Alertes (plus de ").append(LIMIT).append(" absences non justifiées)</h2>");
        List<List<String>> rows = absences.alerts(LIMIT).stream()
                .map(o -> List.of(Html.esc(o.label()), "<span class='badge red'>" + Html.esc(o.value()) + "</span>"))
                .toList();
        return html + Html.table(List.of("Étudiant", "Absences"), rows);
    }

    private void card(StringBuilder html, String label, int value) {
        html.append("<div class='card'><span>").append(label).append("</span><b>").append(value).append("</b></div>");
    }

    public void post(String action, Request r) {
        throw new IllegalArgumentException("Action inconnue.");
    }
}
