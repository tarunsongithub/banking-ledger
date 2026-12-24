package com.example.ledger.deposit;

import com.example.ledger.account.Account;
import com.example.ledger.account.AccountRepository;
import com.example.ledger.common.LedgerException;
import com.example.ledger.transfer.LedgerEntry;
import com.example.ledger.transfer.LedgerEntryRepository;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DepositService {
    // Represents funds entering the customer ledger from outside the bank.
    private static final UUID CLEARING_ACCOUNT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private final AccountRepository accounts;
    private final LedgerEntryRepository entries;
    private final DepositIdempotencyRepository idempotency;

    public DepositService(AccountRepository accounts, LedgerEntryRepository entries, DepositIdempotencyRepository idempotency) {
        this.accounts=accounts; this.entries=entries; this.idempotency=idempotency;
    }

    @Transactional
    public DepositResponse deposit(String key, DepositRequest request) {
        if (key == null || key.isBlank() || key.length() > 100) throw new LedgerException("INVALID_IDEMPOTENCY_KEY", "Supply an Idempotency-Key header of 1 to 100 characters", 400);
        var previous=idempotency.findById(key);
        if (previous.isPresent()) return replay(previous.get(), request);
        Account account=accounts.findForUpdate(request.accountId()).orElseThrow(() -> new LedgerException("ACCOUNT_NOT_FOUND", "Account not found", 404));
        // Recheck after waiting for the account lock so same-account retries replay the committed deposit.
        previous=idempotency.findById(key);
        if (previous.isPresent()) return replay(previous.get(), request);
        try { account.credit(request.amountCents()); }
        catch (ArithmeticException e) { throw new LedgerException("BALANCE_OVERFLOW", "Account balance would exceed the supported limit", 422); }
        UUID depositId=UUID.randomUUID(); Instant now=Instant.now();
        entries.save(new LedgerEntry(depositId, CLEARING_ACCOUNT_ID, "DEBIT", request.amountCents(), account.getCurrency(), "DEPOSIT"));
        entries.save(new LedgerEntry(depositId, account.getId(), "CREDIT", request.amountCents(), account.getCurrency(), "DEPOSIT"));
        idempotency.save(new DepositIdempotencyRecord(key, depositId, account.getId(), request.amountCents()));
        return new DepositResponse(depositId, account.getId(), request.amountCents(), account.getCurrency(), now, false);
    }

    private DepositResponse replay(DepositIdempotencyRecord record, DepositRequest request) {
        if (!record.matches(request)) throw new LedgerException("IDEMPOTENCY_KEY_REUSED", "This key was already used with different deposit details", 409);
        var pair=entries.findByTransferId(record.getDepositId());
        if (pair.size()!=2) throw new LedgerException("LEDGER_INVARIANT_BROKEN", "Deposit does not have exactly two ledger entries", 500);
        var credit=pair.stream().filter(e -> e.getDirection().equals("CREDIT") && e.getAccountId().equals(record.getAccountId())).findFirst().orElseThrow();
        return new DepositResponse(record.getDepositId(), record.getAccountId(), record.getAmountCents(), credit.getCurrency(), credit.getCreatedAt(), true);
    }
}

