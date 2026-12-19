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

    @GetMapping("/boxes")
    List<BoxResponse> list(@AuthenticationPrincipal Jwt jwt) {
        var userId = CurrentUser.id(jwt);
        var movements = service.movementsByBox(userId);
        return service.boxes(userId).stream()
                .map(b -> BoxResponse.from(b, movements.getOrDefault(b.getId(), List.of())))
                .toList();
    }

    @PostMapping("/boxes")
    @ResponseStatus(HttpStatus.CREATED)
    BoxResponse create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody BoxRequest request) {
        return BoxResponse.from(service.create(CurrentUser.id(jwt), request), List.of());
    }

    @PutMapping("/boxes/{id}")
    BoxResponse update(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody BoxRequest request) {
        var userId = CurrentUser.id(jwt);
        var box = service.update(userId, id, request);
        return BoxResponse.from(box, service.movementsByBox(userId).getOrDefault(id, List.of()));
    }

    @DeleteMapping("/boxes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        service.delete(CurrentUser.id(jwt), id);
    }

    @PostMapping("/boxes/{id}/movements")
    @ResponseStatus(HttpStatus.CREATED)
    MovementResponse addMovement(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody MovementRequest request) {
        return MovementResponse.from(service.addMovement(CurrentUser.id(jwt), id, request));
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
