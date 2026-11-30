package com.zly.user;

import com.zly.common.ApiException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasRole('ADMIN')")
public class UserController {
    private final UserRepository users; private final PasswordEncoder encoder;
    public UserController(UserRepository users, PasswordEncoder encoder) { this.users = users; this.encoder = encoder; }
    @GetMapping public List<UserDtos.View> list() { return users.findAll().stream().filter(user -> "SELLER".equals(user.getRole())).map(UserDtos.View::from).toList(); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public UserDtos.View createSeller(@Valid @RequestBody UserDtos.CreateSellerRequest request) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) throw new ApiException(HttpStatus.CONFLICT, "EMAIL_EXISTS", "Ya existe una cuenta con ese correo.");
        UserAccount user = new UserAccount(); user.setName(request.name().trim()); user.setEmail(email); user.setPasswordHash(encoder.encode(request.password())); user.setRole("SELLER"); user.setEnabled(true);
        return UserDtos.View.from(users.save(user));
    }
    @PutMapping("/{id}") public UserDtos.View updateSeller(@PathVariable Long id, @Valid @RequestBody UserDtos.UpdateSellerRequest request) {
        UserAccount user = findSeller(id); String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCaseAndIdNot(email, id)) throw new ApiException(HttpStatus.CONFLICT, "EMAIL_EXISTS", "Ya existe una cuenta con ese correo.");
        boolean credentialsChanged = !user.getEmail().equalsIgnoreCase(email);
        user.setName(request.name().trim()); user.setEmail(email);
        if (request.password() != null && !request.password().isBlank()) {
            if (request.password().length() < 10) throw new ApiException(HttpStatus.BAD_REQUEST, "PASSWORD_TOO_SHORT", "La nueva contraseña debe tener al menos 10 caracteres.");
            user.setPasswordHash(encoder.encode(request.password())); credentialsChanged = true;
        }
        if (credentialsChanged) user.setTokenVersion(user.getTokenVersion() + 1);
        return UserDtos.View.from(users.save(user));
    }
    @PatchMapping("/{id}/enabled") public UserDtos.View setEnabled(@PathVariable Long id, @Valid @RequestBody UserDtos.EnabledRequest request) {
        UserAccount user = findSeller(id);
        if (user.isEnabled() != request.enabled()) { user.setEnabled(request.enabled()); user.setTokenVersion(user.getTokenVersion() + 1); }
        return UserDtos.View.from(users.save(user));
    }
    private UserAccount findSeller(Long id) {
        UserAccount user = users.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SELLER_NOT_FOUND", "No se encontró el vendedor."));
        if (!"SELLER".equals(user.getRole())) throw new ApiException(HttpStatus.NOT_FOUND, "SELLER_NOT_FOUND", "No se encontró el vendedor.");
        return user;
    }
}
