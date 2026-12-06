package com.campus.share.controller;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {
    private final DataSource dataSource;

    public HealthController(DataSource dataSource) { this.dataSource = dataSource; }

    @GetMapping("/live")
    public ResponseEntity<Map<String, String>> live() {
        return status(true);
    }

    @GetMapping("/ready")
    public ResponseEntity<Map<String, String>> ready() {
        try (var connection = dataSource.getConnection()) {
            return status(connection.isValid(2));
        } catch (SQLException exception) {
            return status(false);
        }
    }

    private ResponseEntity<Map<String, String>> status(boolean up) {
        return ResponseEntity.status(up ? 200 : 503).cacheControl(CacheControl.noStore())
                .body(Map.of("status", up ? "UP" : "DOWN"));
    }
}
