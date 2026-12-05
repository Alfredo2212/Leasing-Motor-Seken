-- Leaf COA boleh dipakai transaksi meski saldo nature menjadi negatif / tidak cukup.

ALTER TABLE chart_of_accounts
    ADD COLUMN IF NOT EXISTS is_transaksi_saldo_nol BOOLEAN NOT NULL DEFAULT FALSE;
