package com.zly.user;

import jakarta.validation.constraints.*;
import java.time.Instant;

public final class UserDtos {
    private UserDtos() {}
    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}
    public record LoginResponse(String token, View user) {}
    public record CreateSellerRequest(@NotBlank @Size(max = 120) String name, @NotBlank @Email @Size(max = 180) String email,
            @NotBlank @Size(min = 10, max = 72) String password, String role) {}
    public record UpdateSellerRequest(@NotBlank @Size(max = 120) String name, @NotBlank @Email @Size(max = 180) String email,
            @Size(max = 72) String password, String role) {}
    public record EnabledRequest(@NotNull Boolean enabled) {}
    public record View(Long id, String name, String email, String role, boolean enabled, Instant createdAt) {
        public static View from(UserAccount u) { return new View(u.getId(), u.getName(), u.getEmail(), u.getRole(), u.isEnabled(), u.getCreatedAt()); }
    }
}
