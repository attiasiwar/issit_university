package com.campusflow.controller;

import com.campusflow.entity.*;
import com.campusflow.repository.*;
import com.campusflow.web.Html;
import com.campusflow.web.Request;

import java.sql.SQLException;
import java.time.LocalTime;
import java.util.*;

/** Admin and teacher: enter marks. Student: reads his own marks. */
public class GradeController implements Controller {
    private final GradeRepository grades = new GradeRepository();
    private final Access access = new Access();

    public boolean allows(String role) { return true; }

    private List<Grade> visible(Request r) throws SQLException {
        if (r.user().role().equals("STUDENT")) {
            int me = access.studentId(r);
            return grades.findAll().stream().filter(g -> g.studentId() == me).toList();
        }
        Set<Integer> mine = new HashSet<>();
        access.courses(r).forEach(c -> mine.add(c.id()));
        return grades.findAll().stream().filter(g -> mine.contains(g.courseId())).toList();
    }

    public String view(Request r) throws SQLException {
        boolean student = r.user().role().equals("STUDENT");
        StringBuilder html = new StringBuilder();
        List<Grade> list = visible(r);
        if (student) {
            list.stream().mapToDouble(Grade::score).average().ifPresent(a -> html.append("<div class='cards'>"
                    + "<div class='card'><span>Moyenne simple de mes notes</span><b>")
                    .append(String.format("%.2f", a)).append("</b></div></div><br>"));
        } else {
            html.append("<form method='post' action='/grades/save' class='panel grid'>")
                .append(Html.hidden("csrf", r.csrf()))
                .append(Html.select("Cours et étudiant", "pair", access.pairs(r), "", true))
                .append(Html.select("Type", "type", List.of(new Option("DS", "DS"), new Option("TP", "TP"),
                        new Option("EXAMEN", "Examen")), "", true))
                .append(Html.input("Note /20", "score", "text", "", true))
                .append("<div class='buttons'><button>Enregistrer la note</button></div></form>");
        }
        List<List<String>> rows = new ArrayList<>();
        for (Grade g : list) {
            List<String> row = new ArrayList<>(List.of(Html.esc(g.studentName()), Html.esc(g.courseName()),
                    Html.esc(g.type()), "<span class='badge " + (g.score() < 10 ? "red" : "green") + "'>"
                    + g.score() + "</span>"));
            if (!student) row.add(Html.action("/grades/delete", r.csrf(), Html.hidden("id", g.id()),
                    "Supprimer", "danger"));
            rows.add(row);
        }
        List<String> headers = new ArrayList<>(List.of("Étudiant", "Cours", "Type", "Note"));
        if (!student) headers.add("Actions");
        return html + Html.table(headers, rows);
    }

    public void post(String action, Request r) throws SQLException {
        if (r.user().role().equals("STUDENT")) throw new IllegalArgumentException("Action non autorisée.");
        if (action.equals("save")) {
            int[] ids = access.pair(r);
            String type = r.text("type", "Type", 10);
            if (!List.of("DS", "TP", "EXAMEN").contains(type)) throw new IllegalArgumentException("Type invalide.");
            double score;
            try {
                score = Double.parseDouble(r.text("score", "Note", 5).replace(',', '.'));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Note invalide.");
            }
            if (!(score >= 0 && score <= 20)) throw new IllegalArgumentException("La note doit être entre 0 et 20.");
            grades.save(ids[0], ids[1], type, score);
        } else if (action.equals("delete")) {
            int id = r.number("id", "id");
            if (visible(r).stream().noneMatch(g -> g.id() == id)) {
                throw new IllegalArgumentException("Action non autorisée.");
            }
            grades.delete(id);
        } else {
            throw new IllegalArgumentException("Action inconnue.");
        }
    }
}
