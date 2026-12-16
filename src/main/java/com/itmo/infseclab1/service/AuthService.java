package com.itmo.infseclab1.service;

import com.itmo.infseclab1.dto.AuthRequest;
import com.itmo.infseclab1.dto.AuthResponse;
import com.itmo.infseclab1.entity.Role;
import com.itmo.infseclab1.entity.User;
import com.itmo.infseclab1.repository.UserRepository;
import com.itmo.infseclab1.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse register(AuthRequest request) {
        String normalizedUsername = normalizeUsername(request.username());

        if (userRepository.existsByUsername(normalizedUsername)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already exists");
        }

        User user = User.builder()
                .username(normalizedUsername)
                .password(passwordEncoder.encode(request.password()))
                .role(Role.ROLE_USER)
                .build();

        userRepository.save(user);

        String token = jwtService.generateToken(user);

        return new AuthResponse(
                "User registered successfully",
                user.getUsername(),
                user.getRole(),
                token
        );
    }

    @Transactional(readOnly = true)
    public AuthResponse login(AuthRequest request) {
        User user = userRepository.findByUsername(normalizeUsername(request.username()))
                .filter(u -> passwordEncoder.matches(request.password(), u.getPassword()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Invalid username or password"
                ));

        String token = jwtService.generateToken(user);

        return new AuthResponse(
                "Login successful",
                user.getUsername(),
                user.getRole(),
                token
        );
    }

    private String normalizeUsername(String username) {
        return username.trim().toLowerCase(Locale.ROOT);
    }
}
