package com.app.financeiro.shared.api;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;

import java.io.IOException;

/** Escrita minimalista do envelope de erro em filtros (sem depender de versão do Jackson). */
public final class JsonResponses {

    private JsonResponses() {
    }

    public static void writeError(
        HttpServletResponse response,
        int status,
        String code,
        String message
    ) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(
            "{\"success\":false,\"error\":{\"code\":\"" + escape(code)
                + "\",\"message\":\"" + escape(message) + "\"}}"
        );
    }

    private static String escape(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "");
    }
}
