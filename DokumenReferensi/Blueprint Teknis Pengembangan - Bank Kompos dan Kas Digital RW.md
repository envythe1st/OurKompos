# Blueprint Teknis: Bank Kompos & Kas Digital RW

Dokumen referensi cepat untuk tim pengembang (**Rehan**, **Raif**, **Marcel**) dalam mengeksekusi arsitektur **PostgreSQL $\rightarrow$ Java Spring Boot $\rightarrow$ Flutter**.

---

## 1. Alur Data & Logika Inti Sistem

```text
[Warga Pilah Sampah] 
       │ (Scan QR Warga oleh Pengurus RW)
       ▼
[Setoran Organik (kg)] ──► Tambah Saldo Kredit Diskon Warga (1 kg = Rp1.000)
       │
       ▼
[Siklus Kompos 3 Tahap]
  ├── 1. TERKUMPUL       (Akumulasi organik mentah)
  ├── 2. SEDANG_DIPROSES (Fermentasi EM4 ±21-30 hari)
  └── 3. SIAP_JUAL       (Panen matang & pengemasan ke katalog 2kg/5kg)
       │
       ▼
[Pemesanan Kompos Warga]
  ├── Warga Penyetor     ──► Harga Diskon Otomatis (potong saldo kredit, tetap berbayar)
  └── Warga Non-Penyetor ──► Harga Normal
       │ (Konfirmasi LUNAS Tunai / QRIS oleh Pengurus RW)
       ▼
[Buku Kas Digital RW] ──► Pemasukan tercatat otomatis & transparan bagi seluruh warga
```

---

## 2. Spesifikasi Database (`schema: bank_kompos`) — Rehan

* **Konvensi Wajib:**
  * Schema terpisah: `CREATE SCHEMA bank_kompos; SET search_path TO bank_kompos;`
  * Primary Key: `INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY`
  * Nominal & Berat: `NUMERIC(10,2) NOT NULL DEFAULT 0`
  * Referential Integrity: `ON DELETE RESTRICT` pada tabel master (`users`, `compost_batches`, `compost_products`), `ON DELETE CASCADE` pada `order_items`.

* **Daftar 10 Tabel:**
  1. `users` (`id`, `no_rumah`, `nama_lengkap`, `no_hp`, `password_hash`, `role`, `qr_token`, `saldo_diskon`, `created_at`)
  2. `compost_batches` (`id`, `kode_batch`, `status_proses`, `total_organik_kg`, `hasil_panen_kg`, `sisa_curah_kg`, `tgl_mulai_fermentasi`, `estimasi_panen`, `tgl_panen_aktual`)
  3. `waste_deposits` (`id`, `warga_id`, `batch_id`, `petugas_id`, `berat_kg`, `kredit_diskon_didapat`, `catatan_pilahan`, `created_at`)
  4. `compost_products` (`id`, `nama_produk`, `berat_kemasan_kg`, `harga_normal`, `harga_dasar_penyetor`, `stok_kemasan`, `is_active`)
  5. `packaging_logs` (`id`, `batch_id`, `product_id`, `curah_terpakai_kg`, `jumlah_kemasan_jadi`, `created_at`)
  6. `orders` (`id`, `nomor_invoice`, `warga_id`, `subtotal_normal`, `diskon_terpakai`, `total_bayar`, `metode_bayar`, `status_pesanan`, `created_at`, `paid_at`)
  7. `order_items` (`order_id`, `product_id`, `qty`, `snapshot_harga_normal`, `snapshot_harga_deal`) — *Composite PK (`order_id`, `product_id`)*
  8. `rw_cash_ledger` (`id`, `order_id`, `tipe_mutasi`, `kategori`, `nominal`, `keterangan`, `created_by`, `created_at`)
  9. `ai_knowledge_base` (`id`, `kategori_topik`, `pertanyaan_referensi`, `konten_sop`, `is_active`, `updated_at`)
  10. `ai_chat_logs` (`id`, `warga_id`, `prompt_warga`, `respons_ai`, `created_at`)

---

## 3. Kontrak Backend & AI (`Spring Boot + Gemini API`) — Raif

* **Security:** Spring Security + JWT (`WARGA`, `PENGURUS_RW`), `BigDecimal` untuk kalkulasi finansial, `@RestControllerAdvice` untuk *global exception handling*.
* **Core Services:**
  * `DepositService`: Input timbangan $\rightarrow$ akumulasi ke batch `TERKUMPUL` $\rightarrow$ tambah `saldo_diskon` warga (`@Transactional`).
  * `CompostLifecycleService`: Transisi `TERKUMPUL` $\rightarrow$ `SEDANG_DIPROSES` $\rightarrow$ `SIAP_JUAL` $\rightarrow$ `packCompost` ke `compost_products`.
  * `OrderAndFinanceService`: Kalkulasi harga bertingkat berbasis `saldo_diskon`, penguncian `snapshot_harga_deal`, verifikasi `LUNAS` $\rightarrow$ kurangi `stok_kemasan` & auto-insert ke `rw_cash_ledger` (`@Transactional`).
  * `ChatbotService`: Injeksi *Dynamic Context* (`ai_knowledge_base` + stok produk *real-time* + profil & `saldo_diskon` warga penanya) ke **Gemini API**.

* **Endpoint Utama:**
  * `POST /api/auth/register` | `POST /api/auth/login` | `GET /api/auth/me`
  * `POST /api/deposits` | `GET /api/deposits/my-history` | `GET /api/deposits/unreached-citizens`
  * `GET /api/batches/summary` | `PATCH /api/batches/{id}/ferment` | `PATCH /api/batches/{id}/harvest` | `POST /api/batches/{id}/pack`
  * `GET /api/products` | `POST /api/products` | `PUT /api/products/{id}`
  * `POST /api/orders` | `GET /api/orders` | `PATCH /api/orders/{id}/confirm-paid` | `PATCH /api/orders/{id}/complete` | `PATCH /api/orders/{id}/cancel`
  * `GET /api/finance/ledger` | `POST /api/finance/expense`
  * `POST /api/chatbot/ask` | `GET /api/chatbot/history` | `POST /api/chatbot/knowledge-base`

---

## 4. Daftar Layar Frontend (`Flutter`) — Marcel

* **Umum (2 Layar):**
  1. `Login & Register Screen` (Registrasi mandiri warga dengan nomor rumah/RT).
  2. `Profile & Warga QR Card Screen` (`qr_flutter` untuk dipindai saat setor sampah).
* **Mode Warga — 5 Tab (5 Layar):**
  3. `Home & Transparency Screen` (Kartu *Green Credit*, status penyetor aktif, grafik tonase & saldo kas RW, infografis pilah sampah).
  4. `Compost Catalog & Checkout Screen` (Tampilan harga cerdas sesuai saldo diskon, modal checkout Tunai/QRIS).
  5. `Order Tracking Screen` (Stepper status pesanan `Menunggu Bayar` $\rightarrow$ `Lunas/Siap Diambil` $\rightarrow$ `Selesai`).
  6. `Waste Deposit History Screen` (Log berat timbangan dan penambahan saldo diskon).
  7. `AI Chatbot Assistant Screen` (*Chat UI* + *Quick Reply Chips* untuk edukasi sampah, cek stok/diskon, dan perawatan tanaman).
* **Mode Pengurus RW — 4 Tab & Sub-Layar (6 Layar):**
  8. `RW Operational Dashboard Screen` (3 metrik siklus kompos + daftar rumah warga target edukasi KKN).
  9. `Input Waste Deposit Screen` (`mobile_scanner` QR warga + kalkulator otomatis kredit diskon).
  10. `3-Stage Compost Batch Tracker Screen` (Tab *Terkumpul*, *Sedang Diproses*, *Sudah Jadi Kompos* + form pengemasan).
  11. `Order Verification Screen` (Konfirmasi pembayaran `LUNAS` & serah terima kompos).
  12. `RW Digital Cash Ledger Screen` (Rekap kas masuk otomatis, kas keluar, dan form catat pengeluaran operasional).
  13. `AI Knowledge Base Manager Screen` (CRUD aturan bisnis & SOP sampah untuk konteks chatbot).