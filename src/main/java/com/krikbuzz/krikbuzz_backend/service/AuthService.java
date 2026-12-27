
package com.krikbuzz.krikbuzz_backend.service;

import java.util.Map;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.krikbuzz.krikbuzz_backend.entity.User;
import com.krikbuzz.krikbuzz_backend.repository.UserRepository;
import com.krikbuzz.krikbuzz_backend.security.JwtService;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public Map<String, Object> signup(
            String email, String password, String name)
            throws Exception {

        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email already registered");
        }

        User user = new User();
        user.setEmail(email);
        user.setName(name);
        user.setPassword(passwordEncoder.encode(password));

        // Public signup always creates a FAN.
        user.setRole(User.Role.FAN);

        user = userRepository.save(user);

        return createResponse(user);
    }

    public Map<String, Object> login(
            String email, String password)
            throws Exception {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("Invalid email or password"));

        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new IllegalArgumentException("Invalid email or password");
        }

        return createResponse(user);
    }

    private Map<String, Object> createResponse(User user)
            throws Exception {

        String token = jwtService.generateToken(user);

        Map<String, Object> userData = Map.of(
                "id", user.getId(),
                "email", user.getEmail(),
                "name", user.getName(),
                "role", user.getRole().name()
        );

        return Map.of(
                "token", token,
                "user", userData
        );
    }
}
