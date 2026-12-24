package com.example.ledger.deposit;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DepositIdempotencyRepository extends JpaRepository<DepositIdempotencyRecord, String> {}
