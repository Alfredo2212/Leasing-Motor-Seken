-- PHASE 15.2 — Master Laporan scope per user (Cabang §17).
-- Persist hanya 00X konkret; 000 = turunan UI (semua aktif tercentang).
-- Default migrasi: non-SA = HOME saja; SA = semua slot master_cabang.

CREATE TABLE user_laporan_scope (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT      NOT NULL,
    kode_cabang VARCHAR(3)  NOT NULL,
    CONSTRAINT fk_user_laporan_scope_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_laporan_scope_cabang
        FOREIGN KEY (kode_cabang) REFERENCES master_cabang (kode_cabang),
    CONSTRAINT uq_user_laporan_scope_user_cabang UNIQUE (user_id, kode_cabang),
    CONSTRAINT ck_user_laporan_scope_kode
        CHECK (kode_cabang ~ '^[0-9]{3}$' AND kode_cabang <> '000')
);

CREATE INDEX idx_user_laporan_scope_user ON user_laporan_scope (user_id);
CREATE INDEX idx_user_laporan_scope_cabang ON user_laporan_scope (kode_cabang);

-- Non-SA: HOME saja
INSERT INTO user_laporan_scope (user_id, kode_cabang)
SELECT u.id, u.home_branch
FROM users u
WHERE COALESCE(u.is_sa, FALSE) = FALSE
  AND u.home_branch IS NOT NULL
  AND EXISTS (SELECT 1 FROM master_cabang c WHERE c.kode_cabang = u.home_branch);

-- SA: semua slot cabang (innate 000)
INSERT INTO user_laporan_scope (user_id, kode_cabang)
SELECT u.id, c.kode_cabang
FROM users u
CROSS JOIN master_cabang c
WHERE COALESCE(u.is_sa, FALSE) = TRUE;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('phase_15_2_user_laporan_scope', 'V136')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
