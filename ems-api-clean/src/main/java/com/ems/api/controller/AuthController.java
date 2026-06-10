package com.ems.api.controller;

import com.ems.api.security.JwtUtil;
import com.ems.api.service.UserService;
import com.ems.api.model.LoginRequest;
import com.ems.api.model.LoginResponse;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UserService userService;

    @Autowired
    private JdbcTemplate jdbc;

    /**
     * POST /api/auth/login
     * Body: { "username": "admin", "password": "admin123" }
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        if (request.getUsername() == null || request.getPassword() == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Username and password are required"));
        }

        UserService.AuthResult result = userService.authenticate(
                request.getUsername(), request.getPassword()
        );

        if (!result.isSuccess()) {
            return ResponseEntity.status(401)
                    .body(Map.of("error", "Invalid username or password"));
        }

        String token = jwtUtil.generateToken(
                result.getUsername(),
                result.getRole(),
                result.getUserId()
        );

        return ResponseEntity.ok(new LoginResponse(
                token,
                result.getUsername(),
                result.getRole(),
                result.getUserId()
        ));
    }

    /**
     * GET /api/auth/me
     * Headers: Authorization: Bearer {token}
     */
    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(
            @RequestHeader(value = "Authorization", required = false) String auth) {

        String token = extractToken(auth);
        if (token == null || !jwtUtil.isValid(token)) {
            return ResponseEntity.status(401)
                    .body(Map.of("error", "Invalid or missing token"));
        }

        return ResponseEntity.ok(Map.of(
                "userId",   jwtUtil.getUserId(token),
                "username", jwtUtil.getUsername(token),
                "role",     jwtUtil.getRole(token)
        ));
    }

    /**
     * GET /api/auth/create-admin
     * TEMPORARY — open in browser to create admin user, then delete this method!
     */
    @GetMapping("/create-admin")
    public ResponseEntity<?> createAdmin() {
        String hash = BCrypt.hashpw("admin123", BCrypt.gensalt(10));
        jdbc.update(
                "INSERT INTO users (username, password_hash, role, is_active) " +
                        "VALUES (?, ?, 'ADMIN', TRUE) " +
                        "ON CONFLICT (username) DO UPDATE SET password_hash = EXCLUDED.password_hash",
                "admin", hash
        );
        return ResponseEntity.ok(Map.of(
                "message", "Done! Login with: admin / admin123"
        ));
    }

    private String extractToken(String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        return null;
    }
}
