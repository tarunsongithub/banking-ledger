package com.example.ledger.account;

import java.time.Instant;
import java.util.UUID;

public record AccountResponse(UUID id, String ownerName, String currency, long balanceCents, Instant createdAt) {
    public static AccountResponse from(Account a) { return new AccountResponse(a.getId(), a.getOwnerName(), a.getCurrency(), a.getBalanceCents(), a.getCreatedAt()); }
}
