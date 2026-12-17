package com.tds.digitization.controller;

import com.tds.digitization.model.User;
import com.tds.digitization.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class AuthHelper {
    public static final String SESSION_USER_ID = "TDS_USER_ID";
    private final UserRepository userRepo;

    public AuthHelper(UserRepository userRepo) {
        this.userRepo = userRepo;
    }

    public User getCurrentUser(HttpSession session) {
        Object idObj = session.getAttribute(SESSION_USER_ID);
        if (idObj == null) return null;
        Long userId = (idObj instanceof Long) ? (Long) idObj : Long.valueOf(idObj.toString());
        return userRepo.findById(userId).filter(u -> "ACTIVE".equals(u.getStatus())).orElse(null);
    }

    public static ResponseEntity<Map<String, Object>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("success", false, "message", message));
    }

    public static String defaultRouteForRole(String role) {
        return switch (role) {
            case "MANAGER" -> "/stats";
            case "ADMIN" -> "/accounts";
            default -> "/records";
        };
    }
}
