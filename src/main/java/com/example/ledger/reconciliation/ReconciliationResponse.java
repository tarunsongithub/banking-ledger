package com.example.ledger.reconciliation;

import java.util.List;

public record ReconciliationResponse(boolean healthy, int checkedTransactions, int balancedTransactions, int accountsChecked, int accountBalanceMismatches, List<ReconciliationIssue> issues) {}
