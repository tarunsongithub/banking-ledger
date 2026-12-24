package com.example.ledger;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HomeController {
    @GetMapping("/api/status")
    public Map<String, String> status() {
        return Map.of("service", "Banking Ledger API", "status", "running");
    }
}
