-- PTP dibatalkan (bayar hanya via Teller). Bersihkan assign menu COLLECTION_PTP.
DELETE FROM user_menus WHERE menu_code = 'COLLECTION_PTP';
