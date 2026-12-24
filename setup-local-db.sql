-- For a local portfolio install only. This creates the app's database login and database.
CREATE ROLE ledger LOGIN PASSWORD 'ledger-dev-password';
CREATE DATABASE ledger OWNER ledger;
