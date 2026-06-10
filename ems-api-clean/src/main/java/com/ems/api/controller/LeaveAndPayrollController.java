package com.ems.api.controller;

import com.ems.api.security.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

// ══════════════════════════════════════════════════════════
//  LEAVE CONTROLLER
// ══════════════════════════════════════════════════════════
@RestController
@RequestMapping("/api/leaves")
@CrossOrigin(origins = "*")
class LeaveController {

    @Autowired private JwtUtil      jwtUtil;
    @Autowired private JdbcTemplate jdbc;

    /** GET /api/leaves?status=Pending */
    @GetMapping
    public ResponseEntity<?> getAll(
            @RequestHeader(value = "Authorization", required = false) String auth,
            @RequestParam(required = false, defaultValue = "All") String status) {

        if (!valid(auth)) return unauthorized();

        String sql = "SELECT l.*, " +
            "CONCAT(e.first_name,' ',e.last_name) AS employee_name, e.emp_code " +
            "FROM leaves l JOIN employees e ON l.employee_id=e.id ";

        List<Map<String, Object>> rows;
        if ("All".equals(status)) {
            rows = jdbc.queryForList(sql + "ORDER BY l.applied_at DESC");
        } else {
            rows = jdbc.queryForList(sql + "WHERE l.status=? ORDER BY l.applied_at DESC", status);
        }
        return ResponseEntity.ok(Map.of("data", rows, "total", rows.size()));
    }

    /** POST /api/leaves — apply for leave */
    @PostMapping
    public ResponseEntity<?> apply(
            @RequestHeader(value = "Authorization", required = false) String auth,
            @RequestBody Map<String, Object> body) {

        if (!valid(auth)) return unauthorized();
        try {
            jdbc.update(
                "INSERT INTO leaves (employee_id, leave_type, start_date, end_date, total_days, reason) " +
                "VALUES (?, ?, ?, ?, ?, ?)",
                body.get("employeeId"),
                body.get("leaveType"),
                body.get("startDate"),
                body.get("endDate"),
                body.get("totalDays"),
                body.get("reason")
            );
            return ResponseEntity.ok(Map.of("message", "Leave applied successfully"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /** PUT /api/leaves/{id}/approve */
    @PutMapping("/{id}/approve")
    public ResponseEntity<?> approve(
            @RequestHeader(value = "Authorization", required = false) String auth,
            @PathVariable int id) {

        if (!valid(auth))       return unauthorized();
        if (!isHrOrAdmin(auth)) return forbidden();

        int userId = jwtUtil.getUserId(token(auth));
        jdbc.update("UPDATE leaves SET status='Approved', approved_by=?, reviewed_at=NOW() WHERE id=?",
                userId, id);
        return ResponseEntity.ok(Map.of("message", "Leave approved"));
    }

    /** PUT /api/leaves/{id}/reject */
    @PutMapping("/{id}/reject")
    public ResponseEntity<?> reject(
            @RequestHeader(value = "Authorization", required = false) String auth,
            @PathVariable int id) {

        if (!valid(auth))       return unauthorized();
        if (!isHrOrAdmin(auth)) return forbidden();

        int userId = jwtUtil.getUserId(token(auth));
        jdbc.update("UPDATE leaves SET status='Rejected', approved_by=?, reviewed_at=NOW() WHERE id=?",
                userId, id);
        return ResponseEntity.ok(Map.of("message", "Leave rejected"));
    }

    private String token(String auth) {
        return (auth != null && auth.startsWith("Bearer ")) ? auth.substring(7) : "";
    }
    private boolean valid(String auth) { return jwtUtil.isValid(token(auth)); }
    private boolean isHrOrAdmin(String auth) {
        String r = jwtUtil.getRole(token(auth));
        return "ADMIN".equals(r) || "HR".equals(r);
    }
    private ResponseEntity<?> unauthorized() {
        return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
    }
    private ResponseEntity<?> forbidden() {
        return ResponseEntity.status(403).body(Map.of("error", "Access denied"));
    }
}


// ══════════════════════════════════════════════════════════
//  PAYROLL CONTROLLER
// ══════════════════════════════════════════════════════════
@RestController
@RequestMapping("/api/payroll")
@CrossOrigin(origins = "*")
class PayrollController {

    @Autowired private JwtUtil      jwtUtil;
    @Autowired private JdbcTemplate jdbc;

    /** GET /api/payroll?month=6&year=2025 */
    @GetMapping
    public ResponseEntity<?> getPayroll(
            @RequestHeader(value = "Authorization", required = false) String auth,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year) {

        if (!valid(auth)) return unauthorized();

        String sql = "SELECT p.*, CONCAT(e.first_name,' ',e.last_name) AS employee_name, " +
            "e.emp_code, d.name AS department " +
            "FROM payroll p " +
            "JOIN employees e ON p.employee_id=e.id " +
            "LEFT JOIN departments d ON e.department_id=d.id ";

        List<Map<String, Object>> rows;
        if (month != null && year != null) {
            rows = jdbc.queryForList(
                sql + "WHERE p.pay_month=? AND p.pay_year=? ORDER BY e.emp_code",
                month, year);
        } else {
            rows = jdbc.queryForList(sql + "ORDER BY p.pay_year DESC, p.pay_month DESC LIMIT 100");
        }

        return ResponseEntity.ok(Map.of("data", rows, "total", rows.size()));
    }

    /** PUT /api/payroll/{id}/mark-paid */
    @PutMapping("/{id}/mark-paid")
    public ResponseEntity<?> markPaid(
            @RequestHeader(value = "Authorization", required = false) String auth,
            @PathVariable int id) {

        if (!valid(auth))       return unauthorized();
        if (!isHrOrAdmin(auth)) return forbidden();

        jdbc.update("UPDATE payroll SET status='Paid', paid_date=CURRENT_DATE WHERE id=?", id);
        return ResponseEntity.ok(Map.of("message", "Marked as paid"));
    }

    private String token(String auth) {
        return (auth != null && auth.startsWith("Bearer ")) ? auth.substring(7) : "";
    }
    private boolean valid(String auth) { return jwtUtil.isValid(token(auth)); }
    private boolean isHrOrAdmin(String auth) {
        String r = jwtUtil.getRole(token(auth));
        return "ADMIN".equals(r) || "HR".equals(r);
    }
    private ResponseEntity<?> unauthorized() {
        return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
    }
    private ResponseEntity<?> forbidden() {
        return ResponseEntity.status(403).body(Map.of("error", "Access denied"));
    }
}
