package com.example.ledger.account;

import com.example.ledger.common.LedgerException;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {
    private final AccountRepository accounts;
    public AccountService(AccountRepository accounts) { this.accounts = accounts; }
    @Transactional
    public AccountResponse create(CreateAccountRequest request) {
        if (request.currency() == null || request.currency().isBlank()) throw new LedgerException("INVALID_CURRENCY", "Currency is required", 400);
        return AccountResponse.from(accounts.save(new Account(request.ownerName().trim(), request.currency())));
    }
    @Transactional(readOnly = true)
    public List<AccountResponse> list() {
        return accounts.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream().map(AccountResponse::from).toList();
    }
    @Transactional(readOnly = true)
    public AccountResponse get(UUID id) {
        return accounts.findById(id).map(AccountResponse::from).orElseThrow(() -> new LedgerException("ACCOUNT_NOT_FOUND", "Account not found", 404));
    }
}
