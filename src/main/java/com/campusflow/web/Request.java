package com.campusflow.web;

import com.campusflow.entity.User;

import java.util.Map;

/** What a controller needs to know about the current request. */
public record Request(User user, String csrf, Map<String, String> query, Map<String, String> form) {

    public String text(String name, String label, int max) {
        String value = form.getOrDefault(name, "").trim();
        if (value.isEmpty()) throw new IllegalArgumentException("Champ obligatoire : " + label);
        if (value.length() > max) throw new IllegalArgumentException("Texte trop long : " + label);
        return value;
    }

    public int number(String name, String label) {
        try {
            return Integer.parseInt(text(name, label, 9));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Nombre invalide : " + label);
        }
    }

    public Integer optionalId(String name) {
        String value = form.getOrDefault(name, "");
        return value.isEmpty() ? null : number(name, name);
    }

    public int level() {
        int level = number("level", "Niveau");
        if (level < 1 || level > 10) throw new IllegalArgumentException("Le niveau doit être entre 1 et 10.");
        return level;
    }
}
