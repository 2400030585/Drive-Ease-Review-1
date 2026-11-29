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
    
    @GetMapping("/demo")
    public String test()
    {
    	return "user-service is running";
    }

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

    private Map<String, Object> toUserResponse(User u) {
        java.util.Map<String, Object> map = new java.util.HashMap<>();
        map.put("id", u.getId());
        map.put("username", u.getUsername());
        map.put("role", u.getRole() != null ? u.getRole() : "USER");
        if (u.getFullName() != null) map.put("fullName", u.getFullName());
        if (u.getEmail() != null) map.put("email", u.getEmail());
        return map;
    }

    @GetMapping
    public List<Map<String, Object>> getAllUsers() {
        return repository.findAll().stream()
                .map(this::toUserResponse)
                .toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getUserById(@PathVariable("id") Long id) {
        return repository.findById(id)
                .map(u -> ResponseEntity.ok(toUserResponse(u)))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/by-username/{username}")
    public ResponseEntity<?> getUserByUsername(@PathVariable("username") String username) {
        return repository.findByUsername(username)
                .map(u -> ResponseEntity.ok(toUserResponse(u)))
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateUser(
            @PathVariable("id") Long id,
            @RequestBody User request) {

        return repository.findById(id)
                .map(user -> {
                    if (request.getFullName() != null) {
                        user.setFullName(request.getFullName().trim());
                    }
                    if (request.getEmail() != null) {
                        user.setEmail(request.getEmail().trim());
                    }
                    if (request.getRole() != null && !request.getRole().trim().isEmpty()) {
                        user.setRole(request.getRole().trim().toUpperCase());
                    }
                    if (request.getPassword() != null && !request.getPassword().trim().isEmpty()) {
                        user.setPassword(encoder.encode(request.getPassword()));
                    }
                    User saved = repository.save(user);
                    return ResponseEntity.ok(toUserResponse(saved));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteUser(@PathVariable("id") Long id) {
        return repository.findById(id)
                .map(user -> {
                    repository.delete(user);
                    return ResponseEntity.ok(Map.of("message", "User deleted successfully", "id", id));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/validate")
    public ResponseEntity<?> validateToken(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("valid", false, "message", "Missing or invalid Authorization header"));
        }
        String token = authHeader.substring(7);
        try {
            if (JwtUtil.validateToken(token)) {
                String username = JwtUtil.extractUsername(token);
                String role = JwtUtil.extractRole(token);
                return ResponseEntity.ok(Map.of(
                        "valid", true,
                        "username", username,
                        "role", role
                ));
            } else {
                return ResponseEntity.status(401).body(Map.of("valid", false, "message", "Expired or invalid token"));
            }
        } catch (Exception e) {
            return ResponseEntity.status(401).body(Map.of("valid", false, "message", e.getMessage()));
        }
    }
}