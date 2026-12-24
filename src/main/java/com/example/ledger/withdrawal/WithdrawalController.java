package com.example.ledger.withdrawal;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/withdrawals")
public class WithdrawalController {
    private final WithdrawalService service;
    public WithdrawalController(WithdrawalService service) { this.service=service; }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public WithdrawalResponse withdraw(@RequestHeader(name="Idempotency-Key", required=false) String key, @Valid @RequestBody WithdrawalRequest request) {
        return service.withdraw(key, request);
    }
}
