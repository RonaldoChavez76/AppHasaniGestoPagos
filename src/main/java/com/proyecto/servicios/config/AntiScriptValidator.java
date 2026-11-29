package com.proyecto.servicios.config;

import java.util.List;
import java.util.regex.Pattern;

public final class AntiScriptValidator {

    private static final List<Pattern> PATRONES_MALICIOSOS = List.of(
            Pattern.compile("<\\s*/?\\s*(script|iframe|object|embed|svg|img|style|link|meta|form|input|body|html|head|base|applet)\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("<\\s*/?\\s*[a-zA-Z][^>]*>"),
            Pattern.compile("(javascript|vbscript)\\s*:", Pattern.CASE_INSENSITIVE),
            Pattern.compile("data\\s*:\\s*text/html", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bon[a-z]{2,20}\\s*=", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\b(eval|settimeout|setinterval|alert|prompt|confirm)\\s*\\(", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bdocument\\s*\\.\\s*(cookie|write|domain|location)\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bwindow\\s*\\.\\s*location\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\$\\{[^}]*\\}"),
            Pattern.compile("(--|/\\*|\\*/)"),
            Pattern.compile("\\bunion\\s+(all\\s+)?select\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\b(drop|alter|truncate|delete)\\s+(table|database|from)\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("'\\s*(or|and)\\s*['\\d]+\\s*=\\s*['\\d]+", Pattern.CASE_INSENSITIVE)
    );

    private AntiScriptValidator() {
    }

    public static boolean contieneScriptMalicioso(String texto) {
        if (texto == null || texto.isEmpty()) {
            return false;
        }
        for (Pattern patron : PATRONES_MALICIOSOS) {
            if (patron.matcher(texto).find()) {
                return true;
            }
        }
        return false;
    }
}
