package com.example.ledger.transfer;

import java.time.Instant;
import java.util.UUID;

public record TransferResponse(UUID transferId, UUID fromAccountId, UUID toAccountId, long amountCents, String currency, Instant createdAt, boolean replayed) {}
