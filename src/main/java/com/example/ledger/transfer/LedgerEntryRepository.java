package com.example.ledger.transfer;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long> {
    List<LedgerEntry> findByAccountIdOrderByCreatedAtDesc(UUID accountId);
    List<LedgerEntry> findByTransferId(UUID transferId);
    List<LedgerEntry> findByTransferIdIn(Collection<UUID> transferIds);
}
