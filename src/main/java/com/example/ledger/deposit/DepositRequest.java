package com.example.ledger.deposit;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.UUID;

public record DepositRequest(@NotNull UUID accountId, @Positive long amountCents) {}
