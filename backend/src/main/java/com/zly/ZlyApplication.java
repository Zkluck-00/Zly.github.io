package com.zly;

import com.zly.user.UserAccount;
import com.zly.user.UserRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

@SpringBootApplication
public class ZlyApplication {
    public static void main(String[] args) { SpringApplication.run(ZlyApplication.class, args); }

    @Bean
    ApplicationRunner createInitialAdmin(UserRepository users, PasswordEncoder encoder, Environment env) {
        return args -> createAdminIfConfigured(users, encoder, env);
    }

    @Transactional
    void createAdminIfConfigured(UserRepository users, PasswordEncoder encoder, Environment env) {
        String email = env.getProperty("ADMIN_INITIAL_EMAIL", "").trim().toLowerCase();
        String password = env.getProperty("ADMIN_INITIAL_PASSWORD", "");
        if (email.isBlank() || password.isBlank()) {
            System.out.println("Zly: define ADMIN_INITIAL_EMAIL y ADMIN_INITIAL_PASSWORD para crear el primer administrador.");
            return;
        }
        if (password.length() < 10 || password.length() > 72) throw new IllegalStateException("ADMIN_INITIAL_PASSWORD debe tener de 10 a 72 caracteres.");
        if (users.existsByEmailIgnoreCase(email)) return;
        UserAccount admin = new UserAccount();
        admin.setName(env.getProperty("ADMIN_INITIAL_NAME", "Administrador"));
        admin.setEmail(email);
        admin.setPasswordHash(encoder.encode(password));
        admin.setRole("ADMIN");
        admin.setEnabled(true);
        users.save(admin);
        System.out.println("Zly: cuenta inicial de administrador creada para " + email);
    }
}
