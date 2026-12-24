package com.example.ledger.history;

import java.util.List;

public record AccountHistoryPage(List<AccountHistoryItem> items, int page, int size, long totalItems, int totalPages, String type) {}
