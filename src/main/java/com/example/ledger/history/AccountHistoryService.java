package com.example.ledger.history;

import com.example.ledger.account.AccountRepository;
import com.example.ledger.common.LedgerException;
import com.example.ledger.transfer.LedgerEntry;
import com.example.ledger.transfer.LedgerEntryRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountHistoryService {
    private static final UUID DEPOSIT_CLEARING_ID=UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID PAYOUT_CLEARING_ID=UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final Set<String> TYPES=Set.of("DEPOSIT", "WITHDRAWAL", "TRANSFER");
    private final AccountRepository accounts;
    private final LedgerEntryRepository entries;
    public AccountHistoryService(AccountRepository accounts, LedgerEntryRepository entries) { this.accounts=accounts; this.entries=entries; }

    @Transactional(readOnly=true)
    public AccountHistoryPage getHistory(UUID accountId, int page, int size, String requestedType) {
        if (!accounts.existsById(accountId)) throw new LedgerException("ACCOUNT_NOT_FOUND", "Account not found", 404);
        if (page<0 || size<1 || size>100) throw new LedgerException("INVALID_PAGE", "Page must be zero or greater and size must be between 1 and 100", 400);
        String type=requestedType==null || requestedType.isBlank() ? null : requestedType.trim().toUpperCase(Locale.ROOT);
        if (type!=null && !TYPES.contains(type)) throw new LedgerException("INVALID_HISTORY_TYPE", "Type must be DEPOSIT, WITHDRAWAL, or TRANSFER", 400);
        List<LedgerEntry> accountEntries=entries.findByAccountIdOrderByCreatedAtDesc(accountId);
        Set<UUID> transactionIds=accountEntries.stream().map(LedgerEntry::getTransferId).collect(Collectors.toSet());
        Map<UUID,List<LedgerEntry>> grouped=transactionIds.isEmpty() ? Map.of() : entries.findByTransferIdIn(transactionIds).stream().collect(Collectors.groupingBy(LedgerEntry::getTransferId));
        List<AccountHistoryItem> filtered=new ArrayList<>();
        for (LedgerEntry entry : accountEntries) {
            AccountHistoryItem item=toItem(accountId, entry, grouped.getOrDefault(entry.getTransferId(), List.of()));
            if (type==null || type.equals(item.type())) filtered.add(item);
        }
        long total=filtered.size();
        long startLong=(long)page*size;
        int start=(int)Math.min(startLong,total);
        int end=(int)Math.min(startLong+size,total);
        int totalPages=(int)((total+size-1)/size);
        return new AccountHistoryPage(List.copyOf(filtered.subList(start,end)), page, size, total, totalPages, type);
    }

    private AccountHistoryItem toItem(UUID accountId, LedgerEntry entry, List<LedgerEntry> pair) {
        UUID counterparty=pair.stream().map(LedgerEntry::getAccountId).filter(id -> !id.equals(accountId)).findFirst().orElse(null);
        String type=entry.getTransactionType();
        if (type == null) {
            if (pair.stream().anyMatch(item -> item.getAccountId().equals(DEPOSIT_CLEARING_ID))) type="DEPOSIT";
            else if (pair.stream().anyMatch(item -> item.getAccountId().equals(PAYOUT_CLEARING_ID))) type="WITHDRAWAL";
            else type="TRANSFER";
        }
        if (DEPOSIT_CLEARING_ID.equals(counterparty) || PAYOUT_CLEARING_ID.equals(counterparty)) counterparty=null;
        return new AccountHistoryItem(entry.getTransferId(), type, entry.getDirection(), entry.getAmountCents(), entry.getCurrency(), counterparty, entry.getCreatedAt());
    }
}
