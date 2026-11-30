package com.campusflow.controller;

import com.campusflow.entity.*;
import com.campusflow.repository.*;
import com.campusflow.web.Html;
import com.campusflow.web.Request;

import java.sql.SQLException;
import java.time.LocalTime;
import java.util.*;

/** Admin: builds the timetable. Teacher and student: read their own. */
public class ScheduleController implements Controller {
    private static final String[] DAYS = {"Lundi", "Mardi", "Mercredi", "Jeudi", "Vendredi", "Samedi"};
    private final TimetableRepository timetable = new TimetableRepository();
    private final Access access = new Access();

    public boolean allows(String role) { return true; }

    public String view(Request r) throws SQLException {
        boolean admin = r.user().role().equals("ADMIN");
        StringBuilder html = new StringBuilder();
        if (admin) {
            List<Option> courses = access.courses(r).stream()
                    .map(c -> new Option(String.valueOf(c.id()), c.name())).toList();
            List<Option> days = new ArrayList<>();
            for (int i = 0; i < DAYS.length; i++) days.add(new Option(String.valueOf(i + 1), DAYS[i]));
            html.append("<form method='post' action='/schedule/save' class='panel grid'>")
                .append(Html.hidden("csrf", r.csrf()))
                .append(Html.select("Cours", "courseId", courses, "", true))
                .append(Html.select("Jour", "day", days, "", true))
                .append(Html.input("Début", "start", "time", "", true))
                .append(Html.input("Fin", "end", "time", "", true))
                .append(Html.input("Salle", "room", "text", "", true))
                .append("<div class='buttons'><button>Ajouter la séance</button></div></form>");
        }
        Set<Integer> mine = new HashSet<>();
        access.courses(r).forEach(c -> mine.add(c.id()));
        List<List<String>> rows = new ArrayList<>();
        for (Lesson l : timetable.findAll()) {
            if (!mine.contains(l.courseId())) continue;
            List<String> row = new ArrayList<>(List.of(DAYS[l.day() - 1], l.start() + " – " + l.end(),
                    Html.esc(l.courseName()), Html.esc(l.className()), Html.esc(l.teacherName()), Html.esc(l.room())));
            if (admin) row.add(Html.action("/schedule/delete", r.csrf(), Html.hidden("id", l.id()),
                    "Supprimer", "danger"));
            rows.add(row);
        }
        List<String> headers = new ArrayList<>(List.of("Jour", "Heure", "Cours", "Classe", "Enseignant", "Salle"));
        if (admin) headers.add("Actions");
        return html + Html.table(headers, rows);
    }

    public void post(String action, Request r) throws SQLException {
        if (!r.user().role().equals("ADMIN")) throw new IllegalArgumentException("Action non autorisée.");
        if (action.equals("delete")) {
            timetable.delete(r.number("id", "id"));
            return;
        }
        int courseId = r.number("courseId", "Cours");
        int day = r.number("day", "Jour");
        String room = r.text("room", "Salle", 50);
        LocalTime start, end;
        try {
            start = LocalTime.parse(r.text("start", "Début", 8));
            end = LocalTime.parse(r.text("end", "Fin", 8));
        } catch (java.time.format.DateTimeParseException e) {
            throw new IllegalArgumentException("Heure invalide.");
        }
        if (day < 1 || day > 6 || !start.isBefore(end)) throw new IllegalArgumentException("Jour ou heures invalides.");

        List<Course> courses = access.courses(r);
        Course course = courses.stream().filter(c -> c.id() == courseId).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Cours inconnu."));
        for (Lesson l : timetable.findAll()) {
            if (l.day() != day || !start.isBefore(LocalTime.parse(l.end()))
                    || !LocalTime.parse(l.start()).isBefore(end)) continue;
            Course other = courses.stream().filter(c -> c.id() == l.courseId()).findFirst().orElseThrow();
            if (l.room().equalsIgnoreCase(room)) throw new IllegalArgumentException("Salle déjà occupée.");
            if (course.teacherId() != null && course.teacherId().equals(other.teacherId())) {
                throw new IllegalArgumentException("Enseignant déjà occupé.");
            }
            if (course.classId() != null && course.classId().equals(other.classId())) {
                throw new IllegalArgumentException("Cette classe a déjà un cours à cette heure.");
            }
        }
        timetable.add(courseId, day, start.toString(), end.toString(), room);
    }
}
