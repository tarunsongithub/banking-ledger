package com.example.ledger.account;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CreateAccountRequest(@NotBlank String ownerName, @Pattern(regexp="[A-Z]{3}") String currency) {}
