package com.zly.security;

import com.zly.user.*;
import jakarta.validation.Valid;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthenticationManager authenticationManager;
    private final JwtService jwt;
    public AuthController(AuthenticationManager authenticationManager, JwtService jwt) { this.authenticationManager = authenticationManager; this.jwt = jwt; }
    @PostMapping("/login") public UserDtos.LoginResponse login(@Valid @RequestBody UserDtos.LoginRequest request) {
        var auth = authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(request.email().trim().toLowerCase(), request.password()));
        UserAccount user = (UserAccount) auth.getPrincipal();
        return new UserDtos.LoginResponse(jwt.issue(user), UserDtos.View.from(user));
    }
    @GetMapping("/me") public UserDtos.View me(@AuthenticationPrincipal UserAccount user) { return UserDtos.View.from(user); }
}
