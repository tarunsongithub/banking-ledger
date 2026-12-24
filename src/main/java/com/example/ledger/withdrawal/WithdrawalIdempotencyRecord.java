package com.example.ledger.withdrawal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="withdrawal_idempotency_records")
public class WithdrawalIdempotencyRecord {
    @Id @Column(name="idempotency_key", length=100) private String key;
    @Column(nullable=false) private UUID withdrawalId;
    @Column(nullable=false) private UUID accountId;
    @Column(nullable=false) private long amountCents;
    @Column(nullable=false) private Instant createdAt;
    protected WithdrawalIdempotencyRecord() {}
    public WithdrawalIdempotencyRecord(String key, UUID withdrawalId, UUID accountId, long amountCents) {
        this.key=key; this.withdrawalId=withdrawalId; this.accountId=accountId; this.amountCents=amountCents; this.createdAt=Instant.now();
    }
    public UUID getWithdrawalId() { return withdrawalId; }
    public UUID getAccountId() { return accountId; }
    public long getAmountCents() { return amountCents; }
    public boolean matches(WithdrawalRequest request) { return accountId.equals(request.accountId()) && amountCents == request.amountCents(); }
}
