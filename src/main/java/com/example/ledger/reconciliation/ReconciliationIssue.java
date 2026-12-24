package com.example.ledger.reconciliation;

import java.util.UUID;

public record ReconciliationIssue(String code, UUID transactionId, UUID accountId, String message) {}
