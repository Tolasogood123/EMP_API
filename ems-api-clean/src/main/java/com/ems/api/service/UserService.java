package com.ems.api.service;

import org.mindrot.jbcrypt.BCrypt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class UserService {

    @Autowired
    private JdbcTemplate jdbc;

    /**
     * Authenticate user — checks password against BCrypt hash in DB.
     * Returns AuthResult with success flag and user info.
     */
    public AuthResult authenticate(String username, String password) {
        String sql = "SELECT id, username, password_hash, role " +
                     "FROM users WHERE username = ? AND is_active = TRUE";

        List<Map<String, Object>> rows = jdbc.queryForList(sql, username);

        if (rows.isEmpty()) return AuthResult.fail();

        Map<String, Object> row  = rows.get(0);
        String storedHash = (String) row.get("password_hash");

        if (!BCrypt.checkpw(password, storedHash)) return AuthResult.fail();

        // Update last_login timestamp
        jdbc.update("UPDATE users SET last_login = NOW() WHERE id = ?", row.get("id"));

        return AuthResult.success(
                ((Number) row.get("id")).intValue(),
                (String)  row.get("username"),
                (String)  row.get("role")
        );
    }

    // ── AuthResult inner class ──────────────────────────────────────────────

    public static class AuthResult {
        private final boolean success;
        private final int     userId;
        private final String  username;
        private final String  role;

        private AuthResult(boolean success, int userId, String username, String role) {
            this.success  = success;
            this.userId   = userId;
            this.username = username;
            this.role     = role;
        }

        public static AuthResult success(int userId, String username, String role) {
            return new AuthResult(true, userId, username, role);
        }

        public static AuthResult fail() {
            return new AuthResult(false, 0, null, null);
        }

        public boolean isSuccess() { return success; }
        public int     getUserId() { return userId; }
        public String  getUsername(){ return username; }
        public String  getRole()   { return role; }
    }
}
