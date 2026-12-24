package com.example.ledger.account;

import com.example.ledger.history.AccountHistoryPage;
import com.example.ledger.history.AccountHistoryService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {
    private final AccountService service;
    private final AccountHistoryService history;
    public AccountController(AccountService service, AccountHistoryService history) { this.service=service; this.history=history; }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse create(@Valid @RequestBody CreateAccountRequest request) { return service.create(request); }
    @GetMapping
    public List<AccountResponse> list() { return service.list(); }
    @GetMapping("/{id}/history")
    public AccountHistoryPage history(@PathVariable UUID id, @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size, @RequestParam(required=false) String type) { return history.getHistory(id, page, size, type); }
    @GetMapping("/{id}")
    public AccountResponse get(@PathVariable UUID id) { return service.get(id); }
}

