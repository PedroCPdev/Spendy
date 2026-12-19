package dev.pedro.gastos.savings;

import dev.pedro.gastos.shared.CurrentUser;
import jakarta.validation.Valid;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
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
        var userId = CurrentUser.id(jwt);
        return SavingsResponse.from(service.get(userId), service.movements(userId));
    }

    @PutMapping
    SavingsResponse update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody SavingsRequest request) {
        var userId = CurrentUser.id(jwt);
        return SavingsResponse.from(service.update(userId, request), service.movements(userId));
    }

    @PostMapping("/movements")
    @ResponseStatus(HttpStatus.CREATED)
    MovementResponse addMovement(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody MovementRequest request) {
        return MovementResponse.from(service.addMovement(CurrentUser.id(jwt), request));
    }

    @DeleteMapping("/movements/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteMovement(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        service.deleteMovement(CurrentUser.id(jwt), id);
    }

    @GetMapping("/options")
    List<SavingsOptionResponse> options() {
        return Arrays.stream(SavingsOption.values())
                .map(SavingsOptionResponse::from)
                .toList();
    }
}
