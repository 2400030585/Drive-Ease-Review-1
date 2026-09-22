package com.fleet.user.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import com.fleet.user.entity.User;
import com.fleet.user.repository.UserRepository;
import com.fleet.user.security.JwtUtil;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserRepository repository;
    private final PasswordEncoder encoder;

    public UserController(
            UserRepository repository,
            PasswordEncoder encoder) {
        this.repository = repository;
        this.encoder = encoder;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody User user) {

        if (user.getUsername() == null || user.getUsername().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Username is required");
        }

        if (user.getPassword() == null || user.getPassword().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Password is required");
        }

        if (repository.findByUsername(user.getUsername().trim()).isPresent()) {
            return ResponseEntity.badRequest().body("Username already exists");
        }

        user.setUsername(user.getUsername().trim());
        user.setPassword(encoder.encode(user.getPassword()));

        if (user.getRole() == null || user.getRole().trim().isEmpty()) {
            user.setRole("USER");
        } else {
            user.setRole(user.getRole().trim().toUpperCase());
        }

        User saved = repository.save(user);

        return ResponseEntity.ok(
                Map.of(
                    "id", saved.getId(),
                    "username", saved.getUsername(),
                    "role", saved.getRole()
                )
        );
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody User request) {

        if (request.getUsername() == null || request.getPassword() == null ||
            request.getUsername().trim().isEmpty() || request.getPassword().trim().isEmpty()) {
            return ResponseEntity.status(401).body("Invalid username or password");
        }

        User user = repository.findByUsername(request.getUsername().trim())
                .orElse(null);

        if (user == null ||
            !encoder.matches(request.getPassword(), user.getPassword())) {
            return ResponseEntity.status(401).body("Invalid username or password");
        }

        String token = JwtUtil.generateToken(user.getUsername(), user.getRole());

        return ResponseEntity.ok(
                Map.of(
                    "token", token,
                    "id", user.getId(),
                    "username", user.getUsername(),
                    "role", user.getRole()
                )
        );
    }

    @GetMapping
    public List<Map<String, Object>> getAllUsers() {
        return repository.findAll().stream()
                .map(u -> Map.<String, Object>of(
                        "id", u.getId(),
                        "username", u.getUsername(),
                        "role", u.getRole() != null ? u.getRole() : "USER"
                ))
                .toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getUserById(@PathVariable("id") Long id) {
        return repository.findById(id)
                .map(u -> ResponseEntity.ok(Map.<String, Object>of(
                        "id", u.getId(),
                        "username", u.getUsername(),
                        "role", u.getRole() != null ? u.getRole() : "USER"
                )))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/by-username/{username}")
    public ResponseEntity<?> getUserByUsername(@PathVariable("username") String username) {
        return repository.findByUsername(username)
                .map(u -> ResponseEntity.ok(Map.<String, Object>of(
                        "id", u.getId(),
                        "username", u.getUsername(),
                        "role", u.getRole() != null ? u.getRole() : "USER"
                )))
                .orElse(ResponseEntity.notFound().build());
    }
}