package com.zly.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zly.user.UserAccount;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;

@Service
public class JwtService {
    private final byte[] secret;
    private final long expirationMs;
    private final ObjectMapper mapper;

    public JwtService(Environment env, ObjectMapper mapper) {
        this.secret = env.getProperty("security.jwt.secret", "")
                .getBytes(StandardCharsets.UTF_8);
        if (secret.length < 32 || new String(secret, StandardCharsets.UTF_8).equals("local-zly-secret-change-this-to-at-least-32-characters"))
            throw new IllegalStateException("JWT_SECRET debe tener al menos 32 caracteres.");
        this.expirationMs = env.getProperty("security.jwt.expiration-ms", Long.class, 43_200_000L);
        this.mapper = mapper;
    }

    public String issue(UserAccount user) {
        try {
            String header = encode(mapper.writeValueAsBytes(Map.of("alg", "HS256", "typ", "JWT")));
            String payload = encode(mapper.writeValueAsBytes(Map.of("sub", user.getEmail(), "uid", user.getId(), "role",
                    user.getRole(), "ver", user.getTokenVersion(), "exp", Instant.now().plusMillis(expirationMs).getEpochSecond())));
            String unsigned = header + "." + payload;
            return unsigned + "." + sign(unsigned);
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo emitir el token.", e);
        }
    }

    public Map<String, Object> verify(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3 || !constantEquals(sign(parts[0] + "." + parts[1]), parts[2]))
                return null;
            Map<String, Object> claims = mapper.readValue(Base64.getUrlDecoder().decode(parts[1]), Map.class);
            Number exp = (Number) claims.get("exp");
            if (exp == null || exp.longValue() <= Instant.now().getEpochSecond())
                return null;
            return claims;
        } catch (Exception e) {
            return null;
        }
    }

    private String sign(String text) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret, "HmacSHA256"));
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(mac.doFinal(text.getBytes(StandardCharsets.UTF_8)));
    }

    private String encode(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private boolean constantEquals(String a, String b) {
        return java.security.MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8),
                b.getBytes(StandardCharsets.UTF_8));
    }
}
