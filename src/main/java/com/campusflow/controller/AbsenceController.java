package com.campusflow.controller;

import com.campusflow.entity.*;
import com.campusflow.repository.*;
import com.campusflow.web.Html;
import com.campusflow.web.Request;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;

/** Admin: everything. Teacher: records absences for his courses. Student: explains his absences. */
public class AbsenceController implements Controller {
    private final AbsenceRepository absences = new AbsenceRepository();
    private final StudentRepository students = new StudentRepository();
    private final TeacherRepository teachers = new TeacherRepository();

    private final Access access = new Access();

    public boolean allows(String role) { return true; }

    private int teacherId(Request r) throws SQLException {
        return teachers.idOfUser(r.user().id()).orElse(-1);
    }

    private int studentId(Request r) throws SQLException {
        return students.idOfUser(r.user().id()).orElse(-1);
    }

    public String view(Request r) throws SQLException {
        String role = r.user().role();
        StringBuilder html = new StringBuilder();
        if (!role.equals("STUDENT")) {
            html.append("<form method='post' action='/absences/save' class='panel grid'>")
                .append(Html.hidden("csrf", r.csrf()))
                .append(Html.select("Cours et étudiant", "pair", access.pairs(r), "", true))
                .append(Html.input("Date", "date", "date", LocalDate.now(), true))
                .append("<div class='buttons'><button>Marquer absent</button></div></form>");
        }

        List<Absence> list = switch (role) {
            case "ADMIN" -> absences.findAll();
            case "TEACHER" -> absences.findByTeacher(teacherId(r));
            default -> absences.findByStudent(studentId(r));
        };

        List<List<String>> rows = new ArrayList<>();
        for (Absence a : list) {
            String id = Html.hidden("id", a.id());
            String actions = "";
            if (role.equals("ADMIN")) {
                actions = Html.action("/absences/justify", r.csrf(), id, "Justifier", "ok")
                        + Html.action("/absences/reject", r.csrf(), id, "Rejeter", "ghost-dark")
                        + Html.action("/absences/delete", r.csrf(), id, "Supprimer", "danger");
            } else if (role.equals("TEACHER") && a.status().equals("PENDING")) {
                actions = Html.action("/absences/cancel", r.csrf(), id, "Annuler", "danger");
            } else if (role.equals("STUDENT") && !a.status().equals("JUSTIFIED")) {
                actions = "<form method='post' action='/absences/reason' class='inline'>"
                        + Html.hidden("csrf", r.csrf()) + id
                        + "<input name='reason' placeholder='Motif' required maxlength='500'>"
                        + "<button class='small'>Envoyer</button></form>";
            }
            String status = switch (a.status()) {
                case "JUSTIFIED" -> "<span class='badge green'>Justifiée</span>";
                case "REJECTED" -> "<span class='badge red'>Rejetée</span>";
                default -> "<span class='badge orange'>En attente</span>";
            };
            rows.add(List.of(Html.esc(a.studentName()), Html.esc(a.courseName()), Html.esc(a.date()),
                    status, Html.esc(a.reason()), "<div class='actions'>" + actions + "</div>"));
        }
        return html + Html.table(List.of("Étudiant", "Cours", "Date", "Statut", "Motif", "Actions"), rows);
    }

    public void post(String action, Request r) throws SQLException {
        String role = r.user().role();
        if (action.equals("save") && !role.equals("STUDENT")) {
            int[] ids = access.pair(r);
            LocalDate date;
            try {
                date = LocalDate.parse(r.text("date", "Date", 10));
            } catch (java.time.format.DateTimeParseException e) {
                throw new IllegalArgumentException("Date invalide.");
            }
            absences.add(ids[0], ids[1], date);
        } else if (action.equals("cancel") && role.equals("TEACHER")) {
            int id = r.number("id", "id");
            if (absences.findByTeacher(teacherId(r)).stream()
                    .noneMatch(a -> a.id() == id && a.status().equals("PENDING"))) {
                throw new IllegalArgumentException("Action non autorisée.");
            }
            absences.delete(id);
        } else if (action.equals("reason") && role.equals("STUDENT")) {
            absences.setReason(r.number("id", "id"), studentId(r), r.text("reason", "Motif", 500));
        } else if (role.equals("ADMIN") && action.equals("justify")) {
            absences.setStatus(r.number("id", "id"), "JUSTIFIED");
        } else if (role.equals("ADMIN") && action.equals("reject")) {
            absences.setStatus(r.number("id", "id"), "REJECTED");
        } else if (role.equals("ADMIN") && action.equals("delete")) {
            absences.delete(r.number("id", "id"));
        } else {
            throw new IllegalArgumentException("Action non autorisée.");
        }
    }
}
