# Script Rekaman Video Demo VoltSwap (Durasi Target: 5–7 Menit)

> **Tips rekaman agar nilai maksimal (Luaran #4 & Kriteria 6):**
> - Pastikan **kamera wajahmu tampil** (sudut layar OBS/Zoom) sepanjang demo, suara jernih, dan layar menampilkan resolusi **1080p**.
> - Jalankan program sebelum mulai merekam agar transisi mulus:
>   - Buka 1 terminal di `c:\Proyek ASD UAS` untuk **Mode Konsol & Self-Test**.
>   - Siapkan **Dashboard GUI Swing** (`java -cp out uas.voltswap.ui.VoltSwapGuiApp`) agar bisa langsung dipakai mendemokan fitur visual!
> - Gunakan bahasa yang santai, jelas, dan tunjuk bagian layar yang sedang dibicarakan.

---

## Ringkasan Timeline (Total ~6 Menit 15 Detik)

| Waktu | Segmen | Fokus Struktur Data |
| :---: | :--- | :--- |
| `00:00 – 00:45` | Pembuka, Masalah Nyata & SDGs | Konteks Bisnis & SDGs 7, 11, 13 |
| `00:45 – 01:45` | Data Awal CSV & Master Stasiun | Linked List (`P10`) + CSV Reader |
| `01:45 – 03:00` | Antrean Restock, Rotasi Teknisi & Rute | Queue (`P13`) + Circular List (`P11`) + Dijkstra (`P15`) |
| `03:00 – 04:15` | Gangguan Listrik & Pengalihan Rute | Rekursi Flood Fill (`P09`) + Graf Tak Terhubung (`P15`) |
| `04:15 – 05:10` | Audit Unit Baterai & Energi Efektif | BST (`P14` + delete 2 anak) + Rekursi BST (`P09`) |
| `05:10 – 05:50` | Undo Transaksi, Simpan CSV & Uji Kasus Batas | Stack (`P12`) + CSV Write-Back + `VoltSwapSelfTest` |
| `05:50 – 06:20` | Penutup & Ringkasan Big-O | Kesimpulan & Nilai Portofolio |

---

## Naskah Adegan & Narasi

### 1. Pembuka & Masalah Nyata (`00:00 – 00:45`)
- **Aksi di Layar**: Tampilkan wajah penuh sebentar, lalu *share screen* memperlihatkan jendela **Dashboard GUI VoltSwap** dalam kondisi awal (sebelum tombol diklik).
- **Narasi**:
  > "Halo semuanya, perkenalkan saya **Elfandy Dear Adhani**, NIM **2511016210012**, dari kelas **ASD B**. Di video ini saya akan mendemokan proyek UAS Struktur Data mandiri saya berjudul **VoltSwap** — sistem operasional, *rebalancing*, dan optimasi rute untuk stasiun penukaran baterai motor listrik atau **SPBKLU** di koridor Banjarmasin–Banjarbaru.
  >
  > Masalah nyata yang diangkat adalah ketimpangan stok baterai di jam sibuk, *dead zone* di pinggiran kota, serta sulitnya memantau kesehatan baterai. Menurut data Kementerian ESDM, jumlah SPBKLU di Indonesia naik dari 2.240 unit pada 2024 menjadi 2.690 unit pada akhir 2026, namun masih tertinggal dibanding kebutuhan driver ojol. Aplikasi ini mendukung **SDG 7** energi bersih, **SDG 11** transportasi berkelanjutan, dan **SDG 13** aksi iklim — dan seluruh tujuh struktur data P09 sampai P15 saya bangun sendiri dari nol tanpa pustaka terlarang."

---

### 2. Data Awal CSV & Master Stasiun (`00:45 – 01:45`)
- **Aksi di Layar**:
  1. Arahkan kursor ke kartu KPI atas (**20 / 20 Stasiun Aktif**, **48,3 kWh Energi Efektif**, **5 unit Kritis**).
  2. Tunjukkan tab **Stasiun SPBKLU (Linked List)** — gulir sebentar memperlihatkan 20 stasiun.
  3. Ketik `Pasar` pada kolom cari → klik **Cari** → lalu klik **Tampil Semua**.
  4. Klik **+ Tambah Stasiun** *(opsional cepat, tambah `STN-021`, lalu hapus atau Undo nanti)*.
- **Narasi**:
  > "Saat aplikasi dijalankan, sistem otomatis membaca lima file CSV dari folder `data/`: 20 stasiun SPBKLU yang disimpan di **Singly Linked List** buatan sendiri, 24 unit baterai di **Binary Search Tree**, 5 teknisi di **Circular Linked List**, peta jaringan jalan 10 simpul dan 15 sisi berbobot menit, serta peta grid kota 8×8.
  >
  > Di tab Stasiun ini kita bisa melihat seluruh data master, termasuk stasiun berstatus **KRITIS** karena stok baterai penuhnya di bawah 3 unit. Linked List saya pilih dengan pointer `head` dan `tail` supaya tambah data di depan maupun belakang berjalan konstan `O(1)`. Fitur pencarian kata kunci seperti `'Pasar'` juga langsung berjalan di sini."

---

### 3. Antrean Restock, Rotasi Teknisi & Rute Tercepat (`01:45 – 03:00`)
- **Aksi di Layar**:
  1. Klik tombol oranye **Scan Stasiun Kritis** di pojok kanan atas → KPI antrean berubah menjadi `5 / 20`.
  2. Pindah ke tab **Antrean, Rotasi & Stack Undo** agar 3 tabel (`Queue`, `Circular List`, `Stack`) terlihat sekaligus!
  3. Klik tombol **Rute Hub → BJB [9]** di peta graf (muncul garis hijau tebal: `0 -> 5 -> 6 -> 8 -> 9`, 45 menit).
  4. Klik tombol hijau **Proses Restock + Rute** sebanyak **3 kali** sambil menunjuk bagaimana tiket depan `Queue` keluar berurutan FIFO, giliran teknisi berputar dari `TEC-01` → `TEC-02` → `TEC-03` → `TEC-04`, dan setiap aksi otomatis tercatat di tabel `Stack Undo`!
- **Narasi**:
  > "Sekarang saya klik **Scan Stasiun Kritis**. Ada lima stasiun yang langsung masuk ke **Queue FIFO** berbasis *circular array*. Lalu sebelum gangguan terjadi, lihat rute tercepat dari Hub Central simpul 0 ke Banjarbaru simpul 9: **Dijkstra** dengan *Min-Heap Priority Queue* buatan sendiri memilih jalur hijau `0 → 5 → 6 → 8 → 9` dengan waktu 45 menit.
  >
  > Ketika saya klik **Proses Restock + Rute**, tiga struktur data bekerja bersamaan: tiket paling depan keluar dari Queue, teknisi **TEC-01 Raka** ditugaskan lalu pointer **Circular Linked List** langsung berputar ke **TEC-02 Nadia**, dan stok stasiun bertambah. Saya proses dua kali lagi untuk TEC-02 dan TEC-03. Beban kerja terbagi rata secara *round-robin*, dan setiap transaksi langsung dicatat di **Stack Undo**."

---

### 4. Peta Gangguan Flood Fill & Graf Tak Terhubung (`03:00 – 04:15`)
- **Aksi di Layar**:
  1. Tunjuk **Grid 8×8 — Flood Fill (P09)** di sebelah kanan. Klik tombol **Demo (2,5)** (atau klik langsung sel `(2,5)`).
  2. Tunjukkan 4 sel berubah **merah**, koridor `[8]` **Landasan Ulin** di peta graf berubah merah dan semua jalannya jadi **merah putus-putus**, serta rute hijau **Dijkstra** ke Banjarbaru otomatis bergeser lewat `[7]` **Liang Anggang** (**46 menit**)!
  3. Buka tab **Analisis Graf & Konektivitas** → tunjukkan urutan **BFS**, **DFS**, dan status **Simpul Terputus: [8]**.
  4. *(Bonus wow)* Klik sel kuning **`(6,1)`** di grid untuk menunjukkan koridor `[4]` **Basirih Barat** ikut terblokir & terdeteksi sebagai graf tak terhubung!
- **Narasi**:
  > "Bagaimana jika terjadi pemadaman listrik lokal atau banjir di suatu zona? Di panel kanan adalah peta grid kota 8×8. Saat saya picu di koordinat `(2,5)`, method rekursif **Flood Fill 4 arah** menelusuri semua sel gangguan terhubung — ditemukan **4 sel** dan koridor **Landasan Ulin [8]** otomatis ditutup pada graf.
  >
  > Perhatikan di peta kiri: rute ke Banjarbaru otomatis dialihkan oleh algoritma **Dijkstra** melewati **Liang Anggang [7]** dengan waktu baru **46 menit**! Di tab Analisis Graf, kita juga bisa melihat hasil traversal **BFS**, **DFS**, dan fitur pengayaan **deteksi graf tak terhubung** yang langsung menangkap koridor mana saja yang terputus dari Hub."

---

### 5. Audit Baterai (BST + Hapus 2 Anak) & Rekursi Energi (`04:15 – 05:10`)
- **Aksi di Layar**:
  1. Pindah ke tab **Audit Baterai (BST + Rekursi)**.
  2. Ketik `112` di kotak ID Angka → klik **Cari ID (BST)** → tutup popup.
  3. Klik **Min/Max & SoH Terendah** → tunjukkan statistik (`Min BAT-101`, `Max BAT-124`, `SoH Terendah BAT-107`, tinggi pohon, **Total Energi 48,26 kWh**, dan **5 baterai kritis**).
  4. Pilih baris **`BAT-112`** (root ber-2 anak!) → klik **Hapus Simpul BST** → tunjukkan tabel tetap terurut rapi (`inorder`).
- **Narasi**:
  > "Di tab Audit Baterai, 24 unit baterai diindeks memakai **Binary Search Tree** buatan sendiri. Pencarian cepat misalnya ID `112` berjalan rata-rata `O(log n)` dan laporan di tabel sudah otomatis terurut naik lewat traversal **inorder**.
  >
  > Pada tombol statistik, dua method **rekursif** lainnya berjalan langsung di atas pohon BST: menghitung total energi efektif sebesar **48,26 kWh** dan menemukan **5 baterai kritis** dengan kesehatan di bawah 75 persen. Saya juga sudah menambahkan fitur pengayaan **hapus simpul BST dengan dua anak** memakai *inorder successor*. Saat saya hapus `BAT-112` yang merupakan root pohon, struktur BST tetap terjaga dan daftar tetap terurut rapi."

---

### 6. Undo Stack, Simpan CSV & Pengujian Kasus Batas (`05:10 – 05:50`)
- **Aksi di Layar**:
  1. Klik **Undo Aksi (Stack)** **2 kali** (kembalikan `BAT-112` dan buka kembali gangguan zona di peta graf — perhatikan rute balik lagi!).
  2. Klik **Simpan CSV** sebentar untuk menunjukkan fitur *write-back* *(lalu boleh klik Reset Awal bila tak ingin mengubah `data/`)*.
  3. Beralih ke **Terminal PowerShell** → jalankan:
     `java -cp out uas.voltswap.VoltSwapSelfTest`
     Tunjukkan hasil akhir **`RINGKASAN: 53 PASS | 0 FAIL`**.
- **Narasi**:
  > "Kalau operator salah klik, tinggal tekan **Undo Aksi** yang menggunakan **Stack LIFO**. Lihat, `BAT-112` kembali masuk ke BST dan blokade gangguan tadi langsung dibatalkan sehingga rute kembali normal ke 45 menit. Perubahan juga bisa disimpan kembali ke file CSV sebagai fitur pengayaan tambahan.
  >
  > Terakhir, di terminal saya jalankan *automated self-test* mandiri. Seluruh **53 pengujian lulus tanpa gagal**, termasuk empat kasus batas utama: struktur **kosong**, **penuh**, data **tidak ditemukan**, dan **graf tak terhubung**."

---

### 7. Penutup (`05:50 – 06:20`)
- **Aksi di Layar**: Kembali ke tampilan wajah + Dashboard GUI atau ringkasan README di GitHub.
- **Narasi**:
  > "Secara kompleksitas, operasi utama antrean, stack, linked list di ujung, dan rotasi teknisi berjalan konstan **`O(1)`**, pencarian BST rata-rata **`O(log n)`**, *flood fill* **`O(baris × kolom)`**, serta Dijkstra dengan *Min-Heap* buatan sendiri **`O((V + E) log V)`**.
  >
  > Terima kasih atas perhatiannya, kode lengkap VoltSwap sudah tersedia di repositori GitHub pada laporan. Wassalamualaikum / selamat pagi/siang!"
