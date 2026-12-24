package com.example.ledger.reconciliation;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ReconciliationController {
    private final ReconciliationService service;
    public ReconciliationController(ReconciliationService service) { this.service=service; }
    @GetMapping("/api/reconciliation")
    public ReconciliationResponse reconcile() { return service.reconcile(); }
}
