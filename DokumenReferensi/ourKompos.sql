-- =====================================================================
-- bank_kompos_lengkap.sql  |  Schema + Seed + Kueri (jalankan sekali, berurutan)
-- =====================================================================

-- =====================================================================
-- schema.sql  |  Sistem Informasi Bank Kompos & Kas Digital RW
-- DBMS        : PostgreSQL 13+
-- Penyusun    : Rehan (Database Engineer)
-- Isi         : schema, 10 tabel, constraint, indeks, fungsi, trigger, view
-- =====================================================================

-- Opsional (RESET TOTAL, hapus komentar hanya saat development):
-- DROP SCHEMA IF EXISTS bank_kompos CASCADE;

CREATE SCHEMA IF NOT EXISTS bank_kompos;
SET search_path TO bank_kompos;

-- =====================================================================
-- 1. TABEL
-- Standar: PK = INTEGER GENERATED ALWAYS AS IDENTITY,
--          uang & berat = NUMERIC(10,2),
--          master = ON DELETE RESTRICT, detail transaksi = CASCADE.
-- =====================================================================

-- 1) users ------------------------------------------------------------
CREATE TABLE users (
    id            INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    no_rumah      VARCHAR(20)   UNIQUE,                 -- NULL diizinkan untuk Pengurus/Tim KKN
    nama_lengkap  VARCHAR(100)  NOT NULL,
    no_hp         VARCHAR(20)   NOT NULL UNIQUE,
    password_hash TEXT          NOT NULL,
    role          VARCHAR(20)   NOT NULL DEFAULT 'WARGA',
    qr_token      VARCHAR(64)   NOT NULL UNIQUE,
    saldo_diskon  NUMERIC(10,2) NOT NULL DEFAULT 0,     -- saldo Green Credit (Rp)
    created_at    TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_users_role
        CHECK (role IN ('WARGA', 'PENGURUS_RW')),
    CONSTRAINT chk_users_saldo_diskon
        CHECK (saldo_diskon >= 0),
    CONSTRAINT chk_users_warga_wajib_no_rumah
        CHECK (role <> 'WARGA' OR no_rumah IS NOT NULL)
);

-- 2) compost_batches ----------------------------------------------------
CREATE TABLE compost_batches (
    id                  INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    kode_batch          VARCHAR(30)   NOT NULL UNIQUE,
    status_proses       VARCHAR(20)   NOT NULL DEFAULT 'TERKUMPUL',
    total_organik_kg    NUMERIC(10,2) NOT NULL DEFAULT 0,
    hasil_panen_kg      NUMERIC(10,2) NOT NULL DEFAULT 0,
    sisa_curah_kg       NUMERIC(10,2) NOT NULL DEFAULT 0,
    tgl_mulai_fermentasi DATE,
    estimasi_panen      DATE,
    tgl_panen_aktual    DATE,
    CONSTRAINT chk_batch_status
        CHECK (status_proses IN ('TERKUMPUL', 'SEDANG_DIPROSES', 'SIAP_JUAL')),
    CONSTRAINT chk_batch_estimasi
        CHECK (estimasi_panen >= tgl_mulai_fermentasi),
    CONSTRAINT chk_batch_berat_nonneg
        CHECK (total_organik_kg >= 0 AND hasil_panen_kg >= 0 AND sisa_curah_kg >= 0),
    CONSTRAINT chk_batch_sisa_le_hasil
        CHECK (sisa_curah_kg <= hasil_panen_kg),
    CONSTRAINT chk_batch_panen_aktual
        CHECK (tgl_panen_aktual IS NULL OR tgl_panen_aktual >= tgl_mulai_fermentasi),
    -- konsistensi mesin status 3 fase (BR-06)
    CONSTRAINT chk_batch_fase_fermentasi
        CHECK (status_proses = 'TERKUMPUL' OR tgl_mulai_fermentasi IS NOT NULL),
    CONSTRAINT chk_batch_fase_siap_jual
        CHECK (status_proses <> 'SIAP_JUAL' OR tgl_panen_aktual IS NOT NULL)
);

-- 3) waste_deposits -----------------------------------------------------
CREATE TABLE waste_deposits (
    id                    INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    warga_id              INTEGER       NOT NULL,
    batch_id              INTEGER       NOT NULL,
    petugas_id            INTEGER       NOT NULL,
    berat_kg              NUMERIC(10,2) NOT NULL,
    kredit_diskon_didapat NUMERIC(10,2) NOT NULL DEFAULT 0,
    catatan_pilahan       TEXT,
    created_at            TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_deposit_warga
        FOREIGN KEY (warga_id)   REFERENCES users (id)           ON DELETE RESTRICT,
    CONSTRAINT fk_deposit_batch
        FOREIGN KEY (batch_id)   REFERENCES compost_batches (id) ON DELETE RESTRICT,
    CONSTRAINT fk_deposit_petugas
        FOREIGN KEY (petugas_id) REFERENCES users (id)           ON DELETE RESTRICT,
    CONSTRAINT chk_deposit_berat
        CHECK (berat_kg > 0),
    CONSTRAINT chk_deposit_kredit
        CHECK (kredit_diskon_didapat >= 0)
);

-- 4) compost_products ---------------------------------------------------
CREATE TABLE compost_products (
    id                   INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nama_produk          VARCHAR(100)  NOT NULL UNIQUE,
    berat_kemasan_kg     NUMERIC(5,2)  NOT NULL,
    harga_normal         NUMERIC(10,2) NOT NULL,
    harga_dasar_penyetor NUMERIC(10,2) NOT NULL,        -- batas harga terendah (BR-05)
    stok_kemasan         INTEGER       NOT NULL DEFAULT 0,
    is_active            BOOLEAN       NOT NULL DEFAULT TRUE,
    CONSTRAINT chk_product_berat
        CHECK (berat_kemasan_kg > 0),
    CONSTRAINT chk_product_harga
        CHECK (harga_normal > harga_dasar_penyetor),
    CONSTRAINT chk_product_harga_dasar
        CHECK (harga_dasar_penyetor >= 0),
    CONSTRAINT chk_product_stok
        CHECK (stok_kemasan >= 0)
);

-- 5) packaging_logs -----------------------------------------------------
CREATE TABLE packaging_logs (
    id                  INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    batch_id            INTEGER       NOT NULL,
    product_id          INTEGER       NOT NULL,
    curah_terpakai_kg   NUMERIC(10,2) NOT NULL,
    jumlah_kemasan_jadi INTEGER       NOT NULL,
    created_at          TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_packaging_batch
        FOREIGN KEY (batch_id)   REFERENCES compost_batches (id)  ON DELETE RESTRICT,
    CONSTRAINT fk_packaging_product
        FOREIGN KEY (product_id) REFERENCES compost_products (id) ON DELETE RESTRICT,
    CONSTRAINT chk_packaging_curah
        CHECK (curah_terpakai_kg > 0),
    CONSTRAINT chk_packaging_jumlah
        CHECK (jumlah_kemasan_jadi > 0)
);

-- 6) orders -------------------------------------------------------------
CREATE TABLE orders (
    id              INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nomor_invoice   VARCHAR(30)   NOT NULL UNIQUE,
    warga_id        INTEGER       NOT NULL,
    subtotal_normal NUMERIC(10,2) NOT NULL,
    diskon_terpakai NUMERIC(10,2) NOT NULL DEFAULT 0,
    total_bayar     NUMERIC(10,2) NOT NULL,
    metode_bayar    VARCHAR(10)   NOT NULL,
    status_pesanan  VARCHAR(20)   NOT NULL DEFAULT 'MENUNGGU_BAYAR',
    created_at      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    paid_at         TIMESTAMP,
    CONSTRAINT fk_orders_warga
        FOREIGN KEY (warga_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT chk_orders_metode
        CHECK (metode_bayar IN ('TUNAI', 'QRIS')),
    CONSTRAINT chk_orders_status
        CHECK (status_pesanan IN ('MENUNGGU_BAYAR', 'LUNAS', 'DIAMBIL', 'DIBATALKAN')),
    CONSTRAINT chk_orders_nominal
        CHECK (subtotal_normal >= 0
           AND diskon_terpakai >= 0
           AND diskon_terpakai <= subtotal_normal
           AND total_bayar = subtotal_normal - diskon_terpakai),
    CONSTRAINT chk_orders_paid_at
        CHECK (status_pesanan NOT IN ('LUNAS', 'DIAMBIL') OR paid_at IS NOT NULL)
);

-- 7) order_items (detail transaksi: Composite PK + CASCADE) ---------------
CREATE TABLE order_items (
    order_id              INTEGER       NOT NULL,
    product_id            INTEGER       NOT NULL,
    qty                   INTEGER       NOT NULL,
    snapshot_harga_normal NUMERIC(10,2) NOT NULL,
    snapshot_harga_deal   NUMERIC(10,2) NOT NULL,
    CONSTRAINT pk_order_items
        PRIMARY KEY (order_id, product_id),
    CONSTRAINT fk_items_order
        FOREIGN KEY (order_id)   REFERENCES orders (id)           ON DELETE CASCADE,
    CONSTRAINT fk_items_product
        FOREIGN KEY (product_id) REFERENCES compost_products (id) ON DELETE RESTRICT,
    CONSTRAINT chk_items_qty
        CHECK (qty > 0),
    CONSTRAINT chk_items_harga
        CHECK (snapshot_harga_normal >= 0
           AND snapshot_harga_deal >= 0
           AND snapshot_harga_deal <= snapshot_harga_normal)
);

-- 8) rw_cash_ledger -----------------------------------------------------
CREATE TABLE rw_cash_ledger (
    id          INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id    INTEGER,                                -- NULL untuk non-penjualan
    tipe_mutasi VARCHAR(10)   NOT NULL,
    kategori    VARCHAR(30)   NOT NULL,
    nominal     NUMERIC(10,2) NOT NULL,
    keterangan  TEXT,
    created_by  INTEGER       NOT NULL,
    created_at  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_ledger_order
        FOREIGN KEY (order_id)   REFERENCES orders (id) ON DELETE RESTRICT,
    CONSTRAINT fk_ledger_creator
        FOREIGN KEY (created_by) REFERENCES users (id)  ON DELETE RESTRICT,
    CONSTRAINT chk_ledger_tipe
        CHECK (tipe_mutasi IN ('MASUK', 'KELUAR')),
    CONSTRAINT chk_ledger_nominal
        CHECK (nominal > 0),
    CONSTRAINT chk_ledger_kategori
        CHECK (kategori IN ('PENJUALAN_KOMPOS', 'KAS_AWAL', 'PEMBELIAN_BAHAN',
                            'PERLENGKAPAN', 'OPERASIONAL', 'LAINNYA')),
    CONSTRAINT chk_ledger_penjualan
        CHECK (kategori <> 'PENJUALAN_KOMPOS'
               OR (tipe_mutasi = 'MASUK' AND order_id IS NOT NULL))
);

-- 9) ai_knowledge_base --------------------------------------------------
CREATE TABLE ai_knowledge_base (
    id                  INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    kategori_topik      VARCHAR(50) NOT NULL,
    pertanyaan_referensi TEXT       NOT NULL,
    konten_sop          TEXT        NOT NULL,
    is_active           BOOLEAN     NOT NULL DEFAULT TRUE,
    updated_at          TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 10) ai_chat_logs ------------------------------------------------------
CREATE TABLE ai_chat_logs (
    id           INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    warga_id     INTEGER   NOT NULL,
    prompt_warga TEXT      NOT NULL,
    respons_ai   TEXT      NOT NULL,
    created_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_chatlog_warga
        FOREIGN KEY (warga_id) REFERENCES users (id) ON DELETE RESTRICT
);

-- =====================================================================
-- 2. INDEKS
-- =====================================================================
-- Indeks wajib (sesuai spesifikasi)
CREATE INDEX idx_waste_deposits_warga     ON waste_deposits (warga_id);
CREATE INDEX idx_orders_warga_status      ON orders (warga_id, status_pesanan);
CREATE INDEX idx_compost_batches_status   ON compost_batches (status_proses);
CREATE INDEX idx_rw_cash_ledger_created   ON rw_cash_ledger (created_at);

-- Indeks pendukung FK / pelaporan
CREATE INDEX idx_waste_deposits_batch     ON waste_deposits (batch_id);
CREATE INDEX idx_waste_deposits_created   ON waste_deposits (created_at);
CREATE INDEX idx_packaging_logs_batch     ON packaging_logs (batch_id);
CREATE INDEX idx_packaging_logs_product   ON packaging_logs (product_id);
CREATE INDEX idx_order_items_product      ON order_items (product_id);
CREATE INDEX idx_rw_cash_ledger_order     ON rw_cash_ledger (order_id);
CREATE INDEX idx_ai_chat_logs_warga       ON ai_chat_logs (warga_id, created_at);

-- Aturan integritas tambahan:
-- (a) hanya satu batch berstatus TERKUMPUL pada satu waktu
CREATE UNIQUE INDEX uq_batch_terkumpul_aktif
    ON compost_batches ((1)) WHERE status_proses = 'TERKUMPUL';
-- (b) satu pesanan hanya boleh dijurnal satu kali sebagai pemasukan (BR-07)
CREATE UNIQUE INDEX uq_ledger_penjualan_per_order
    ON rw_cash_ledger (order_id)
    WHERE tipe_mutasi = 'MASUK' AND kategori = 'PENJUALAN_KOMPOS';

-- =====================================================================
-- 3. FUNGSI & TRIGGER
-- =====================================================================

-- Rasio Green Credit (BR-03): Rp per 1 kg organik. Ubah dengan
-- CREATE OR REPLACE FUNCTION bila admin ingin mengubah rasio.
-- Riwayat tidak berubah karena nilai kredit tersimpan di waste_deposits.
CREATE OR REPLACE FUNCTION fn_rasio_green_credit()
RETURNS NUMERIC(10,2)
LANGUAGE sql STABLE AS $$ SELECT 1000.00::NUMERIC(10,2) $$;

-- Perbarui updated_at pada knowledge base
CREATE OR REPLACE FUNCTION fn_set_updated_at()
RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
    NEW.updated_at := CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_kb_updated_at
    BEFORE UPDATE ON ai_knowledge_base
    FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();

-- Validasi peran pada setoran (BR-02): penyetor = WARGA, pencatat = PENGURUS_RW
CREATE OR REPLACE FUNCTION fn_validasi_setoran()
RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM users WHERE id = NEW.warga_id AND role = 'WARGA') THEN
        RAISE EXCEPTION 'warga_id % bukan pengguna dengan role WARGA', NEW.warga_id;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM users WHERE id = NEW.petugas_id AND role = 'PENGURUS_RW') THEN
        RAISE EXCEPTION 'petugas_id % bukan pengguna dengan role PENGURUS_RW', NEW.petugas_id;
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_validasi_setoran
    BEFORE INSERT OR UPDATE OF warga_id, petugas_id ON waste_deposits
    FOR EACH ROW EXECUTE FUNCTION fn_validasi_setoran();

-- =====================================================================
-- 4. VIEW
-- =====================================================================

-- Rekap tonase 3 fase dalam satu baris (agregasi kondisional FILTER)
-- Terkumpul/Diproses = total_organik_kg; Siap Jual = sisa_curah_kg (stok curah belum dikemas)
CREATE OR REPLACE VIEW v_ringkasan_siklus_kompos AS
SELECT
    COALESCE(SUM(total_organik_kg) FILTER (WHERE status_proses = 'TERKUMPUL'), 0)::NUMERIC(10,2)
        AS terkumpul_kg,
    COALESCE(SUM(total_organik_kg) FILTER (WHERE status_proses = 'SEDANG_DIPROSES'), 0)::NUMERIC(10,2)
        AS sedang_diproses_kg,
    COALESCE(SUM(sisa_curah_kg)    FILTER (WHERE status_proses = 'SIAP_JUAL'), 0)::NUMERIC(10,2)
        AS siap_jual_curah_kg,
    COALESCE(SUM(hasil_panen_kg)   FILTER (WHERE status_proses = 'SIAP_JUAL'), 0)::NUMERIC(10,2)
        AS total_hasil_panen_kg,
    (SELECT COALESCE(SUM(stok_kemasan), 0) FROM compost_products WHERE is_active)::INTEGER
        AS stok_kemasan_total
FROM compost_batches;

-- Saldo Buku Kas RW
CREATE OR REPLACE VIEW v_saldo_kas_rw AS
SELECT
    COALESCE(SUM(nominal) FILTER (WHERE tipe_mutasi = 'MASUK'),  0)::NUMERIC(10,2) AS total_masuk,
    COALESCE(SUM(nominal) FILTER (WHERE tipe_mutasi = 'KELUAR'), 0)::NUMERIC(10,2) AS total_keluar,
    (COALESCE(SUM(nominal) FILTER (WHERE tipe_mutasi = 'MASUK'),  0)
   - COALESCE(SUM(nominal) FILTER (WHERE tipe_mutasi = 'KELUAR'), 0))::NUMERIC(10,2) AS saldo_kas
FROM rw_cash_ledger;

-- Panel Transparansi RW (BR-08): tonase bulan berjalan, total, dan saldo kas
CREATE OR REPLACE VIEW v_transparansi_rw AS
SELECT
    COALESCE((SELECT SUM(berat_kg) FROM waste_deposits
              WHERE created_at >= date_trunc('month', CURRENT_TIMESTAMP)), 0)::NUMERIC(10,2)
        AS organik_bulan_ini_kg,
    COALESCE((SELECT SUM(berat_kg) FROM waste_deposits), 0)::NUMERIC(10,2)
        AS organik_total_kg,
    (SELECT saldo_kas FROM v_saldo_kas_rw) AS saldo_kas_rw;

-- Total setoran & status partisipasi per warga (profil, beranda, konteks chatbot)
CREATE OR REPLACE VIEW v_partisipasi_warga AS
SELECT
    u.id AS warga_id,
    u.no_rumah,
    u.nama_lengkap,
    u.saldo_diskon,
    COALESCE(SUM(wd.berat_kg), 0)::NUMERIC(10,2) AS total_setor_kg,
    COUNT(wd.id)                                  AS jumlah_setoran,
    CASE WHEN COUNT(wd.id) > 0 THEN 'Penyetor Aktif'
         ELSE 'Belum Pernah Setor' END            AS status_partisipasi
FROM users u
LEFT JOIN waste_deposits wd ON wd.warga_id = u.id
WHERE u.role = 'WARGA'
GROUP BY u.id, u.no_rumah, u.nama_lengkap, u.saldo_diskon;

-- Target Edukasi KKN: warga yang belum pernah menyetor
CREATE OR REPLACE VIEW v_target_edukasi_kkn AS
SELECT u.id, u.no_rumah, u.nama_lengkap, u.no_hp
FROM users u
LEFT JOIN waste_deposits wd ON wd.warga_id = u.id
WHERE u.role = 'WARGA'
  AND wd.id IS NULL;


-- =====================================================================
-- seed.sql  |  Data awal Bank Kompos & Kas Digital RW
-- Jalankan SETELAH schema.sql. Semua relasi memakai kunci alami
-- (no_hp, no_rumah, kode_batch, nomor_invoice) sehingga tidak bergantung ID.
-- Seluruh angka saling konsisten (lihat queries.sql bagian sanity check).
-- =====================================================================
SET search_path TO bank_kompos;

BEGIN;

-- ---------------------------------------------------------------------
-- 1) USERS  (password_hash = PLACEHOLDER; ganti dengan hash BCrypt asli,
--    atau daftar ulang lewat POST /api/auth/register)
-- saldo_diskon sudah berupa saldo AKHIR (kredit setoran - diskon terpakai)
-- ---------------------------------------------------------------------
INSERT INTO users (no_rumah, nama_lengkap, no_hp, password_hash, role, qr_token, saldo_diskon, created_at) VALUES
(NULL,  'Pengurus RW 01',   '081200000001', '$2a$10$GANTI_DENGAN_HASH_BCRYPT_ASLI', 'PENGURUS_RW', 'QR-PGR-0001-7F3A9C21', 0,        '2026-09-01 08:00:00'),
(NULL,  'Tim KKN Bendahara','081200000002', '$2a$10$GANTI_DENGAN_HASH_BCRYPT_ASLI', 'PENGURUS_RW', 'QR-PGR-0002-B84D10E5', 0,        '2026-09-01 08:05:00'),
('A-01','Budi Santoso',      '081200000011', '$2a$10$GANTI_DENGAN_HASH_BCRYPT_ASLI', 'WARGA',       'QR-WRG-A01-5C92E7D1', 60000.00, '2026-09-02 09:00:00'),
('A-02','Siti Rahmawati',    '081200000012', '$2a$10$GANTI_DENGAN_HASH_BCRYPT_ASLI', 'WARGA',       'QR-WRG-A02-91AB34F6', 50000.00, '2026-09-02 09:10:00'),
('B-05','Ahmad Fauzi',       '081200000013', '$2a$10$GANTI_DENGAN_HASH_BCRYPT_ASLI', 'WARGA',       'QR-WRG-B05-0D7E58A3', 40000.00, '2026-09-03 10:00:00'),
('B-07','Dewi Lestari',      '081200000014', '$2a$10$GANTI_DENGAN_HASH_BCRYPT_ASLI', 'WARGA',       'QR-WRG-B07-C3F1296B', 27500.00, '2026-09-03 10:20:00'),
('C-03','Hendra Wijaya',     '081200000015', '$2a$10$GANTI_DENGAN_HASH_BCRYPT_ASLI', 'WARGA',       'QR-WRG-C03-48E0B7D9', 0,        '2026-09-04 11:00:00'),
('C-09','Lestari Ningsih',   '081200000016', '$2a$10$GANTI_DENGAN_HASH_BCRYPT_ASLI', 'WARGA',       'QR-WRG-C09-E26A81C4', 0,        '2026-09-04 11:30:00');

-- ---------------------------------------------------------------------
-- 2) COMPOST_BATCHES (3 fase; hanya satu batch TERKUMPUL)
-- ---------------------------------------------------------------------
INSERT INTO compost_batches
 (kode_batch, status_proses, total_organik_kg, hasil_panen_kg, sisa_curah_kg,
  tgl_mulai_fermentasi, estimasi_panen, tgl_panen_aktual) VALUES
-- penyusutan 120 -> 66 kg (45%), terpakai kemas 50 kg, sisa 16 kg
('BATCH-2026-001', 'SIAP_JUAL',       120.00, 66.00, 16.00, '2026-09-21', '2026-10-12', '2026-10-14'),
('BATCH-2026-002', 'SEDANG_DIPROSES',  80.00,  0.00,  0.00, '2026-11-10', '2026-12-01', NULL),
('BATCH-2026-003', 'TERKUMPUL',        22.50,  0.00,  0.00, NULL,          NULL,         NULL);

-- ---------------------------------------------------------------------
-- 3) WASTE_DEPOSITS  (kredit = berat x fn_rasio_green_credit())
-- Total per batch: 001 = 120.00 | 002 = 80.00 | 003 = 22.50
-- ---------------------------------------------------------------------
INSERT INTO waste_deposits
 (warga_id, batch_id, petugas_id, berat_kg, kredit_diskon_didapat, catatan_pilahan, created_at)
SELECT w.id, b.id, p.id, v.berat, v.berat * fn_rasio_green_credit(), v.catatan, v.ts::TIMESTAMP
FROM (VALUES
  ('A-01','BATCH-2026-001', 25.00, 'Sisa sayur dan kulit buah',          '2026-09-05 08:15:00'),
  ('A-02','BATCH-2026-001', 30.00, 'Sisa sayur, ampas kopi',             '2026-09-08 08:30:00'),
  ('B-05','BATCH-2026-001', 20.00, 'Daun kering pekarangan',             '2026-09-12 07:50:00'),
  ('B-07','BATCH-2026-001', 15.00, 'Kulit buah dan ampas teh',           '2026-09-15 08:05:00'),
  ('A-01','BATCH-2026-001', 30.00, 'Sisa sayur',                         '2026-09-18 08:20:00'),
  ('A-02','BATCH-2026-002', 25.00, 'Sisa sayur dan kulit buah',          '2026-10-20 08:10:00'),
  ('B-05','BATCH-2026-002', 30.00, 'Daun kering dan sisa sayur',         '2026-10-27 08:25:00'),
  ('A-01','BATCH-2026-002', 25.00, 'Kulit buah, ampas kopi',             '2026-11-05 08:00:00'),
  ('B-07','BATCH-2026-003', 12.50, 'Sisa sayur',                         '2026-11-22 08:15:00'),
  ('A-02','BATCH-2026-003', 10.00, 'Ampas teh dan kulit buah',           '2026-11-28 08:30:00')
) AS v(no_rumah, kode_batch, berat, catatan, ts)
JOIN users w            ON w.no_rumah = v.no_rumah
JOIN compost_batches b  ON b.kode_batch = v.kode_batch
CROSS JOIN (SELECT id FROM users WHERE no_hp = '081200000001') p;

-- ---------------------------------------------------------------------
-- 4) COMPOST_PRODUCTS
-- stok_kemasan = STOK AKHIR (dikemas - terjual lunas):
--   2 kg : 10 - 2 = 8  | 5 kg : 6 - 3 = 3
-- ---------------------------------------------------------------------
INSERT INTO compost_products
 (nama_produk, berat_kemasan_kg, harga_normal, harga_dasar_penyetor, stok_kemasan, is_active) VALUES
('Kompos Organik 2 kg', 2.00, 15000.00, 10000.00, 8, TRUE),
('Kompos Organik 5 kg', 5.00, 30000.00, 20000.00, 3, TRUE);

-- ---------------------------------------------------------------------
-- 5) PACKAGING_LOGS  (batch 001: 20 kg + 30 kg = 50 kg)
-- ---------------------------------------------------------------------
INSERT INTO packaging_logs (batch_id, product_id, curah_terpakai_kg, jumlah_kemasan_jadi, created_at)
SELECT b.id, p.id, v.curah, v.jumlah, v.ts::TIMESTAMP
FROM (VALUES
  ('BATCH-2026-001', 'Kompos Organik 2 kg', 20.00, 10, '2026-10-15 10:00:00'),
  ('BATCH-2026-001', 'Kompos Organik 5 kg', 30.00,  6, '2026-10-15 10:30:00')
) AS v(kode_batch, nama_produk, curah, jumlah, ts)
JOIN compost_batches b  ON b.kode_batch = v.kode_batch
JOIN compost_products p ON p.nama_produk = v.nama_produk;

-- ---------------------------------------------------------------------
-- 6) ORDERS
-- Diskon per item maks = harga_normal - harga_dasar_penyetor
-- O5 DIBATALKAN: saldo sudah di-refund, jadi tidak mengurangi saldo_diskon
-- ---------------------------------------------------------------------
INSERT INTO orders
 (nomor_invoice, warga_id, subtotal_normal, diskon_terpakai, total_bayar,
  metode_bayar, status_pesanan, created_at, paid_at)
SELECT v.inv, w.id, v.subtotal, v.diskon, v.total, v.metode, v.status,
       v.created::TIMESTAMP, v.paid::TIMESTAMP
FROM (VALUES
  ('INV-20261020-001','A-01', 60000.00, 20000.00, 40000.00, 'QRIS',  'DIAMBIL',        '2026-10-20 09:00:00', '2026-10-20 09:10:00'),
  ('INV-20261025-001','A-02', 45000.00, 15000.00, 30000.00, 'TUNAI', 'LUNAS',          '2026-10-25 09:00:00', '2026-10-25 09:20:00'),
  ('INV-20261102-001','C-03', 15000.00,     0.00, 15000.00, 'TUNAI', 'LUNAS',          '2026-11-02 10:00:00', '2026-11-02 10:15:00'),
  ('INV-20261115-001','B-07', 15000.00,  5000.00, 10000.00, 'TUNAI', 'DIBATALKAN',     '2026-11-15 09:30:00', NULL),
  ('INV-20261128-001','B-05', 30000.00, 10000.00, 20000.00, 'QRIS',  'MENUNGGU_BAYAR', '2026-11-28 15:00:00', NULL)
) AS v(inv, no_rumah, subtotal, diskon, total, metode, status, created, paid)
JOIN users w ON w.no_rumah = v.no_rumah;

-- ---------------------------------------------------------------------
-- 7) ORDER_ITEMS
-- ---------------------------------------------------------------------
INSERT INTO order_items (order_id, product_id, qty, snapshot_harga_normal, snapshot_harga_deal)
SELECT o.id, p.id, v.qty, v.normal, v.deal
FROM (VALUES
  ('INV-20261020-001','Kompos Organik 5 kg', 2, 30000.00, 20000.00),
  ('INV-20261025-001','Kompos Organik 2 kg', 1, 15000.00, 10000.00),
  ('INV-20261025-001','Kompos Organik 5 kg', 1, 30000.00, 20000.00),
  ('INV-20261102-001','Kompos Organik 2 kg', 1, 15000.00, 15000.00),
  ('INV-20261115-001','Kompos Organik 2 kg', 1, 15000.00, 10000.00),
  ('INV-20261128-001','Kompos Organik 5 kg', 1, 30000.00, 20000.00)
) AS v(inv, nama_produk, qty, normal, deal)
JOIN orders o           ON o.nomor_invoice = v.inv
JOIN compost_products p ON p.nama_produk = v.nama_produk;

-- ---------------------------------------------------------------------
-- 8) RW_CASH_LEDGER
-- Masuk : 150.000 + (40.000 + 30.000 + 15.000) = 235.000
-- Keluar: 25.000 + 20.000 + 30.000 + 25.000    = 100.000
-- Saldo : 135.000
-- ---------------------------------------------------------------------
INSERT INTO rw_cash_ledger (order_id, tipe_mutasi, kategori, nominal, keterangan, created_by, created_at)
SELECT o.id, v.tipe, v.kategori, v.nominal, v.ket, u.id, v.ts::TIMESTAMP
FROM (VALUES
  (NULL,               'MASUK',  'KAS_AWAL',         150000.00, 'Modal awal kas Bank Kompos RW',          '081200000002', '2026-09-01 09:00:00'),
  (NULL,               'KELUAR', 'PEMBELIAN_BAHAN',   25000.00, 'Beli EM4 untuk fermentasi batch 001',    '081200000002', '2026-09-20 10:00:00'),
  (NULL,               'KELUAR', 'PEMBELIAN_BAHAN',   20000.00, 'Beli dedak',                             '081200000002', '2026-09-20 10:15:00'),
  (NULL,               'KELUAR', 'PERLENGKAPAN',      30000.00, 'Beli karung kemasan',                    '081200000002', '2026-10-15 09:00:00'),
  ('INV-20261020-001', 'MASUK',  'PENJUALAN_KOMPOS',   40000.00, 'Pembayaran QRIS INV-20261020-001',       '081200000001', '2026-10-20 09:10:00'),
  ('INV-20261025-001', 'MASUK',  'PENJUALAN_KOMPOS',   30000.00, 'Pembayaran tunai INV-20261025-001',      '081200000001', '2026-10-25 09:20:00'),
  ('INV-20261102-001', 'MASUK',  'PENJUALAN_KOMPOS',   15000.00, 'Pembayaran tunai INV-20261102-001',      '081200000001', '2026-11-02 10:15:00'),
  (NULL,               'KELUAR', 'PEMBELIAN_BAHAN',   25000.00, 'Beli EM4 untuk fermentasi batch 002',    '081200000002', '2026-11-10 10:00:00')
) AS v(inv, tipe, kategori, nominal, ket, hp_pencatat, ts)
LEFT JOIN orders o ON o.nomor_invoice = v.inv
JOIN users u       ON u.no_hp = v.hp_pencatat;

-- ---------------------------------------------------------------------
-- 9) AI_KNOWLEDGE_BASE (isi awal; Tasya melengkapi/merevisi lewat aplikasi)
-- ---------------------------------------------------------------------
INSERT INTO ai_knowledge_base (kategori_topik, pertanyaan_referensi, konten_sop) VALUES
('SOP_PILAH',
 'Sampah apa saja yang boleh disetor?',
 'Yang diterima hanya sampah organik layak kompos: sisa sayuran, kulit buah, daun kering, ampas kopi dan ampas teh. Yang ditolak: sampah anorganik (plastik, kaca, logam), minyak jelantah, dan tulang keras.'),
('SOP_PILAH',
 'Bolehkah kulit durian dan tulang disetor?',
 'Tulang keras ditolak karena sulit terurai. Kulit durian bukan bagian dari daftar yang diterima, sehingga sebaiknya tidak disetor kecuali pengurus RW menetapkan lain. Pastikan sampah sudah dipisah dari plastik dan minyak.'),
('GREEN_CREDIT',
 'Bagaimana cara mendapat diskon kompos?',
 'Setiap 1 kg sampah organik yang disetor dikonversi menjadi 1.000 rupiah Green Credit (rasio dapat diubah admin). Saldo dipakai otomatis sebagai potongan harga saat membeli kompos.'),
('ATURAN_HARGA',
 'Berapa maksimal potongan harga kompos?',
 'Setiap kemasan punya harga normal dan harga dasar penyetor. Potongan maksimal per kemasan adalah selisih keduanya dan dibatasi oleh saldo Green Credit. Warga yang belum pernah menyetor membayar harga normal. Kompos tidak dibagikan gratis agar kas RW tetap berputar.'),
('PEMBAYARAN',
 'Bagaimana cara membayar pesanan kompos?',
 'Pesanan berstatus Menunggu Bayar sampai pembayaran Tunai atau QRIS diverifikasi Pengurus RW. Setelah Lunas, stok berkurang otomatis dan pesanan siap diambil. Jika pesanan dibatalkan sebelum lunas, saldo Green Credit dikembalikan.'),
('SIKLUS_KOMPOS',
 'Berapa lama kompos jadi?',
 'Siklus kompos ada 3 fase: Terkumpul, Sedang Diproses (fermentasi sekitar 21 sampai 30 hari), dan Sudah Jadi Kompos. Setelah matang, bahan menyusut sekitar 40 sampai 50 persen.'),
('PANDUAN_TANAMAN',
 'Takaran kompos untuk tanaman cabai?',
 'Panduan umum: campurkan kompos dengan tanah perbandingan sekitar 1:2 untuk media pot atau polybag, atau beri sekitar 250 sampai 500 gram per tanaman. Beri kompos secara berkala dan jangan menumpuk menempel di batang. (Konten dapat direvisi tim KKN.)'),
('TRANSPARANSI',
 'Di mana saya bisa melihat kas RW?',
 'Seluruh warga dapat melihat total tonase sampah organik RW dan rekap saldo kas masuk serta keluar secara real-time pada beranda aplikasi dan menu Buku Kas.');

-- ---------------------------------------------------------------------
-- 10) AI_CHAT_LOGS (contoh)
-- ---------------------------------------------------------------------
INSERT INTO ai_chat_logs (warga_id, prompt_warga, respons_ai, created_at)
SELECT u.id, v.prompt, v.respons, v.ts::TIMESTAMP
FROM (VALUES
  ('A-01', 'Cara dapat diskon kompos?',
          'Setiap 1 kg sampah organik yang Anda setor menjadi Rp1.000 Green Credit yang otomatis memotong harga kompos.',
          '2026-10-18 19:00:00'),
  ('C-03', 'Bolehkah minyak jelantah disetor?',
          'Maaf, minyak jelantah ditolak. Bank Kompos hanya menerima sampah organik layak kompos.',
          '2026-10-30 20:15:00')
) AS v(no_rumah, prompt, respons, ts)
JOIN users u ON u.no_rumah = v.no_rumah;

COMMIT;


-- =====================================================================
-- queries.sql  |  Kueri analitik & uji konsistensi data
-- =====================================================================
SET search_path TO bank_kompos;

-- ---------------------------------------------------------------------
-- A. KUERI ANALITIK
-- ---------------------------------------------------------------------

-- A1. Rekap tonase 3 fase (satu baris)
SELECT * FROM v_ringkasan_siklus_kompos;

-- A2. Target edukasi KKN: warga yang belum pernah menyetor (LEFT JOIN + IS NULL)
SELECT u.no_rumah, u.nama_lengkap, u.no_hp
FROM users u
LEFT JOIN waste_deposits wd ON wd.warga_id = u.id
WHERE u.role = 'WARGA' AND wd.id IS NULL
ORDER BY u.no_rumah;

-- A3. Panel transparansi RW (tonase bulan ini + saldo kas)
SELECT * FROM v_transparansi_rw;

-- A4. Buku kas: mutasi kronologis dengan saldo berjalan
SELECT l.created_at, l.tipe_mutasi, l.kategori, l.nominal, l.keterangan,
       SUM(CASE WHEN l.tipe_mutasi = 'MASUK' THEN l.nominal ELSE -l.nominal END)
           OVER (ORDER BY l.created_at, l.id) AS saldo_berjalan
FROM rw_cash_ledger l
ORDER BY l.created_at, l.id;

-- A5. Peringkat penyetor (leaderboard)
SELECT no_rumah, nama_lengkap, total_setor_kg, jumlah_setoran, saldo_diskon, status_partisipasi
FROM v_partisipasi_warga
ORDER BY total_setor_kg DESC;

-- A6. Tonase setoran per bulan
SELECT date_trunc('month', created_at)::DATE AS bulan,
       SUM(berat_kg)                         AS total_kg,
       COUNT(DISTINCT warga_id)              AS jumlah_penyetor
FROM waste_deposits
GROUP BY 1
ORDER BY 1;

-- A7. Hitung mundur panen batch yang sedang diproses
SELECT kode_batch, tgl_mulai_fermentasi, estimasi_panen,
       (estimasi_panen - CURRENT_DATE) AS sisa_hari
FROM compost_batches
WHERE status_proses = 'SEDANG_DIPROSES';

-- A8. Rasio penyusutan batch yang sudah panen (%)
SELECT kode_batch, total_organik_kg, hasil_panen_kg,
       ROUND((1 - hasil_panen_kg / NULLIF(total_organik_kg, 0)) * 100, 2) AS penyusutan_persen
FROM compost_batches
WHERE status_proses = 'SIAP_JUAL';

-- A9. Simulasi harga personal untuk warga tertentu (ganti no_rumah)
--     diskon per item = LEAST(harga_normal - harga_dasar, saldo tersisa), dihitung kumulatif
SELECT p.nama_produk, p.harga_normal, p.harga_dasar_penyetor,
       LEAST(p.harga_normal - p.harga_dasar_penyetor, u.saldo_diskon) AS potongan_per_kemasan_maks,
       p.harga_normal - LEAST(p.harga_normal - p.harga_dasar_penyetor, u.saldo_diskon) AS estimasi_harga_1_kemasan
FROM compost_products p
CROSS JOIN users u
WHERE u.no_rumah = 'A-01' AND p.is_active;

-- ---------------------------------------------------------------------
-- B. SANITY CHECK  (setiap kueri harus mengembalikan 0 baris)
-- ---------------------------------------------------------------------

-- B1. total_organik_kg batch = jumlah setoran pada batch tsb
SELECT b.kode_batch, b.total_organik_kg, COALESCE(SUM(wd.berat_kg), 0) AS jumlah_setoran
FROM compost_batches b
LEFT JOIN waste_deposits wd ON wd.batch_id = b.id
GROUP BY b.id, b.kode_batch, b.total_organik_kg
HAVING b.total_organik_kg <> COALESCE(SUM(wd.berat_kg), 0);

-- B2. sisa_curah_kg = hasil_panen_kg - total curah yang sudah dikemas
SELECT b.kode_batch, b.sisa_curah_kg, b.hasil_panen_kg - COALESCE(SUM(pl.curah_terpakai_kg), 0) AS seharusnya
FROM compost_batches b
LEFT JOIN packaging_logs pl ON pl.batch_id = b.id
WHERE b.status_proses = 'SIAP_JUAL'
GROUP BY b.id, b.kode_batch, b.sisa_curah_kg, b.hasil_panen_kg
HAVING b.sisa_curah_kg <> b.hasil_panen_kg - COALESCE(SUM(pl.curah_terpakai_kg), 0);

-- B3. kredit setoran = berat x rasio
SELECT id, berat_kg, kredit_diskon_didapat
FROM waste_deposits
WHERE kredit_diskon_didapat <> berat_kg * fn_rasio_green_credit();

-- B4. saldo_diskon = total kredit setoran - diskon pesanan non-batal
SELECT u.no_rumah, u.saldo_diskon,
       COALESCE(d.kredit, 0) - COALESCE(o.dipakai, 0) AS seharusnya
FROM users u
LEFT JOIN (SELECT warga_id, SUM(kredit_diskon_didapat) AS kredit
           FROM waste_deposits GROUP BY warga_id) d ON d.warga_id = u.id
LEFT JOIN (SELECT warga_id, SUM(diskon_terpakai) AS dipakai
           FROM orders WHERE status_pesanan <> 'DIBATALKAN' GROUP BY warga_id) o ON o.warga_id = u.id
WHERE u.role = 'WARGA'
  AND u.saldo_diskon <> COALESCE(d.kredit, 0) - COALESCE(o.dipakai, 0);

-- B5. pesanan LUNAS/DIAMBIL harus punya tepat 1 jurnal MASUK senilai total_bayar
SELECT o.nomor_invoice, o.total_bayar, l.nominal
FROM orders o
LEFT JOIN rw_cash_ledger l
       ON l.order_id = o.id AND l.tipe_mutasi = 'MASUK' AND l.kategori = 'PENJUALAN_KOMPOS'
WHERE o.status_pesanan IN ('LUNAS', 'DIAMBIL')
  AND (l.id IS NULL OR l.nominal <> o.total_bayar);

-- B6. pesanan yang belum lunas / batal tidak boleh punya jurnal pemasukan
SELECT o.nomor_invoice, o.status_pesanan
FROM orders o
JOIN rw_cash_ledger l ON l.order_id = o.id
WHERE o.status_pesanan IN ('MENUNGGU_BAYAR', 'DIBATALKAN');

-- B7. stok kemasan = total dikemas - total terjual (pesanan LUNAS/DIAMBIL)
SELECT p.nama_produk, p.stok_kemasan,
       COALESCE(pk.dikemas, 0) - COALESCE(s.terjual, 0) AS seharusnya
FROM compost_products p
LEFT JOIN (SELECT product_id, SUM(jumlah_kemasan_jadi) AS dikemas
           FROM packaging_logs GROUP BY product_id) pk ON pk.product_id = p.id
LEFT JOIN (SELECT oi.product_id, SUM(oi.qty) AS terjual
           FROM order_items oi
           JOIN orders o ON o.id = oi.order_id
           WHERE o.status_pesanan IN ('LUNAS', 'DIAMBIL')
           GROUP BY oi.product_id) s ON s.product_id = p.id
WHERE p.stok_kemasan <> COALESCE(pk.dikemas, 0) - COALESCE(s.terjual, 0);

-- B8. subtotal & diskon pesanan = agregat order_items
SELECT o.nomor_invoice, o.subtotal_normal, o.total_bayar,
       SUM(oi.qty * oi.snapshot_harga_normal) AS subtotal_item,
       SUM(oi.qty * oi.snapshot_harga_deal)   AS total_item
FROM orders o
JOIN order_items oi ON oi.order_id = o.id
GROUP BY o.id, o.nomor_invoice, o.subtotal_normal, o.total_bayar
HAVING o.subtotal_normal <> SUM(oi.qty * oi.snapshot_harga_normal)
    OR o.total_bayar     <> SUM(oi.qty * oi.snapshot_harga_deal);

-- B9. diskon per item tidak melebihi selisih harga_normal - harga_dasar_penyetor (BR-05)
SELECT o.nomor_invoice, p.nama_produk
FROM order_items oi
JOIN orders o           ON o.id = oi.order_id
JOIN compost_products p ON p.id = oi.product_id
WHERE oi.snapshot_harga_deal < p.harga_dasar_penyetor;

-- ---------------------------------------------------------------------
-- C. POLA TRANSAKSI REFERENSI UNTUK BACKEND (Spring @Transactional)
--    Parameter bertanda :nama diisi oleh aplikasi.
-- ---------------------------------------------------------------------
-- C1. Setoran + injeksi Green Credit
--   INSERT INTO waste_deposits (warga_id, batch_id, petugas_id, berat_kg, kredit_diskon_didapat, catatan_pilahan)
--   VALUES (:warga, :batch, :petugas, :berat, :berat * fn_rasio_green_credit(), :catatan);
--   UPDATE compost_batches SET total_organik_kg = total_organik_kg + :berat WHERE id = :batch;
--   UPDATE users SET saldo_diskon = saldo_diskon + :berat * fn_rasio_green_credit() WHERE id = :warga;
--
-- C2. Konfirmasi lunas + jurnal kas
--   UPDATE orders SET status_pesanan = 'LUNAS', paid_at = CURRENT_TIMESTAMP
--    WHERE id = :order AND status_pesanan = 'MENUNGGU_BAYAR';
--   UPDATE compost_products p SET stok_kemasan = p.stok_kemasan - oi.qty
--     FROM order_items oi WHERE oi.order_id = :order AND oi.product_id = p.id;  -- CHECK stok >= 0
--   INSERT INTO rw_cash_ledger (order_id, tipe_mutasi, kategori, nominal, keterangan, created_by)
--   SELECT id, 'MASUK', 'PENJUALAN_KOMPOS', total_bayar, 'Pembayaran ' || nomor_invoice, :pengurus
--     FROM orders WHERE id = :order;
--
-- C3. Batal sebelum lunas + refund saldo
--   UPDATE orders SET status_pesanan = 'DIBATALKAN'
--    WHERE id = :order AND status_pesanan = 'MENUNGGU_BAYAR';
--   UPDATE users SET saldo_diskon = saldo_diskon + (SELECT diskon_terpakai FROM orders WHERE id = :order)
--    WHERE id = (SELECT warga_id FROM orders WHERE id = :order);
