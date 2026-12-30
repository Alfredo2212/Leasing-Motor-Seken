-- Aktivasi lisensi modul add-on (kind=MODULE). Satu baris per token yang ditukar; baris terbaru
-- untuk satu paket di mesin ini yang berlaku. Token disimpan utuh dan tanda tangannya diperiksa
-- ulang saat dibaca. Tidak ikut factory wipe.
CREATE TABLE license_module_redeems (
    id            BIGSERIAL     PRIMARY KEY,
    paket         VARCHAR(32)   NOT NULL,
    machine_code  VARCHAR(25)   NOT NULL,
    nonce         VARCHAR(256)  NOT NULL,
    token         TEXT          NOT NULL,
    redeemed_at   TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_license_module_redeems_nonce UNIQUE (nonce)
);

CREATE INDEX idx_license_module_redeems_mesin ON license_module_redeems (machine_code, paket, id DESC);
