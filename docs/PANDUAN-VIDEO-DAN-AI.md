# Panduan Video (maks. 45 menit) dan Pertanggungjawaban AI

Video bernilai 40% dan membuktikan Anda **memahami** pekerjaan sendiri. Rekam layar + narasi, unlisted, tautan di laporan.

## Kerangka video

| # | Bagian | Durasi | Isi untuk Smart E-KYC |
|---|---|---|---|
| 1 | Pembukaan dan identitas | 2' | Nama, NIM, kelas, judul proyek |
| 2 | Latar belakang dan tujuan | 3' | Rekening penampung dan judol, pekerja informal ditolak bank, beban kepatuhan APU-PPT |
| 3 | Demo alur aplikasi | 12-15' | Lihat skrip demo di bawah |
| 4 | Teknologi (apa dan mengapa) | 5' | Spring Boot, Vaadin, JDBC, PostgreSQL, PBKDF2, HMAC, H2, JaCoCo |
| 5 | Struktur DB dan arsitektur | 5-7' | 3 tabel + FK, Dependency Rule, port/adapter, mengapa skor dihitung domain |
| 6 | Kode/layer (opsional) | 5' | `RiskScorer`, `ClusterDetector`, `ComplianceRuleEngine`, `KycAiUseCase` |
| 7 | Testing, Jenkins, SonarQube, deploy | 5' | `mvn clean verify`, 8 stage, Quality Gate, URL Delcom |
| 8 | Penggunaan AI | 5' | Lihat bagian pertanggungjawaban |
| 9 | Penutup | 2' | Keterbatasan dan pengembangan lanjut |

## Skrip demo (urutan wajib)

1. Registrasi (password < 8 karakter ditolak, lalu 8 karakter diterima) lalu login lalu logout. Refresh halaman tidak mengeluarkan sesi, dan setelah logout tidak masuk otomatis.
2. Proteksi rute: buka `/` tanpa login diarahkan ke `/login`; USER membuka `/users` diarahkan ke `/`.
3. Dashboard: kartu ringkasan, 4 berkas contoh (seed).
4. CRUD: tambah manual (validasi: NIK bukan 16 digit, mutasi 0), ubah berkas PENDING, hapus dengan dialog konfirmasi.
5. Cari, filter (status, risiko, jalur), dan urutan (default terbaru di atas).
6. Upload dokumen lalu klik thumbnail: modal zoom 1.0x dan 1.8x.
7. Generate AI: skenario "Jaringan rekening penampung" + instruksi tambahan, ProgressBar, preview ber-skor, simpan. Tunjukkan lencana kluster.
8. Inspeksi: rincian skor, jalur EDD, Devil's Advocate, 3 pertanyaan video call. Coba setujui tanpa persetujuan pejabat senior (ditolak), lalu lengkapi dan salin Berita Acara.
9. Login admin: `/users` lalu berkas pengguna (read-only) dan jejak audit.
10. Profil: ubah nama, password, foto.
11. Restart aplikasi: data tetap ada (PostgreSQL).
12. Buka URL deploy Delcom.

## Pertanggungjawaban AI (WAJIB, isi dengan jujur)

Menyembunyikan penggunaan AI adalah pelanggaran integritas. Sebutkan dalam video dan laporan:

- **Nama dan versi alat AI**: isi sendiri (contoh format: "Claude, Anthropic, model ..., dipakai pada tanggal ...").
- **Bagian yang dibantu**: kode, dokumen, debugging, atau ide (tulis tepat bagian mana).
- **Contoh prompt** yang Anda pakai (tampilkan 2-3 prompt nyata).
- **Bagian yang Anda kerjakan mandiri**.
- **Cara verifikasi**: `mvn clean verify`, review kode, laporan JaCoCo, Quality Gate SonarQube, uji manual.
- **Anda mampu menjelaskan kode** yang dikumpulkan. Latih menjelaskan hal-hal berikut dengan kata sendiri:
  - Mengapa skor risiko dihitung `RiskScorer` (aturan eksplisit) dan bukan oleh AI.
  - Mengapa password memakai PBKDF2 + salt acak, dan mengapa nomor HP memakai HMAC dengan pepper.
  - Bagaimana union-find di `ClusterDetector` menggabungkan pengajuan yang berbagi HP atau perangkat.
  - Apa itu Dependency Rule dan mengapa `domain` tidak mengimpor Spring.
  - Bagaimana keluaran AI divalidasi (tepat 3 pertanyaan, item tidak valid dibuang, cadangan deterministik).

## Penggunaan AI pada fitur aplikasi

AI hanya membuat **data simulasi** dan **narasi plus pertanyaan video call** dari profil yang sudah dianonimkan.
Skor, jalur SDD/CDD/EDD, dan keputusan dihitung atau diputuskan oleh aturan domain dan petugas manusia.
