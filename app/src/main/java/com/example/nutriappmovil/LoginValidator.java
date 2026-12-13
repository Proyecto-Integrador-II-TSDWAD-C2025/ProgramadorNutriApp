package com.example.nutriappmovil;

import java.util.regex.Pattern;

public class LoginValidator {

    // Formato estándar: texto@dominio.ext (ej. usuario@nutriapp.com.ar)
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9+_.-]+@(?:[A-Za-z0-9-]+\\.)+[A-Za-z]{2,}$"
    );

    // Mínimo 8 caracteres, al menos una letra, al menos un número y sin espacios
    private static final Pattern PASSWORD_PATTERN = Pattern.compile(
            "^(?=.*[A-Za-z])(?=.*\\d)\\S{8,}$"
    );

    // Solo letras (con tildes/ñ) y espacios simples entre palabras, mínimo 2 caracteres
    private static final Pattern NAME_PATTERN = Pattern.compile(
            "^(?=.{2,50}$)[\\p{L}]+(?:[ '\\-][\\p{L}]+)*$"
    );

    public static boolean isEmailValid(String email) {
        if (email == null) return false;
        String trimmed = email.trim();
        return !trimmed.isEmpty() && EMAIL_PATTERN.matcher(trimmed).matches();
    }

    public static boolean isPasswordValid(String password) {
        if (password == null) return false;
        return PASSWORD_PATTERN.matcher(password).matches();
    }

    public static boolean isNameValid(String name) {
        if (name == null) return false;
        String trimmed = name.trim();
        return !trimmed.isEmpty() && NAME_PATTERN.matcher(trimmed).matches();
    }

    public static boolean doPasswordsMatch(String password, String confirmPassword) {
        if (password == null || confirmPassword == null) return false;
        return !password.isEmpty() && password.equals(confirmPassword);
    }
}