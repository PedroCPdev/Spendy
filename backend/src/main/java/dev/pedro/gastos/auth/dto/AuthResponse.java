package dev.pedro.gastos.auth.dto;

import dev.pedro.gastos.users.UserResponse;

public record AuthResponse(String token, UserResponse user) {}
