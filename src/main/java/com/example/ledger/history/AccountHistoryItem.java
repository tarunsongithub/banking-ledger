package com.example.ledger.history;

import java.time.Instant;
import java.util.UUID;

public record AccountHistoryItem(UUID transactionId, String type, String direction, long amountCents, String currency, UUID counterpartyAccountId, Instant createdAt) {}
