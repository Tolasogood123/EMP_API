package com.ems.api.controller;

import com.ems.api.security.JwtUtil;
import com.ems.api.service.EmployeeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/employees")
@CrossOrigin(origins = "*")
public class EmployeeController {

    @Autowired private JwtUtil          jwtUtil;
    @Autowired private EmployeeService  empService;

    // ── GET all ───────────────────────────────────────────────────────────────
    @GetMapping
    public ResponseEntity<?> getAll(
            @RequestHeader(value = "Authorization", required = false) String auth,
            @RequestParam(required = false, defaultValue = "") String search,
            @RequestParam(required = false, defaultValue = "All") String status) {

        if (!valid(auth)) return unauthorized();
        return ResponseEntity.ok(empService.getAll(search, status));
    }

    // ── GET one ───────────────────────────────────────────────────────────────
    @GetMapping("/{id}")
    public ResponseEntity<?> getOne(
            @RequestHeader(value = "Authorization", required = false) String auth,
            @PathVariable int id) {

        if (!valid(auth)) return unauthorized();
        Map<String, Object> emp = empService.getById(id);
        return emp != null ? ResponseEntity.ok(emp) : ResponseEntity.notFound().build();
    }

    // ── POST create ───────────────────────────────────────────────────────────
    @PostMapping
    public ResponseEntity<?> create(
            @RequestHeader(value = "Authorization", required = false) String auth,
            @RequestBody Map<String, Object> body) {

        if (!valid(auth))   return unauthorized();
        if (!isHrOrAdmin(auth)) return forbidden();

        try {
            String empCode = empService.create(body);
            return ResponseEntity.ok(Map.of(
                "message", "Employee created successfully",
                "empCode", empCode
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // ── PUT update ────────────────────────────────────────────────────────────
    @PutMapping("/{id}")
    public ResponseEntity<?> update(
            @RequestHeader(value = "Authorization", required = false) String auth,
            @PathVariable int id,
            @RequestBody Map<String, Object> body) {

        if (!valid(auth))   return unauthorized();
        if (!isHrOrAdmin(auth)) return forbidden();

        try {
            boolean ok = empService.update(id, body);
            return ok
                ? ResponseEntity.ok(Map.of("message", "Employee updated"))
                : ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // ── DELETE ────────────────────────────────────────────────────────────────
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(
            @RequestHeader(value = "Authorization", required = false) String auth,
            @PathVariable int id) {

        if (!valid(auth))   return unauthorized();
        if (!isHrOrAdmin(auth)) return forbidden();

        return empService.delete(id)
            ? ResponseEntity.ok(Map.of("message", "Employee deleted"))
            : ResponseEntity.notFound().build();
    }

    // ── Stats ─────────────────────────────────────────────────────────────────
    @GetMapping("/stats")
    public ResponseEntity<?> stats(
            @RequestHeader(value = "Authorization", required = false) String auth) {

        if (!valid(auth)) return unauthorized();
        return ResponseEntity.ok(empService.getStats());
    }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private String token(String auth) {
        return (auth != null && auth.startsWith("Bearer ")) ? auth.substring(7) : "";
    }

    private boolean valid(String auth)       { return jwtUtil.isValid(token(auth)); }
    private boolean isHrOrAdmin(String auth) {
        String role = jwtUtil.getRole(token(auth));
        return "ADMIN".equals(role) || "HR".equals(role);
    }

    private ResponseEntity<?> unauthorized() {
        return ResponseEntity.status(401).body(Map.of("error", "Unauthorized. Please login first."));
    }
    private ResponseEntity<?> forbidden() {
        return ResponseEntity.status(403).body(Map.of("error", "Access denied. ADMIN or HR only."));
    }
}
