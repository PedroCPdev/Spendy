package dev.pedro.gastos.users;

import dev.pedro.gastos.shared.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me")
class MeController {

    private final UserService service;

    MeController(UserService service) {
        this.service = service;
    }

    @GetMapping
    UserResponse me(@AuthenticationPrincipal Jwt jwt) {
        return UserResponse.from(service.get(CurrentUser.id(jwt)));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(@AuthenticationPrincipal Jwt jwt) {
        service.revokeTokens(CurrentUser.id(jwt));
    }

    @PutMapping("/salary")
    UserResponse updateSalary(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody SalaryRequest request) {
        return UserResponse.from(service.updateSalary(CurrentUser.id(jwt), request.salary()));
    }
}
