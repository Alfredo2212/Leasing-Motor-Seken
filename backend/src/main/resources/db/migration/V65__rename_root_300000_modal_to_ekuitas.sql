-- Rename display name of root COA 300000: MODAL → EKUITAS
-- (root is locked in UI; rename via migration only)

UPDATE chart_of_accounts
SET nama = 'EKUITAS'
WHERE kode = '300000';
