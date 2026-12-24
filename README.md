# Banking Ledger API

A learning project for a small money-transfer service. Built with Java 21, Spring Boot, Spring Data JPA, and PostgreSQL. Amounts use integer minor units (`amountCents`) to avoid floating-point rounding.

## Dashboard

These screenshots use fictional demo data from a local instance.

![Banking ledger dashboard overview](screenshots/dashboard-overview.png)

## Database setup (native PostgreSQL on Windows)

Install PostgreSQL 18 using the official Windows installer. During setup, choose a password for the PostgreSQL administrator account (`postgres`). Do not put that password in this project.

After installation, create the app's local database and login. From this project folder, run:

```powershell
& 'C:\Program Files\PostgreSQL\18\bin\psql.exe' -U postgres -d postgres -f .\setup-local-db.sql
```

Enter the `postgres` password when prompted. The project uses the local `ledger` database and the development-only `ledger` login defined in `setup-local-db.sql`. Change that password before using the database beyond local learning.

## Run the app

```powershell
Set-Location 'G:\banking-ledger'
$env:JAVA_HOME = 'G:\banking-ledger\tools\jdk21\jdk-21.0.13.1+2'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
.\tools\maven\apache-maven-3.10.3\bin\mvn.cmd spring-boot:run
```

Open `http://localhost:8080` for the web dashboard. It lists balances by currency and supports account creation, deposits, withdrawals, same-currency transfers, filtered account history, and reconciliation checks. The H2 local profile remains available if PostgreSQL is not running:

```powershell
.\tools\maven\apache-maven-3.10.3\bin\mvn.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

![Account cards and filtered transaction history](screenshots/accounts-and-history.png)

## API

- `GET /api/status` — service status
- `GET /api/accounts` — list accounts
- `POST /api/accounts` — create an account
- `GET /api/accounts/{id}` — read an account
- `GET /api/accounts/{id}/history` — paginated account activity; optional `type=DEPOSIT|WITHDRAWAL|TRANSFER`, `page`, and `size`
- `GET /api/reconciliation` — check ledger entry balance and account balance consistency
- `POST /api/deposits` — deposit cents into an account; requires an `Idempotency-Key` header
- `POST /api/withdrawals` — withdraw cents from an account; requires an `Idempotency-Key` header
- `POST /api/transfers` — transfer cents between accounts; requires an `Idempotency-Key` header

Example account request:

```json
{"ownerName":"Avery Chen","currency":"CAD"}
```

Example deposit request:

```json
{"accountId":"...","amountCents":1250}
```

A deposit writes two entries in one database transaction: a debit to a logical external clearing account and a credit to the customer account. A withdrawal debits the customer account and credits a payout-clearing account in the same transaction. Both operations reject insufficient funds where applicable and use idempotency keys to prevent duplicate changes.

![Deposit, withdrawal, and transfer forms](screenshots/ledger-operations.png)

Example transfer request:

```json
{"fromAccountId":"...","toAccountId":"...","amountCents":1250}
```

Transfers require both accounts to use the same currency and the source to have enough funds. Each transfer records a debit and credit in one database transaction.

## Tests and CI

Run the integration suite with the local JDK and Maven:

```powershell
.\tools\maven\apache-maven-3.10.3\bin\mvn.cmd test
```

Tests use an isolated in-memory H2 database. GitHub Actions runs the same suite on pushes and pull requests. The reconciliation endpoint checks that each transaction balances by currency and that each stored account balance matches its customer ledger entries. It cannot compare clearing-account totals with an outside bank because this demo has no external payment connection.

This is a portfolio learning service, not a real banking system.
