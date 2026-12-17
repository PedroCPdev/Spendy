package dev.pedro.gastos.users;

import java.math.BigDecimal;
import java.util.UUID;

public record UserResponse(UUID id, String name, String email, BigDecimal salary) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getSalary());
    }
}
