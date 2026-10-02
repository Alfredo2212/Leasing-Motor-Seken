-- Shared COA tree color settings: 5 roots × levels 1–5 (level 5 = leaf)

CREATE TABLE coa_warna_settings (
    root_kode  VARCHAR(6)  NOT NULL,
    level      SMALLINT    NOT NULL,
    color_hex  VARCHAR(7)  NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_coa_warna_settings PRIMARY KEY (root_kode, level),
    CONSTRAINT ck_coa_warna_root CHECK (root_kode IN ('100000', '200000', '300000', '400000', '500000')),
    CONSTRAINT ck_coa_warna_level CHECK (level BETWEEN 1 AND 5),
    CONSTRAINT ck_coa_warna_hex CHECK (color_hex ~ '^#[0-9A-Fa-f]{6}$')
);

-- Default palette: darker at L1 → lighter at L5, distinct hue per root
INSERT INTO coa_warna_settings (root_kode, level, color_hex)
VALUES
    -- ASET (biru)
    ('100000', 1, '#0B3D91'),
    ('100000', 2, '#1A56B0'),
    ('100000', 3, '#2B6CB0'),
    ('100000', 4, '#3B82C4'),
    ('100000', 5, '#60A5D8'),
    -- KEWAJIBAN (oranye)
    ('200000', 1, '#9A3412'),
    ('200000', 2, '#C2410C'),
    ('200000', 3, '#EA580C'),
    ('200000', 4, '#F97316'),
    ('200000', 5, '#FB923C'),
    -- EKUITAS (hijau)
    ('300000', 1, '#14532D'),
    ('300000', 2, '#166534'),
    ('300000', 3, '#15803D'),
    ('300000', 4, '#16A34A'),
    ('300000', 5, '#4ADE80'),
    -- PENDAPATAN (cyan)
    ('400000', 1, '#0E7490'),
    ('400000', 2, '#0891B2'),
    ('400000', 3, '#06B6D4'),
    ('400000', 4, '#22D3EE'),
    ('400000', 5, '#67E8F9'),
    -- BEBAN (merah mawar)
    ('500000', 1, '#9F1239'),
    ('500000', 2, '#BE123C'),
    ('500000', 3, '#E11D48'),
    ('500000', 4, '#F43F5E'),
    ('500000', 5, '#FB7185')
ON CONFLICT (root_kode, level) DO NOTHING;
