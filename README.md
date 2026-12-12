# Smart E-KYC (ifs25034-proyek-pbo2026-springboot-smartekyc)

Proyek Akhir PBO 2026: aplikasi web **Java 25 + Spring Boot 4.1.2 + Vaadin 25.3.4 + JDBC PostgreSQL + integrasi AI** (Clean Architecture)
untuk memverifikasi calon nasabah bank. Domainnya (pengajuan KYC, skor risiko, kluster, jalur SDD/CDD/EDD) adalah topik sendiri,
sedangkan **pola** mengikuti `DESKRIPSI-PROYEK` (Clean Architecture, JaCoCo 100%, Jenkins 8 stage, SonarQube, deploy Delcom).

> Semua data adalah **simulasi dan fiktif**. Jangan mengunggah e-KTP atau data pribadi asli.

| Item | Nilai |
|---|---|
| Penamaan | `ifs25034-proyek-pbo2026-springboot-smartekyc` |
| Package | `org.delcom.ifs25034springboot` |
| Database | `proyek_pbo2026_smartekyc` |
| Branch | `main` |

## Inovasi

| Fitur | Cara kerja |
|---|---|
| **Skor risiko transparan 0-100** | Dihitung domain (`RiskScorer`) dari aturan berbobot, bukan oleh AI. Tiap faktor punya poin dan penjelasan, sehingga bisa diaudit dan dites. |
| **Deteksi kluster rekening penampung** | `ClusterDetector` menggabungkan pengajuan yang berbagi hash nomor HP atau ID perangkat (union-find). |
| **Jalur SDD / CDD / EDD** | `ComplianceRuleEngine` memakai tabel aturan (PEP, sektor berisiko, skor tinggi, korporasi) dan menghasilkan dokumen tambahan. Aturan ini simulasi pembelajaran, bukan kutipan pasal. |
| **Devil's Advocate + Berita Acara** | Alasan lolos dan red flag diturunkan dari rincian faktor. Petugas wajib memilih faktor pertimbangan, memberi alasan, dan alasan override bila berlawanan dengan sistem. EDD butuh persetujuan pejabat senior. |
| **Privasi (UU PDP)** | NIK hanya tersimpan ter-mask. Nomor HP hanya tersimpan sebagai **HMAC-SHA256 + pepper**. Ke AI hanya dikirim profil teranonimkan ("Calon Nasabah #1"). |
| **Inklusi pekerja informal** | Estimasi arus kas bersih dari omzet harian, hari kerja, dan biaya, bukti alternatif sebagai mitigasi, dan limit proporsional. |
| **Audit trail** | `kyc_audit_logs` mencatat pembuatan, perubahan, keputusan, dan penghapusan. Admin melihatnya read-only. |
| **AI aman** | Prompt JSON-only, pagar markdown dibuang, item tidak valid dibuang, keluaran divalidasi (tepat 3 pertanyaan), dan ada cadangan deterministik bila AI gagal. |

## Keamanan

- **Password**: PBKDF2WithHmacSHA256, salt acak 16 byte, 210.000 iterasi, memakai JDK saja (domain tetap bebas Spring). Bukan SHA-256. Kolom `password_hash VARCHAR(255)`.
- **Sesi**: `VaadinSession` + cookie `SMARTEKYC_AUTH` (HttpOnly, bertanda tangan HMAC, 7 hari). `LOGGED_OUT_KEY` mencegah login otomatis setelah Keluar.
- **Rahasia** (`PII_PEPPER`, `SESSION_SECRET`, `DB_PASSWORD`, `OPENAI_KEY`) hanya dari `.env` / env website Delcom. `.env` ada di `.gitignore`. Jika `PII_PEPPER` dan `SESSION_SECRET` kosong, dipakai nilai cadangan pengembangan: **wajib diisi di produksi**.
- Upload divalidasi: ekstensi PNG/JPG/WEBP, tanda tangan berkas (magic bytes), maks 2 MB, nama acak.

## Prasyarat dan menjalankan

- JDK **25**, Maven 3.9+ (atau Maven Wrapper), PostgreSQL 14+, internet saat pertama kali (Vaadin mengunduh dependensi frontend).

1. **Buat database**: `CREATE DATABASE proyek_pbo2026_smartekyc;`
2. **`.env`**: salin `.env.example` menjadi `.env` lalu isi `DB_*`, `PII_PEPPER`, `SESSION_SECRET`.
   Jika `OPENAI_KEY` kosong atau tetap `key`, aplikasi memakai **mode offline** (generator AI bawaan).
3. **Jalankan**: `mvn spring-boot:run` (atau `.\mvnw.cmd spring-boot:run`). Buka http://localhost:8080 .
   Admin awal: `ROOT_USERNAME` / `ROOT_PASSWORD`. Saat database kosong, 4 berkas contoh ikut di-seed (matikan dengan `SEED_DEMO=false`).
4. **Maven Wrapper** tidak ikut di ZIP: buat dengan `mvn -N wrapper:wrapper`, atau salin `mvnw`, `mvnw.cmd`, `.mvn/` dari proyek referensi.
5. **Git**: `git init -b main`, lalu `git add .` dan commit. `.env` dan `uploads/` tidak ikut ter-commit.

## Rute dan hak akses

| Rute | Akses | Guard |
|---|---|---|
| `/login`, `/register` | Anonim | Sudah login diarahkan ke `/` |
| `/uploads/**`, `/icons/**` | Publik statis | - |
| `/`, `/profile` | USER dan ADMIN | Belum login diarahkan ke `/login` |
| `/users`, `/user-submissions/{id}` | ADMIN | USER diarahkan ke `/` |

Elemen uji login: `login-username`, `login-password`, `login-submit` (elemen native).

## Form dan validasi

| Form | Validasi |
|---|---|
| Login | username dan password wajib |
| Register | username unik (3-30 karakter), **password >= 8**, nama wajib |
| Pengajuan (tambah/ubah) | nama, pekerjaan, sektor, tujuan wajib; NIK 16 digit; HP 9-15 digit; estimasi mutasi > 0; penghasilan, omzet, biaya >= 0; hari kerja 0-31 |
| Keputusan | minimal 1 faktor pertimbangan; alasan >= 5 karakter; EDD butuh persetujuan senior; override wajib beralasan |
| Profil | nama wajib; password baru >= 8 bila diisi |

## Skema database (JDBC, tanpa ORM)

`users(id, username, password_hash, full_name, role, photo_path)`,
`kyc_submissions(id, user_id FK, ... 36 kolom analisis dan keputusan ...)`, dan
`kyc_audit_logs(id, submission_id, actor_user_id FK, action, from_status, to_status, reason, created_at)`.
Dibuat idempoten oleh `SchemaInitializer`, dibaca lewat `PreparedStatement` (JdbcTemplate). Pengujian memakai H2 mode PostgreSQL (`application-test.yaml`).

## Struktur proyek

```
src/main/java/org/delcom/ifs25034springbootsmartekyc/
  App.java, DotEnv.java
  config/ (AppConfig composition root, UploadResourceConfig)
  domain/  RiskScorer, ClusterDetector, ComplianceRuleEngine, LimitPolicy, CashflowEstimator, DevilsAdvocate,
           DecisionPolicy, DecisionMemo, FallbackExplainer, KycAnalyzer, PiiMasker, PiiHasher, PasswordHasher, AuthToken
           entity/ exception/ repository/ (port: IRepository<T,ID>, IKycAiService, ...)
  usecase/ AuthUseCase, UserUseCase, KycUseCase, KycAiUseCase
  adapter/ ai/ (OpenAiKycService, InMemoryKycAiService, JdkHttpSender, MiniJson)  presenter/  storage/  repository/ (InMemory*, Jdbc*, SchemaInitializer)
  framework/ auth/ (AuthSession)  view/ (Login, Register, MainLayout, KycView, ProfileView, UsersView, UserSubmissionsView, dialog, ...)
```

Dependency Rule: `domain <- usecase <- adapter/framework`. `domain` tidak mengimpor Spring, Vaadin, JDBC, maupun HTTP.

## Pengujian dan coverage

```bash
mvn clean verify        # tes + jacoco:check (100%; framework/view dan framework/auth dikecualikan)
```

- Entity dan use case: unit test dengan `InMemory*`. Repository: H2. Adapter AI: HTTP tiruan (valid dan gagal). View: Karibu Testing 2.7.3.
- Laporan: `target/site/jacoco/index.html`. Untuk menelusuri sementara: `mvn verify -Djacoco.minimum=0.80`.

## CI/CD (Jenkins 8 stage) dan SonarQube

`Jenkinsfile`: Checkout, Build & Test (`-Pproduction`), Trivy (`--exit-code 1`), SonarQube Analysis, Quality Gate, Package (`app.jar` + `latest-app.zip`), Publish, Deploy.
`sonar-project.properties` sudah berisi key proyek, path `jacoco.xml`, dan pengecualian. Stage Deploy dan nama server SonarQube perlu disamakan dengan
panduan `praktikum4/delcom-cicd-pbo.md` dan konfigurasi Jenkins Anda.
Deploy Delcom: buat website `java-springboot` (database `none`), isi `.env` website (`DB_*`, `ROOT_*`, `OPENAI_*`, `APP_PORT`, `PII_PEPPER`, `SESSION_SECRET`), salin nilai Detail Website ke item Jenkins.

## Checklist singkat (dari deskripsi proyek)

- [ ] `git init -b main`; `Jenkinsfile` dan `sonar-project.properties` ada; `.env` tidak ter-commit
- [ ] Database dibuat; `DB_*` dari `.env`
- [ ] Auth + role + proteksi rute; password salted; seed admin
- [ ] CRUD + validasi + filter/urut (default terbaru)
- [ ] AI: prompt, ProgressBar, preview, simpan
- [ ] Upload dan `/uploads/**`; data bertahan setelah restart
- [ ] `mvn clean verify` lulus (JaCoCo 100%)
- [ ] Pipeline Jenkins hijau + Quality Gate + Trivy bersih + deploy live
- [ ] Video <= 45 menit dan pertanggungjawaban AI: lihat `docs/PANDUAN-VIDEO-DAN-AI.md`

## Catatan penting dan keterbatasan

- Versi mengikuti deskripsi: Spring Boot 4.1.2, Vaadin 25.3.4, Java 25. Kode `framework/view`, `framework/auth`, JDBC, `AppConfig`, dan tes Spring/H2/Karibu
  **belum dikompilasi atau dijalankan** oleh penyusun (tanpa Maven dan internet). Logika domain, use case, dan adapter non-Spring sudah lolos 81 tes.
  Bila ada galat kompilasi di Vaadin, titik yang paling mungkin: `UploadHandler.inMemory` (`ImageUpload`), `@StyleSheet(Lumo.STYLESHEET)` (`App`), dan API Karibu pada `LoginViewTest`.
- Coverage 100% belum terukur. Jalankan `mvn clean verify` dan tambah tes untuk baris merah.
- Indikator dokumen mencurigakan adalah penandaan manual atau data simulasi, bukan deteksi forensik otomatis.
- Sistem ini alat bantu keputusan. Keputusan akhir selalu pada petugas dan tercatat di audit trail.
