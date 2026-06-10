package com.ems.api.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class EmployeeService {

    @Autowired
    private JdbcTemplate jdbc;

    private static final String SELECT_BASE =
        "SELECT e.id, e.emp_code, e.first_name, e.last_name, e.gender, " +
        "       e.date_of_birth, e.phone, e.email, e.address, e.position, " +
        "       e.department_id, d.name AS department_name, " +
        "       e.hire_date, e.salary, e.status, e.photo_path, e.created_at " +
        "FROM employees e " +
        "LEFT JOIN departments d ON e.department_id = d.id ";

    // ── Get all with optional search/filter ───────────────────────────────────
    public List<Map<String, Object>> getAll(String search, String status) {
        StringBuilder sql = new StringBuilder(SELECT_BASE).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (search != null && !search.isEmpty()) {
            sql.append("AND (LOWER(e.first_name) LIKE ? OR LOWER(e.last_name) LIKE ? " +
                       "OR LOWER(e.emp_code) LIKE ? OR LOWER(e.position) LIKE ?) ");
            String k = "%" + search.toLowerCase() + "%";
            params.add(k); params.add(k); params.add(k); params.add(k);
        }
        if (!"All".equals(status) && status != null && !status.isEmpty()) {
            sql.append("AND e.status = ? ");
            params.add(status);
        }
        sql.append("ORDER BY e.emp_code");

        return jdbc.queryForList(sql.toString(), params.toArray());
    }

    // ── Get single employee ───────────────────────────────────────────────────
    public Map<String, Object> getById(int id) {
        String sql = SELECT_BASE + "WHERE e.id = ?";
        List<Map<String, Object>> rows = jdbc.queryForList(sql, id);
        return rows.isEmpty() ? null : rows.get(0);
    }

    // ── Create employee ───────────────────────────────────────────────────────
    public String create(Map<String, Object> body) {
        String empCode = generateNextCode();

        jdbc.update(
            "INSERT INTO employees " +
            "(emp_code, first_name, last_name, gender, date_of_birth, phone, email, " +
            " address, position, department_id, hire_date, salary, status) " +
            "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
            empCode,
            body.get("firstName"),
            body.get("lastName"),
            body.getOrDefault("gender", "Male"),
            body.get("dateOfBirth"),
            body.get("phone"),
            body.get("email"),
            body.get("address"),
            body.get("position"),
            body.get("departmentId"),
            body.get("hireDate"),
            new BigDecimal(body.get("salary").toString()),
            body.getOrDefault("status", "Active")
        );
        return empCode;
    }

    // ── Update employee ───────────────────────────────────────────────────────
    public boolean update(int id, Map<String, Object> body) {
        int rows = jdbc.update(
            "UPDATE employees SET " +
            "first_name=?, last_name=?, gender=?, phone=?, email=?, address=?, " +
            "position=?, department_id=?, hire_date=?, salary=?, status=? " +
            "WHERE id=?",
            body.get("firstName"),
            body.get("lastName"),
            body.get("gender"),
            body.get("phone"),
            body.get("email"),
            body.get("address"),
            body.get("position"),
            body.get("departmentId"),
            body.get("hireDate"),
            new BigDecimal(body.get("salary").toString()),
            body.getOrDefault("status", "Active"),
            id
        );
        return rows > 0;
    }

    // ── Delete employee ───────────────────────────────────────────────────────
    public boolean delete(int id) {
        return jdbc.update("DELETE FROM employees WHERE id=?", id) > 0;
    }

    // ── Stats ─────────────────────────────────────────────────────────────────
    public Map<String, Object> getStats() {
        Integer total = jdbc.queryForObject(
            "SELECT COUNT(*) FROM employees WHERE status='Active'", Integer.class);
        Integer departments = jdbc.queryForObject(
            "SELECT COUNT(*) FROM departments", Integer.class);

        return Map.of(
            "totalActiveEmployees", total != null ? total : 0,
            "totalDepartments",     departments != null ? departments : 0
        );
    }

    // ── Generate next employee code ───────────────────────────────────────────
    private String generateNextCode() {
        String sql = "SELECT emp_code FROM employees ORDER BY id DESC LIMIT 1";
        List<Map<String, Object>> rows = jdbc.queryForList(sql);
        if (rows.isEmpty()) return "EMP-001";
        String last = (String) rows.get(0).get("emp_code");
        try {
            int num = Integer.parseInt(last.replace("EMP-", "")) + 1;
            return String.format("EMP-%03d", num);
        } catch (Exception e) {
            return "EMP-001";
        }
    }
}
