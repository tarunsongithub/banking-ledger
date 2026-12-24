package com.example.ledger.withdrawal;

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
public class WithdrawalService {
    // Represents funds leaving the customer ledger through an external payout.
    private static final UUID PAYOUT_CLEARING_ACCOUNT_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private final AccountRepository accounts;
    private final LedgerEntryRepository entries;
    private final WithdrawalIdempotencyRepository idempotency;

    public WithdrawalService(AccountRepository accounts, LedgerEntryRepository entries, WithdrawalIdempotencyRepository idempotency) {
        this.accounts=accounts; this.entries=entries; this.idempotency=idempotency;
    }

    @Transactional
    public WithdrawalResponse withdraw(String key, WithdrawalRequest request) {
        if (key == null || key.isBlank() || key.length() > 100) throw new LedgerException("INVALID_IDEMPOTENCY_KEY", "Supply an Idempotency-Key header of 1 to 100 characters", 400);
        var previous=idempotency.findById(key);
        if (previous.isPresent()) return replay(previous.get(), request);
        Account account=accounts.findForUpdate(request.accountId()).orElseThrow(() -> new LedgerException("ACCOUNT_NOT_FOUND", "Account not found", 404));
        // Recheck after waiting for the account lock so same-account retries replay the committed withdrawal.
        previous=idempotency.findById(key);
        if (previous.isPresent()) return replay(previous.get(), request);
        try { account.debit(request.amountCents()); }
        catch (IllegalArgumentException e) { throw new LedgerException("INSUFFICIENT_FUNDS", "Account has insufficient funds", 422); }
        UUID withdrawalId=UUID.randomUUID(); Instant now=Instant.now();
        entries.save(new LedgerEntry(withdrawalId, account.getId(), "DEBIT", request.amountCents(), account.getCurrency(), "WITHDRAWAL"));
        entries.save(new LedgerEntry(withdrawalId, PAYOUT_CLEARING_ACCOUNT_ID, "CREDIT", request.amountCents(), account.getCurrency(), "WITHDRAWAL"));
        idempotency.save(new WithdrawalIdempotencyRecord(key, withdrawalId, account.getId(), request.amountCents()));
        return new WithdrawalResponse(withdrawalId, account.getId(), request.amountCents(), account.getCurrency(), now, false);
    }

    private WithdrawalResponse replay(WithdrawalIdempotencyRecord record, WithdrawalRequest request) {
        if (!record.matches(request)) throw new LedgerException("IDEMPOTENCY_KEY_REUSED", "This key was already used with different withdrawal details", 409);
        var pair=entries.findByTransferId(record.getWithdrawalId());
        if (pair.size()!=2) throw new LedgerException("LEDGER_INVARIANT_BROKEN", "Withdrawal does not have exactly two ledger entries", 500);
        var debit=pair.stream().filter(e -> e.getDirection().equals("DEBIT") && e.getAccountId().equals(record.getAccountId())).findFirst().orElseThrow();
        return new WithdrawalResponse(record.getWithdrawalId(), record.getAccountId(), record.getAmountCents(), debit.getCurrency(), debit.getCreatedAt(), true);
    }
}

