# Rancangan: Operasi CrisisSim yang Lebih Mudah

## Tujuan

Membantu operator baru memahami apa yang harus dilakukan berikutnya, mengurangi perpindahan antarhalaman, dan memberi jejak kerja insiden yang bisa dibaca setelah tindakan dilakukan.

## Pengguna dan pekerjaan utama

Operator mencatat insiden, menyiapkan dan menugaskan unit, menjalankan simulasi, lalu meninjau hasil. Admin memantau akun dan insiden pengguna. Perubahan difokuskan pada alur operator; halaman admin dipertahankan dengan akses yang sama.

## Pendekatan yang dipertimbangkan

1. **Pusat operasi terpandu:** sederhanakan alur yang sudah ada, munculkan antrean tindakan dari keadaan sistem, dan sediakan aksi relevan di dekat insiden. Perubahan kecil dan langsung menjawab kebingungan pengguna.
2. **Timeline insiden tersimpan:** simpan perubahan status, penugasan/penarikan unit, hasil simulasi, dan catatan operator. Menambah nilai saat serah-terima, tetapi memerlukan skema dan repository baru.
3. **Pilihan:** kerjakan secara bertahap, pusat operasi terlebih dahulu lalu timeline. Ini menjaga perbaikan usability tetap dapat dipakai sebelum fitur pencatatan baru selesai.

## Desain terpilih

### Tahap 1: Pusat Operasi

- Beranda selalu menampilkan ringkasan, antrean tindakan, dan daftar insiden aktif; daftar tidak lagi tersembunyi di balik tombol statistik.
- Antrean menampilkan tindakan berikutnya berdasarkan data: buat insiden bila belum ada, siapkan atau tugaskan unit bila insiden belum tertangani, dan jalankan simulasi bila unit sudah bertugas.
- Istilah di petunjuk, tombol, dan pesan hasil diseragamkan. Setiap aksi memakai kata kerja langsung, misalnya "Buat insiden", "Tugaskan unit", dan "Jalankan simulasi".
- Tindakan sekunder seperti AI dan hapus massal tetap tersedia, tetapi tidak bersaing dengan langkah utama.
- Halaman Unit menjelaskan arti status Siaga, Bertugas, dan Perawatan di tempat pengguna memilih aksi. Isi-form AI di halaman ini juga dipindahkan ke background agar tidak membekukan layar.

### Tahap 2: Riwayat Insiden

- Tambahkan tabel `incident_events` melalui `SchemaInitializer`, dengan ID, insiden, pelaku, jenis kejadian, ringkasan, dan waktu.
- Catat pembuatan/perubahan status insiden, penugasan/penarikan unit, hasil simulasi, dan catatan operator.
- Tampilkan kronologi berurutan pada dialog detail insiden. Operator dapat menambah catatan; admin hanya membaca insiden yang memang boleh dilihatnya.
- Data lama tetap valid dan tidak perlu di-backfill; riwayat dimulai sejak fitur dipasang.

## Sketsa Beranda

```text
CrisisSim | Beranda Operasi                         Profil

Insiden aktif  3       Unit siaga  4       Warga terdampak  565

LANGKAH BERIKUTNYA
Gempa Tarutung belum memiliki unit
[ Tugaskan unit ]  [ Lihat insiden ]

INSIDEN AKTIF
Bahaya tinggi | Gempa Tarutung | 310 terdampak | Belum ada unit | Tugaskan
Banjir Balige  | 185 terdampak | 2 unit bertugas | Simulasikan

Riwayat insiden membuka kronologi: waktu, tindakan, pelaku, dan catatan.
```

Pada ponsel, ringkasan menjadi baris ringkas, langkah berikutnya berada paling atas, dan tindakan tiap insiden menumpuk vertikal tanpa tabel yang perlu digeser.

## Arah Visual

- Pertahankan IBM Plex Sans dan identitas warna CrisisSim yang sudah digunakan.
- Gunakan latar netral terang, permukaan putih, teks gelap, biru untuk tindakan utama, amber untuk perhatian, dan merah hanya untuk bahaya/kesalahan.
- Hierarki berasal dari prioritas dan status operasi, bukan dekorasi atau kumpulan kartu seragam.
- Pertahankan dukungan keyboard, fokus terlihat, label tekstual pada status, dan tata letak responsif.

## Batasan dan bukan tujuan

- Tidak mengubah domain insiden bencana, role, atau aturan kepemilikan data.
- Tidak menambah peta, integrasi eksternal, atau fungsi AI baru.
- Tidak menghapus aksi lanjutan yang ada; hanya mengurangi dominasi dan menjelaskan kapan dipakai.
- Tidak menginisialisasi Git, mengubah `.env`, atau mengirim deploy.

## Keberhasilan

- Operator dapat menyelesaikan alur catat -> tugaskan -> simulasi dari antrean tindakan tanpa perlu menebak halaman atau tombol.
- UI tetap dapat digunakan pada viewport sempit dan dengan keyboard.
- Peristiwa baru muncul dalam kronologi, tersimpan di JDBC, dan hanya dapat diakses oleh pemilik/admin yang berwenang.
- `clean verify` lulus dengan JaCoCo 100% dan tidak ada panggilan AI nyata dalam tes.
