
package com.krikbuzz.krikbuzz_backend.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.krikbuzz_backend.entity.User;

@Service
public class JwtService {

    private final ObjectMapper objectMapper;
    private final String secret;

    public JwtService(@Value("${app.jwt.secret}") String secret) {
        this.objectMapper = new ObjectMapper();
        this.secret = secret;
    }

    private String sign(String data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");

        mac.init(new SecretKeySpec(
                secret.getBytes(StandardCharsets.UTF_8),
                "HmacSHA256"
        ));

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(
                        mac.doFinal(data.getBytes(StandardCharsets.UTF_8))
                );
    }

    public String generateToken(User user) throws Exception {

        String header = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(
                        "{\"alg\":\"HS256\",\"typ\":\"JWT\"}"
                                .getBytes(StandardCharsets.UTF_8)
                );

        long expiry = Instant.now()
                .plusSeconds(86400)
                .getEpochSecond();

        Map<String, Object> claims = Map.of(
                "id", user.getId(),
                "email", user.getEmail(),
                "role", user.getRole().name(),
                "exp", expiry
        );

        String payload = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(
                        objectMapper.writeValueAsBytes(claims)
                );

        String unsignedToken = header + "." + payload;

        return unsignedToken + "." + sign(unsignedToken);
    }

    public Map<String, Object> validateToken(String token)
            throws Exception {

        String[] parts = token.split("\\.");

        if (parts.length != 3) {
            throw new IllegalArgumentException("Invalid token");
        }

        String unsignedToken = parts[0] + "." + parts[1];

        byte[] expectedSignature =
                sign(unsignedToken).getBytes(StandardCharsets.UTF_8);

        byte[] actualSignature =
                parts[2].getBytes(StandardCharsets.UTF_8);

        if (!MessageDigest.isEqual(
                expectedSignature,
                actualSignature
        )) {
            throw new IllegalArgumentException("Invalid signature");
        }

        @SuppressWarnings("unchecked")
        Map<String, Object> claims = objectMapper.readValue(
                Base64.getUrlDecoder().decode(parts[1]),
                Map.class
        );

        long expiry = ((Number) claims.get("exp")).longValue();

        if (Instant.now().getEpochSecond() >= expiry) {
            throw new IllegalArgumentException("Token expired");
        }

        return claims;
    }
}
