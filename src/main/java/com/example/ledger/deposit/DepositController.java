package com.example.ledger.deposit;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/deposits")
public class DepositController {
    private final DepositService service;
    public DepositController(DepositService service) { this.service=service; }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public DepositResponse deposit(@RequestHeader(name="Idempotency-Key", required=false) String key, @Valid @RequestBody DepositRequest request) {
        return service.deposit(key, request);
    }
}
