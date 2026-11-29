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
}
