package com.example.ledger.withdrawal;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.UUID;

public record WithdrawalRequest(@NotNull UUID accountId, @Positive long amountCents) {}
