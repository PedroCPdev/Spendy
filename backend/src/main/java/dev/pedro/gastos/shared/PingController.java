package dev.pedro.gastos.shared;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Alvo do keepalive: acorda o Render sem consultar o banco, para não acordar o Neon (AD-002). */
@RestController
class PingController {

    @GetMapping("/api/ping")
    Map<String, String> ping() {
        return Map.of("status", "ok");
    }
}
