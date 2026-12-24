package com.example.ledger.withdrawal;

import java.time.Instant;
import java.util.UUID;

public record WithdrawalResponse(UUID withdrawalId, UUID accountId, long amountCents, String currency, Instant createdAt, boolean replayed) {}
