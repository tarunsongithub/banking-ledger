package com.example.ledger.deposit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="deposit_idempotency_records")
public class DepositIdempotencyRecord {
    @Id @Column(name="idempotency_key", length=100) private String key;
    @Column(nullable=false) private UUID depositId;
    @Column(nullable=false) private UUID accountId;
    @Column(nullable=false) private long amountCents;
    @Column(nullable=false) private Instant createdAt;
    protected DepositIdempotencyRecord() {}
    public DepositIdempotencyRecord(String key, UUID depositId, UUID accountId, long amountCents) {
        this.key=key; this.depositId=depositId; this.accountId=accountId; this.amountCents=amountCents; this.createdAt=Instant.now();
    }
    public UUID getDepositId() { return depositId; }
    public UUID getAccountId() { return accountId; }
    public long getAmountCents() { return amountCents; }
    public boolean matches(DepositRequest request) { return accountId.equals(request.accountId()) && amountCents == request.amountCents(); }
}
