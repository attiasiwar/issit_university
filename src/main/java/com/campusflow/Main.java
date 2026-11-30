package com.campusflow;

import com.campusflow.controller.*;
import com.campusflow.entity.Option;
import com.campusflow.entity.User;
import com.campusflow.repository.SchemaRepository;
import com.campusflow.repository.StudentRepository;
import com.campusflow.repository.TeacherRepository;
import com.campusflow.repository.UserRepository;
import com.campusflow.web.Html;
import com.campusflow.web.Request;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

/** Starts the web server (the backend) on http://localhost:8080 */
public class Main {
    private static final int PORT = Integer.getInteger("port", 8080);

    private record Session(int userId, String csrf) {}

    private final Map<String, Session> sessions = new ConcurrentHashMap<>();
    private final UserRepository users = new UserRepository();
    private final Map<String, Controller> routes = Map.ofEntries(
            Map.entry("/", new DashboardController()),
            Map.entry("/students", new StudentController()),
            Map.entry("/teachers", new TeacherController()),
            Map.entry("/classes", new ClassController()),
            Map.entry("/courses", new CourseController()),
            Map.entry("/absences", new AbsenceController()),
            Map.entry("/grades", new GradeController()),
            Map.entry("/schedule", new ScheduleController()),
            Map.entry("/my-courses", new MyCoursesController()),
            Map.entry("/users", new UserController()),
            Map.entry("/profile", new ProfileController()));
    private final Map<String, String> titles = Map.ofEntries(
            Map.entry("/", "Tableau de bord"),
            Map.entry("/students", "Étudiants"),
            Map.entry("/teachers", "Enseignants"),
            Map.entry("/classes", "Classes"),
            Map.entry("/courses", "Cours"),
            Map.entry("/absences", "Absences"),
            Map.entry("/grades", "Notes"),
            Map.entry("/schedule", "Emploi du temps"),
            Map.entry("/my-courses", "Mes cours"),
            Map.entry("/users", "Comptes"),
            Map.entry("/profile", "Mon profil"));

    // New codes at each start, shown only in the console. Give them to the right people.
    private final String teacherCode = random().substring(0, 12);
    private final String managerCode = random().substring(0, 12);

    public static void main(String[] args) throws IOException, SQLException {
        new SchemaRepository().createMissingTables();
        // Only this computer can open the site.
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), PORT), 0);
        Main app = new Main();
        server.createContext("/", app::handle);
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
        System.out.println("CampusFlow : http://localhost:" + PORT);
        System.out.println("Code professeur : " + app.teacherCode);
        System.out.println("Code manager    : " + app.managerCode);
    }

    private void handle(HttpExchange x) throws IOException {
        try (x) {
            String path = x.getRequestURI().getPath();
            boolean post = x.getRequestMethod().equals("POST");

            String host = x.getRequestHeaders().getFirst("Host");
            String origin = x.getRequestHeaders().getFirst("Origin");
            if (host == null || !(host.equals("localhost:" + PORT) || host.equals("127.0.0.1:" + PORT))
                    || (post && origin != null && !origin.equals("http://" + host))) {
                send(x, 403, "Accès refusé");
                return;
            }
            if (path.equals("/style.css")) {
                try (InputStream in = Main.class.getResourceAsStream("/style.css")) {
                    x.getResponseHeaders().set("Content-Type", "text/css; charset=utf-8");
                    byte[] css = in.readAllBytes();
                    x.sendResponseHeaders(200, css.length);
                    x.getResponseBody().write(css);
                }
                return;
            }

            Map<String, String> form = post
                    ? parse(new String(x.getRequestBody().readNBytes(20_000), StandardCharsets.UTF_8))
                    : Map.of();

            if (!users.hasAdmin()) {
                setup(x, post, form);
                return;
            }

            String token = cookie(x);
            Session session = token == null ? null : sessions.get(token);
            User user = session == null ? null : users.findById(session.userId()).orElse(null);
            if (user == null) {
                login(x, path, post, form);
                return;
            }
            if (post && !session.csrf().equals(form.get("csrf"))) {
                send(x, 403, "Formulaire expiré, rechargez la page.");
                return;
            }
            if (post && path.equals("/logout")) {
                sessions.remove(token);
                redirect(x, "/");
                return;
            }

            String base = path.equals("/") ? "/" : "/" + path.split("/")[1];
            Controller controller = routes.get(base);
            if (controller == null) {
                send(x, 404, "Page introuvable");
                return;
            }
            if (!controller.allows(user.role())) {
                send(x, 403, "Accès non autorisé");
                return;
            }

            Request request = new Request(user, session.csrf(), parse(x.getRequestURI().getRawQuery()), form);
            String message = "";
            if (post) {
                try {
                    controller.post(path.substring(path.lastIndexOf('/') + 1), request);
                    redirect(x, base + "?ok=1");
                    return;
                } catch (IllegalArgumentException e) {
                    message = Html.message("error", e.getMessage());
                } catch (SQLIntegrityConstraintViolationException e) {
                    message = Html.message("error",
                            "Impossible : valeur déjà utilisée, ou élément lié à d'autres données.");
                }
            } else if (request.query().containsKey("ok")) {
                message = Html.message("success", "Opération réussie.");
            }
            send(x, 200, Html.page(request, base, titles.get(base), message, controller.view(request)));
        } catch (SQLException e) {
            e.printStackTrace();
            send(x, 500, "Erreur de base de données. Vérifiez que MySQL est démarré et Database.java.");
        } catch (RuntimeException e) {
            e.printStackTrace();
            send(x, 500, "Erreur interne.");
        }
    }

    /** First start: create the administrator account. */
    private void setup(HttpExchange x, boolean post, Map<String, String> form) throws IOException, SQLException {
        String error = null;
        if (post) {
            String first = form.getOrDefault("firstName", "").trim();
            String last = form.getOrDefault("lastName", "").trim();
            String email = form.getOrDefault("email", "").trim();
            String password = form.getOrDefault("password", "");
            if (first.isEmpty() || last.isEmpty() || !email.contains("@") || password.length() < 8) {
                error = "Remplissez tous les champs (mot de passe : 8 caractères minimum).";
            } else {
                users.createAdmin(first, last, email, password);
                redirect(x, "/");
                return;
            }
        }
        send(x, 200, Html.authPage("Bienvenue", "Créez le compte administrateur.", Html.message("error", error),
                "<form method='post'>" + Html.input("Prénom", "firstName", "text", "", true)
                        + Html.input("Nom", "lastName", "text", "", true)
                        + Html.input("Email", "email", "email", "", true)
                        + Html.input("Mot de passe", "password", "password", "", true)
                        + "<button>Créer le compte</button></form>"));
    }

    private void login(HttpExchange x, String path, boolean post, Map<String, String> form)
            throws IOException, SQLException {
        if (path.equals("/signup")) {
            signup(x, post, form);
            return;
        }
        String error = null;
        if (post && path.equals("/login")) {
            Optional<User> user = users.login(form.getOrDefault("email", "").trim(),
                    form.getOrDefault("password", ""));
            if (user.isPresent()) {
                String token = random();
                sessions.put(token, new Session(user.get().id(), random()));
                x.getResponseHeaders().add("Set-Cookie", "sid=" + token + "; Path=/; HttpOnly; SameSite=Strict");
                redirect(x, "/");
                return;
            }
            error = "Email ou mot de passe incorrect.";
        }
        String message = error != null ? Html.message("error", error)
                : "registered=1".equals(x.getRequestURI().getRawQuery())
                ? Html.message("success", "Compte créé. Vous pouvez vous connecter.") : "";
        send(x, 200, Html.authPage("Connexion", "Gérez votre établissement.", message,
                "<form method='post' action='/login'>" + Html.input("Email", "email", "email", "", true)
                        + Html.input("Mot de passe", "password", "password", "", true)
                        + "<button>Se connecter</button></form>"
                        + "<p class='switch'>Pas de compte ? <a href='/signup'>S'inscrire</a></p>"));
    }

    private void signup(HttpExchange x, boolean post, Map<String, String> form)
            throws IOException, SQLException {
        String error = null;
        if (post) {
            try {
                register(new Request(null, null, Map.of(), form));
                redirect(x, "/?registered=1");
                return;
            } catch (IllegalArgumentException e) {
                error = e.getMessage();
            } catch (SQLIntegrityConstraintViolationException e) {
                error = "Cet email est déjà utilisé.";
            }
        }
        List<Option> roles = List.of(new Option("STUDENT", "Étudiant"), new Option("TEACHER", "Professeur"),
                new Option("ADMIN", "Manager (admin)"));
        send(x, 200, Html.authPage("Inscription", "Créez votre compte.", Html.message("error", error),
                "<form method='post' action='/signup' class='signup'>"
                        + Html.select("Je suis", "role", roles, form.getOrDefault("role", ""), true)
                        + Html.input("Prénom", "firstName", "text", form.get("firstName"), true)
                        + Html.input("Nom", "lastName", "text", form.get("lastName"), true)
                        + Html.input("Email", "email", "email", form.get("email"), true)
                        + Html.input("Mot de passe (8 caractères minimum)", "password", "password", "", true)
                        + "<div class='only-student'>"
                        + Html.input("Niveau", "level", "number", form.get("level"), false) + "</div>"
                        + "<div class='only-teacher'>"
                        + Html.input("Spécialité", "specialty", "text", form.get("specialty"), false) + "</div>"
                        + "<div class='only-staff'>"
                        + Html.input("Code d'inscription", "code", "password", "", false) + "</div>"
                        + "<button>S'inscrire</button></form>"
                        + "<p class='switch'>Déjà inscrit ? <a href='/'>Se connecter</a></p>"));
    }

    /** The server checks everything again: the browser cannot be trusted. */
    private void register(Request r) throws SQLException {
        String role = r.text("role", "Je suis", 10);
        String first = r.text("firstName", "Prénom", 100);
        String last = r.text("lastName", "Nom", 100);
        String email = r.text("email", "Email", 150);
        String password = r.form().getOrDefault("password", "");
        if (!email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) throw new IllegalArgumentException("Email invalide.");
        if (password.length() < 8) {
            throw new IllegalArgumentException("Le mot de passe doit contenir au moins 8 caractères.");
        }
        String code = r.form().getOrDefault("code", "").trim();
        switch (role) {
            case "STUDENT" -> new StudentRepository().add(first, last, email, password, r.level());
            case "TEACHER" -> {
                if (!code.equals(teacherCode)) throw new IllegalArgumentException("Code professeur incorrect.");
                new TeacherRepository().add(first, last, email, password, r.text("specialty", "Spécialité", 100));
            }
            case "ADMIN" -> {
                if (!code.equals(managerCode)) throw new IllegalArgumentException("Code manager incorrect.");
                users.createAdmin(first, last, email, password);
            }
            default -> throw new IllegalArgumentException("Rôle inconnu.");
        }
    }

    private static String random() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String cookie(HttpExchange x) {
        String header = x.getRequestHeaders().getFirst("Cookie");
        if (header == null) return null;
        for (String part : header.split(";")) {
            String[] kv = part.trim().split("=", 2);
            if (kv.length == 2 && kv[0].equals("sid")) return kv[1];
        }
        return null;
    }

    private static Map<String, String> parse(String data) {
        Map<String, String> map = new HashMap<>();
        if (data == null || data.isEmpty()) return map;
        for (String pair : data.split("&")) {
            String[] kv = pair.split("=", 2);
            map.put(URLDecoder.decode(kv[0], StandardCharsets.UTF_8),
                    kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "");
        }
        return map;
    }

    private static void redirect(HttpExchange x, String url) throws IOException {
        x.getResponseHeaders().set("Location", url);
        x.sendResponseHeaders(303, -1);
    }

    private static void send(HttpExchange x, int status, String html) throws IOException {
        byte[] body = html.getBytes(StandardCharsets.UTF_8);
        x.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        x.sendResponseHeaders(status, body.length);
        x.getResponseBody().write(body);
    }
}
