package dev.pedro.gastos.savings;

import dev.pedro.gastos.shared.CurrentUser;
import jakarta.validation.Valid;
import java.util.Arrays;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/savings")
class SavingsController {

    private final SavingsService service;

    SavingsController(SavingsService service) {
        this.service = service;
    }

    @GetMapping
    SavingsResponse get(@AuthenticationPrincipal Jwt jwt) {
        return SavingsResponse.from(service.get(CurrentUser.id(jwt)));
    }

    @PutMapping
    SavingsResponse update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody SavingsRequest request) {
        return SavingsResponse.from(service.update(CurrentUser.id(jwt), request));
    }

    @GetMapping("/options")
    List<SavingsOptionResponse> options() {
        return Arrays.stream(SavingsOption.values())
                .map(SavingsOptionResponse::from)
                .toList();
    }
}
