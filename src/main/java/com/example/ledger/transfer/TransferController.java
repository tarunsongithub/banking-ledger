package com.example.ledger.transfer;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/transfers")
public class TransferController {
    private final TransferService service;
    public TransferController(TransferService service) { this.service=service; }
    @PostMapping
    public TransferResponse transfer(@RequestHeader(name="Idempotency-Key", required=false) String key, @Valid @RequestBody TransferRequest request) { return service.transfer(key, request); }
}
