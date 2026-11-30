package com.campusflow.web;

import com.campusflow.entity.Option;

import java.util.List;

/** Builds the HTML pages (the frontend). Every value from the database is escaped. */
public final class Html {
    private Html() {}

    public static String esc(Object value) {
        if (value == null) return "";
        return value.toString().replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    public static String hidden(String name, Object value) {
        return "<input type='hidden' name='" + name + "' value='" + esc(value) + "'>";
    }

    public static String input(String label, String name, String type, Object value, boolean required) {
        return "<label><span>" + label + "</span><input type='" + type + "' name='" + name + "' value='"
                + esc(value) + "'" + (required ? " required" : "") + "></label>";
    }

    public static String select(String label, String name, List<Option> options, Object selected, boolean required) {
        StringBuilder s = new StringBuilder("<label><span>" + label + "</span><select name='" + name + "'"
                + (required ? " required" : "") + "><option value=''>— choisir —</option>");
        for (Option o : options) {
            s.append("<option value='").append(esc(o.value())).append("'")
             .append(o.value().equals(String.valueOf(selected)) ? " selected" : "")
             .append(">").append(esc(o.label())).append("</option>");
        }
        return s.append("</select></label>").toString();
    }

    /** A form with one button, used for delete, justify and logout. */
    public static String action(String url, String csrf, String extra, String label, String style) {
        return "<form method='post' action='" + url + "' class='inline'"
                + (style.equals("danger") ? " onsubmit=\"return confirm('Confirmer la suppression ?')\"" : "")
                + ">" + hidden("csrf", csrf) + extra + "<button class='small " + style + "'>" + label + "</button></form>";
    }

    public static String table(List<String> headers, List<List<String>> rows) {
        if (rows.isEmpty()) return "<div class='panel empty'>Aucun enregistrement pour le moment.</div>";
        StringBuilder s = new StringBuilder("<div class='panel scroll'><table><thead><tr>");
        headers.forEach(h -> s.append("<th>").append(h).append("</th>"));
        s.append("</tr></thead><tbody>");
        for (List<String> row : rows) {
            s.append("<tr>");
            row.forEach(cell -> s.append("<td>").append(cell).append("</td>"));
            s.append("</tr>");
        }
        return s.append("</tbody></table></div>").toString();
    }

    private static String head(String title) {
        return "<!doctype html><html lang='fr'><head><meta charset='utf-8'>"
                + "<meta name='viewport' content='width=device-width, initial-scale=1'><title>" + esc(title)
                + " · CampusFlow</title><link rel='stylesheet' href='/style.css'></head>";
    }

    public static String page(Request r, String path, String title, String message, String body) {
        String role = r.user().role();
        StringBuilder nav = new StringBuilder("<aside><div class='logo'>◆ CampusFlow</div><nav>");
        link(nav, path, "/", "Tableau de bord");
        if (role.equals("ADMIN")) {
            link(nav, path, "/students", "Étudiants");
            link(nav, path, "/teachers", "Enseignants");
            link(nav, path, "/classes", "Classes");
            link(nav, path, "/courses", "Cours");
        } else {
            link(nav, path, "/my-courses", "Mes cours");
        }
        link(nav, path, "/schedule", "Emploi du temps");
        link(nav, path, "/grades", "Notes");
        link(nav, path, "/absences", "Absences");
        if (role.equals("ADMIN")) link(nav, path, "/users", "Comptes");
        link(nav, path, "/profile", "Mon profil");
        nav.append("</nav><div class='me'><b>").append(esc(r.user().firstName() + " " + r.user().lastName()))
           .append("</b><small>").append(esc(role)).append("</small>")
           .append(action("/logout", r.csrf(), "", "Déconnexion", "ghost")).append("</div></aside>");
        return head(title) + "<body class='app'>" + nav + "<main><h1>" + esc(title) + "</h1>" + message + body
                + "</main></body></html>";
    }

    private static void link(StringBuilder nav, String current, String url, String label) {
        nav.append("<a href='").append(url).append("'").append(url.equals(current) ? " class='active'" : "")
           .append(">").append(label).append("</a>");
    }

    public static String authPage(String title, String subtitle, String message, String form) {
        return head(title) + "<body class='auth'><div class='box'><div class='logo'> issit university</div><h1>"
                + title + "</h1><p>" + subtitle + "</p>" + message + form + "</div></body></html>";
    }

    public static String message(String type, String text) {
        return text == null ? "" : "<p class='msg " + type + "'>" + esc(text) + "</p>";
    }
}
