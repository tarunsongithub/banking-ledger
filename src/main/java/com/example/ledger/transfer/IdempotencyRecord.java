package com.example.ledger.transfer;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="idempotency_records")
public class IdempotencyRecord {
    @Id @Column(name="idempotency_key", length=100) private String key;
    @Column(nullable=false) private UUID transferId;
    @Column(nullable=false) private UUID fromAccountId;
    @Column(nullable=false) private UUID toAccountId;
    @Column(nullable=false) private long amountCents;
    @Column(nullable=false) private Instant createdAt;
    protected IdempotencyRecord() {}
    public IdempotencyRecord(String key, UUID transferId, UUID fromAccountId, UUID toAccountId, long amountCents) {
        this.key=key; this.transferId=transferId; this.fromAccountId=fromAccountId; this.toAccountId=toAccountId; this.amountCents=amountCents; this.createdAt=Instant.now();
    }
    public UUID getTransferId(){return transferId;}
    public boolean matches(TransferRequest request) { return fromAccountId.equals(request.fromAccountId()) && toAccountId.equals(request.toAccountId()) && amountCents == request.amountCents(); }
}

