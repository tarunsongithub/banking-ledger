package com.example.ledger.deposit;

import java.time.Instant;
import java.util.UUID;

public record DepositResponse(UUID depositId, UUID accountId, long amountCents, String currency, Instant createdAt, boolean replayed) {}
