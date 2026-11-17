package com.fixflow.fixflow.util;

import java.util.Locale;

public final class Normalizador {

    private Normalizador() {
    }

    public static String texto(String valor) {
        if (valor == null) {
            return null;
        }
        String t = valor.trim();
        return t.isEmpty() ? null : t;
    }

    public static String digitos(String valor) {
        return valor == null ? null : valor.replaceAll("\\D", "");
    }

    public static String email(String valor) {
        String t = texto(valor);
        return t == null ? null : t.toLowerCase(Locale.ROOT);
    }

    public static String maiusculas(String valor) {
        String t = texto(valor);
        return t == null ? null : t.toUpperCase(Locale.ROOT);
    }
}