package com.example.ledger.transfer;

import com.example.ledger.account.Account;
import com.example.ledger.account.AccountRepository;
import com.example.ledger.common.LedgerException;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransferService {
    private final AccountRepository accounts;
    private final LedgerEntryRepository entries;
    private final IdempotencyRepository idempotency;
    public TransferService(AccountRepository accounts, LedgerEntryRepository entries, IdempotencyRepository idempotency) {
        this.accounts=accounts; this.entries=entries; this.idempotency=idempotency;
    }
    @Transactional
    public TransferResponse transfer(String key, TransferRequest request) {
        if (key == null || key.isBlank() || key.length() > 100) throw new LedgerException("INVALID_IDEMPOTENCY_KEY", "Supply an Idempotency-Key header of 1 to 100 characters", 400);
        var previous = idempotency.findById(key);
        if (previous.isPresent()) return replay(previous.get(), request);
        if (request.fromAccountId().equals(request.toAccountId())) throw new LedgerException("SAME_ACCOUNT", "Source and destination accounts must differ", 400);
        // Lock in UUID order so opposing transfers acquire locks consistently and reduce deadlocks.
        UUID first = request.fromAccountId().compareTo(request.toAccountId()) < 0 ? request.fromAccountId() : request.toAccountId();
        UUID second = first.equals(request.fromAccountId()) ? request.toAccountId() : request.fromAccountId();
        Account a = accounts.findForUpdate(first).orElseThrow(() -> new LedgerException("ACCOUNT_NOT_FOUND", "An account was not found", 404));
        Account b = accounts.findForUpdate(second).orElseThrow(() -> new LedgerException("ACCOUNT_NOT_FOUND", "An account was not found", 404));
        // Another request with the same key may have committed while this request waited for account locks.
        previous = idempotency.findById(key);
        if (previous.isPresent()) return replay(previous.get(), request);
        Account from = a.getId().equals(request.fromAccountId()) ? a : b;
        Account to = a.getId().equals(request.toAccountId()) ? a : b;
        if (!from.getCurrency().equals(to.getCurrency())) throw new LedgerException("CURRENCY_MISMATCH", "Both accounts must use the same currency", 400);
        try { from.debit(request.amountCents()); to.credit(request.amountCents()); }
        catch (IllegalArgumentException e) { throw new LedgerException("INSUFFICIENT_FUNDS", "Source account has insufficient funds", 422); }
        catch (ArithmeticException e) { throw new LedgerException("BALANCE_OVERFLOW", "Destination balance would exceed the supported limit", 422); }
        UUID transferId = UUID.randomUUID(); Instant now = Instant.now();
        entries.save(new LedgerEntry(transferId, from.getId(), "DEBIT", request.amountCents(), from.getCurrency(), "TRANSFER"));
        entries.save(new LedgerEntry(transferId, to.getId(), "CREDIT", request.amountCents(), to.getCurrency(), "TRANSFER"));
        idempotency.save(new IdempotencyRecord(key, transferId, from.getId(), to.getId(), request.amountCents()));
        return new TransferResponse(transferId, from.getId(), to.getId(), request.amountCents(), from.getCurrency(), now, false);
    }
    private TransferResponse replay(IdempotencyRecord record, TransferRequest request) {
        if (!record.matches(request)) throw new LedgerException("IDEMPOTENCY_KEY_REUSED", "This key was already used with different transfer details", 409);
        var pair = entries.findByTransferId(record.getTransferId());
        if (pair.size() != 2) throw new LedgerException("LEDGER_INVARIANT_BROKEN", "Transfer does not have exactly two ledger entries", 500);
        var debit = pair.stream().filter(e -> e.getDirection().equals("DEBIT")).findFirst().orElseThrow();
        var credit = pair.stream().filter(e -> e.getDirection().equals("CREDIT")).findFirst().orElseThrow();
        return new TransferResponse(record.getTransferId(), debit.getAccountId(), credit.getAccountId(), debit.getAmountCents(), debit.getCurrency(), debit.getCreatedAt(), true);
    }
}

