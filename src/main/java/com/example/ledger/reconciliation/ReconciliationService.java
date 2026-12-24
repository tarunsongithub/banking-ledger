package com.example.ledger.reconciliation;

import com.example.ledger.account.Account;
import com.example.ledger.account.AccountRepository;
import com.example.ledger.transfer.LedgerEntry;
import com.example.ledger.transfer.LedgerEntryRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReconciliationService {
    private final AccountRepository accounts;
    private final LedgerEntryRepository entries;
    public ReconciliationService(AccountRepository accounts, LedgerEntryRepository entries) { this.accounts=accounts; this.entries=entries; }

    @Transactional(readOnly=true)
    public ReconciliationResponse reconcile() {
        List<LedgerEntry> all=entries.findAll();
        List<ReconciliationIssue> issues=new ArrayList<>();
        Map<UUID,List<LedgerEntry>> transactions=all.stream().collect(Collectors.groupingBy(LedgerEntry::getTransferId));
        int balanced=0;
        for (var transaction : transactions.entrySet()) {
            List<LedgerEntry> lines=transaction.getValue();
            Map<String,Long> debits=new HashMap<>();
            Map<String,Long> credits=new HashMap<>();
            boolean invalidDirection=false;
            for (LedgerEntry line : lines) {
                Map<String,Long> side;
                if ("DEBIT".equals(line.getDirection())) side=debits;
                else if ("CREDIT".equals(line.getDirection())) side=credits;
                else { invalidDirection=true; continue; }
                side.merge(line.getCurrency(), line.getAmountCents(), Math::addExact);
            }
            boolean matches=lines.size()==2 && !invalidDirection && debits.equals(credits);
            if (matches) balanced++;
            else issues.add(new ReconciliationIssue("UNBALANCED_TRANSACTION", transaction.getKey(), null,
                "Transaction must contain balanced debit and credit entries for each currency."));
        }

        List<Account> accountList=accounts.findAll();
        Map<UUID,Long> ledgerBalances=new HashMap<>();
        var accountIds=accountList.stream().map(Account::getId).collect(Collectors.toSet());
        for (LedgerEntry entry : all) {
            if (!accountIds.contains(entry.getAccountId())) continue; // Clearing accounts are logical external accounts.
            long signed="CREDIT".equals(entry.getDirection()) ? entry.getAmountCents() : -entry.getAmountCents();
            ledgerBalances.merge(entry.getAccountId(), signed, Math::addExact);
        }
        int mismatches=0;
        for (Account account : accountList) {
            long ledgerBalance=ledgerBalances.getOrDefault(account.getId(), 0L);
            if (ledgerBalance!=account.getBalanceCents()) {
                mismatches++;
                issues.add(new ReconciliationIssue("ACCOUNT_BALANCE_MISMATCH", null, account.getId(),
                    "Stored balance does not match the account's ledger entries."));
            }
        }
        return new ReconciliationResponse(issues.isEmpty(), transactions.size(), balanced, accountList.size(), mismatches, List.copyOf(issues));
    }
}


