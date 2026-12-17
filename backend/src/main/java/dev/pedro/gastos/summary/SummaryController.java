package dev.pedro.gastos.summary;

import dev.pedro.gastos.shared.CurrentUser;
import java.time.YearMonth;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SummaryController {

    private final SummaryService service;

    SummaryController(SummaryService service) {
        this.service = service;
    }

    @GetMapping("/api/summary")
    MonthlySummary summary(@AuthenticationPrincipal Jwt jwt, @RequestParam YearMonth month) {
        return service.monthly(CurrentUser.id(jwt), month);
    }
}
