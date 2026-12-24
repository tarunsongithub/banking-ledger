package com.example.ledger.account;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "accounts")
public class Account {
    @Id private UUID id;
    @Column(nullable = false, length = 120) private String ownerName;
    @Column(nullable = false, length = 3) private String currency;
    @Column(nullable = false) private long balanceCents;
    @Column(nullable = false) private Instant createdAt;
    protected Account() {}
    public Account(String ownerName, String currency) {
        this.id = UUID.randomUUID(); this.ownerName = ownerName; this.currency = currency;
        this.balanceCents = 0; this.createdAt = Instant.now();
    }
    public UUID getId() { return id; }
    public String getOwnerName() { return ownerName; }
    public String getCurrency() { return currency; }
    public long getBalanceCents() { return balanceCents; }
    public Instant getCreatedAt() { return createdAt; }
    public void credit(long cents) { balanceCents = Math.addExact(balanceCents, cents); }
    public void debit(long cents) { if (cents > balanceCents) throw new IllegalArgumentException("insufficient funds"); balanceCents -= cents; }
}
