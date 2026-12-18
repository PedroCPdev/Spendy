package dev.pedro.gastos.auth;

import jakarta.servlet.http.HttpServletRequest;

/** IP do cliente atrás do proxy do Render. */
final class ClientIp {

    private ClientIp() {}

    /**
     * Usa o último valor do X-Forwarded-For: o proxy do Render acrescenta o IP que se conectou a ele. Os valores
     * anteriores vêm do cliente e podem ser forjados para escapar do limite de tentativas.
     */
    static String of(HttpServletRequest request) {
        var forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded == null || forwarded.isBlank()) {
            return request.getRemoteAddr();
        }
        var parts = forwarded.split(",");
        return parts[parts.length - 1].trim();
    }
}
