package com.example.ledger.withdrawal;

import org.springframework.data.jpa.repository.JpaRepository;

public interface WithdrawalIdempotencyRepository extends JpaRepository<WithdrawalIdempotencyRecord, String> {}
