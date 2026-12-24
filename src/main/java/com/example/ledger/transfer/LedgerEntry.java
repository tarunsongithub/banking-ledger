package com.example.ledger.transfer;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="ledger_entries", indexes=@Index(name="idx_ledger_transfer", columnList="transfer_id"))
public class LedgerEntry {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false) private UUID transferId;
    @Column(nullable=false) private UUID accountId;
    @Column(nullable=false, length=6) private String direction;
    @Column(nullable=false) private long amountCents;
    @Column(nullable=false, length=3) private String currency;
    // Nullable to support entries written before transaction types were added.
    @Column(length=20) private String transactionType;
    @Column(nullable=false) private Instant createdAt;
    protected LedgerEntry() {}
    public LedgerEntry(UUID transactionId, UUID accountId, String direction, long amountCents, String currency, String transactionType) {
        this.transferId=transactionId; this.accountId=accountId; this.direction=direction; this.amountCents=amountCents;
        this.currency=currency; this.transactionType=transactionType; this.createdAt=Instant.now();
    }
    public Long getId(){return id;}
    public UUID getTransferId(){return transferId;}
    public UUID getAccountId(){return accountId;}
    public String getDirection(){return direction;}
    public long getAmountCents(){return amountCents;}
    public String getCurrency(){return currency;}
    public String getTransactionType(){return transactionType;}
    public Instant getCreatedAt(){return createdAt;}
}
