# HEDRA Attendance

Sistem absensi online untuk **perangkat desa** — menggabungkan verifikasi GPS, pengenalan wajah, dan manajemen kehadiran dalam satu aplikasi Android.

Aplikasi ini dirancang untuk mendukung operasional kantor desa: presensi masuk/pulang, tugas lapangan, pengajuan izin, serta panel administrasi bagi Kepala Desa, Sekretaris Desa, dan Operator Desa.

---

## Fitur Utama

### Presensi & Kehadiran
- Absensi **Masuk** dan **Pulang** dengan cap waktu otomatis
- Deteksi status **Hadir**, **Terlambat** (setelah jam 08:15), dan **Tugas Lapangan**
- Mode **Tugas Lapangan** khusus Linmas Desa, Mantri Tani Desa, dan Kepala Dusun — dengan catatan kegiatan tanpa wajib geofence kantor
- Riwayat kehadiran pribadi dan pengajuan izin/cuti/sakit

### Verifikasi Lokasi (GPS & Geofence)
- Pelacakan lokasi riil perangkat via **Fused Location Provider** (Google Play Services)
- Validasi **geofence multi-zona** (Kantor Desa, Balai Desa, Aula, Gudang, Kawasan Proyek, dll.)
- Deteksi **Fake GPS / Mock Location** — absensi ditolak jika lokasi palsu terdeteksi
- Simulator lokasi untuk pengujian di emulator

### Keamanan & Identitas
- Login dengan **NIP** dan **password**
- **Device binding** — akun terikat pada satu perangkat; aktivasi ulang tersedia untuk perangkat baru
- **Registrasi wajah** multi-sudut (depan, kiri, kanan, atas, bawah)
- **Liveness detection** — instruksi acak (berkedip, senyum, menoleh) sebelum absensi
- Deteksi perangkat **ROOT** — sesi diputus jika perangkat di-root
- Foto bukti absensi disimpan sebagai data Base64

### Manajemen Administratif
| Peran | Kemampuan |
|-------|-----------|
| **Kepala Desa** | Rekap kehadiran desa, tanda tangan digital rekap harian |
| **Sekretaris Desa** | Persetujuan/penolakan izin & cuti, atur jam kerja, kelola daftar perangkat desa |
| **Operator Desa** | Kelola zona geofence, reset device binding akun perangkat |

### Lainnya
- **Leaderboard** — peringkat kinerja perangkat desa berdasarkan skor kehadiran
- **Notifikasi** in-app untuk aktivitas sistem
- Data tersimpan **lokal** di perangkat (offline-first)

---

## Peran Pengguna

Aplikasi mendukung peran berikut:

- Kepala Desa
- Sekretaris Desa
- Kaur Keuangan
- Kaur Tata Usaha dan Umum
- Kaur Perencanaan
- Kasi Pemerintahan
- Kasi Kesejahteraan
- Kasi Pelayanan
- Kepala Dusun
- Staf Desa
- Operator Desa
- Linmas Desa
- Mantri Tani Desa

---

## Alur Penggunaan

```mermaid
flowchart TD
    A[Buka Aplikasi] --> B{Sudah punya akun?}
    B -->|Tidak| C[Registrasi + Scan Wajah]
    B -->|Ya| D[Login NIP + Password]
    C --> D
    D --> E{Aktivasi perangkat?}
    E -->|Perlu| F[Ikat Perangkat]
    E -->|Sudah terikat| G[Dashboard Utama]
    F --> G
    G --> H[Verifikasi GPS]
    H --> I{Lokasi valid?}
    I -->|Ya| J[Liveness + Foto]
    I -->|Tidak| K[Absensi ditolak]
    J --> L[Absen Masuk / Pulang]
    G --> M[Riwayat & Pengajuan Izin]
    G --> N[Panel Admin]
    G --> O[Leaderboard]
```

---

## Teknologi

| Komponen | Stack |
|----------|-------|
| Bahasa | Kotlin |
| UI | Jetpack Compose, Material 3 |
| Arsitektur | MVVM (ViewModel + Repository) |
| Database | Room (SQLite) |
| Lokasi | Google Play Services Location |
| Async | Kotlin Coroutines & Flow |
| Gambar | Coil |
| Min SDK | 24 (Android 7.0) |
| Target SDK | 36 |

---

## Struktur Proyek

```
app/src/main/java/com/example/
├── MainActivity.kt              # Entry point aplikasi
├── data/
│   ├── dao/AppDao.kt            # Query database Room
│   ├── db/AppDatabase.kt        # Konfigurasi DB + data awal (seed)
│   ├── model/Models.kt          # Entity: User, AttendanceLog, LeaveRequest, dll.
│   └── repository/AppRepository.kt
└── ui/
    ├── screens/MainDashboardScreen.kt  # Semua layar UI
    ├── theme/                   # Tema warna & tipografi
    └── viewmodel/AttendanceViewModel.kt  # Logika bisnis
```

---

## Menjalankan Secara Lokal

### Prasyarat
- [Android Studio](https://developer.android.com/studio) (terbaru direkomendasikan)
- JDK 11+
- Emulator Android atau perangkat fisik dengan GPS aktif

### Langkah
1. Clone repositori ini
2. Buka Android Studio → **Open** → pilih folder proyek
3. Tunggu Gradle sync selesai
4. Jalankan di emulator atau perangkat (**Run** ▶)

### Izin yang Diperlukan
Aplikasi meminta izin berikut saat runtime:
- `ACCESS_FINE_LOCATION` — koordinat GPS presisi
- `ACCESS_COARSE_LOCATION` — lokasi perkiraan

> Pada perangkat fisik, aktifkan **Lokasi/GPS** dan berikan izin lokasi ke aplikasi sebelum absensi.

---

## Akun Demo (Data Awal)

Saat pertama kali dijalankan, database diisi otomatis dengan data contoh. Password default semua akun: **`123456`**

| NIP | Nama | Peran |
|-----|------|-------|
| 19780512001 | HEDRA PRANATA | Kepala Desa |
| 19830415002 | FITRI AMALIA | Sekretaris Desa |
| 19880112003 | ANDI KUSUMA | Kaur Keuangan |
| 19900918004 | RINA SETIAWATI | Kaur Tata Usaha dan Umum |
| 19921105005 | BUDI HARTONO | Kaur Perencanaan |
| 19850720006 | DEDI SURYADI | Kasi Pemerintahan |
| 19890425007 | SITI MARINA | Kasi Kesejahteraan |
| 19940810008 | EKO PRASETYO | Kasi Pelayanan |
| 19811212009 | JAJANG SUHERMAN | Kepala Dusun |
| 19951010010 | AHMAD RIZAL | Staf Desa |
| 19980202011 | MEI CHANDRA | Operator Desa |
| 19750303012 | DADANG SUTISNA | Linmas Desa |
| 19800606013 | UJAN WARINGAT | Mantri Tani Desa |

### Zona Geofence Default
| Zona | Radius |
|------|--------|
| Kantor Desa (Pusat) | 100 m |
| Balai Desa | 80 m |
| Aula Desa | 75 m |
| Gudang Logistik | 120 m |
| Kawasan Proyek Dusun | 150 m |

Koordinat pusat mengacu pada area Bandung, Indonesia (`-6.9175, 107.6191`).

### Jam Kerja Default
- Masuk: **08:00 WIB**
- Pulang: **16:00 WIB**

---

## Catatan Pengembangan

- **Device ID simulasi** perangkat saat ini: `DEVICE_SIM_001`. Jika login gagal karena device binding, gunakan menu **Aktivasi & Ikat Perangkat** di layar login.
- Data disimpan lokal di `hedra_attendance_db`. Uninstall aplikasi akan menghapus semua data.
- Fitur pengenalan wajah dan liveness saat ini berupa **simulasi UI** untuk demonstrasi alur bisnis.
- Untuk build release, siapkan keystore dan set variabel lingkungan `KEYSTORE_PATH`, `STORE_PASSWORD`, dan `KEY_PASSWORD`.

---

## Lisensi

Proyek ini dikembangkan untuk keperluan sistem absensi perangkat desa.
