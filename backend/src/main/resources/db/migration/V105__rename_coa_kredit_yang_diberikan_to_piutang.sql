-- Rename display name COA: KREDIT YANG DIBERIKAN → PIUTANG
-- (130000 level 2, 131000 level 3)

UPDATE chart_of_accounts
SET nama = 'PIUTANG'
WHERE kode IN ('130000', '131000');
