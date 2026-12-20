# Proposal Proyek UAS PjBL Struktur Data (Checkpoint 1 — Hari 1)

**Judul proyek** : **VoltSwap — Sistem Operasional, Rebalancing, dan Optimasi Rute Stasiun Tukar Baterai Motor Listrik (SPBKLU)**  
**Anggota (NIM)** : `Elfandy Dear Adhani` (`2511016210012` — Kelas **ASD B**) — *Tim Mandiri (1 Orang)*  
**Tanggal** : `20-12-2026`  
**Tema & SDGs** : Ide Mandiri (Koridor Banjarmasin–Banjarbaru) — **SDG 7** (*Energi Bersih & Terjangkau*, Target 7.2 & 7.3), **SDG 11** (*Kota & Permukiman Berkelanjutan*, Target 11.2 transportasi ramah lingkungan), dan **SDG 13** (*Penanganan Perubahan Iklim*, Target 13.2 penurunan emisi sektor transportasi).  
**Masalah nyata** : Transisi motor listrik bagi pengemudi ojek online (ojol) dengan mobilitas 100–150 km/hari terkendala ketimpangan infrastruktur SPBKLU. Berdasarkan data Kementerian ESDM, jumlah SPBKLU di Indonesia naik dari **2.240 unit** (akhir 2024) menjadi **2.690 unit** (November 2026), tetapi pertumbuhannya masih tertinggal dibanding adopsi kendaraan listrik. Akibatnya, di jam sibuk pengemudi sering mendapati baterai penuh habis atau baru terisi sebagian (*range anxiety*), area pinggiran menjadi *dead zone*, dan operator kesulitan memantau penurunan kesehatan baterai (*State of Health / SoH*) serta membagi rute teknisi pengantar baterai secara efisien. Di dunia riset logistik, persoalan ini dikenal sebagai *EV Battery Swapping Station (BSS) Rebalancing Problem*.  
**Pengguna** : Operator jaringan SPBKLU, pengelola armada rental motor listrik ojol, kurir listrik (*last-mile delivery*), serta teknisi lapangan (*battery runner*).

> **Sumber referensi masalah:** Kementerian ESDM (diliput CNN Indonesia, Nov 2026 & Kompas.com, 2024) terkait pertumbuhan jumlah SPBKLU nasional (2.240 → 2.690 unit), serta kajian *EV Battery Swapping Station Rebalancing Problem* (INFORMS / MDPI Logistics).

---

### Pemetaan 7 Struktur Data Wajib (P09–P15)

| Struktur | Dipakai untuk | Alasan memilihnya (vs Alternatif) |
| :--- | :--- | :--- |
| **Rekursi (P09)** | (1) *Flood fill* zona defisit/gangguan listrik di peta grid kota `8x8`; (2) Agregasi total energi efektif (kWh) dan jumlah baterai kritis (`SoH < 75%`) melalui traversal rekursif pohon BST. | Eksplorasi area tetangga pada grid dan perhitungan subtree BST bersifat hierarkis-alami dengan *base case* jelas; lebih ringkas dibanding tumpukan iteratif manual. |
| **Linked List (P10)** | Data master **20 stasiun SPBKLU** (baca CSV, tambah depan/belakang, hapus, cari ID/nama, tampil). | Ukuran armada stasiun dinamis saat ekspansi/penonaktifan, penyisipan `O(1)` di ujung (`head`/`tail`) tanpa perlu realokasi array statis. |
| **Circular List (P11)** | Rotasi giliran **5 teknisi *battery runner*** secara *round-robin*. | Aliran penugasan kembali otomatis ke teknisi pertama setelah teknisi terakhir (`tail.next == head`) dengan perputaran `O(1)` sehingga beban kerja merata. |
| **Stack (P12)** | Riwayat aksi operasional dan fitur **Undo / Rollback** (penambahan/hapus stasiun, antrean restock, penugasan teknisi, update SoH, penutupan zona/jalur). | Prinsip **LIFO** (*Last-In, First-Out*) paling tepat karena pembatalan kesalahan input selalu membalik transaksi yang paling akhir dilakukan (`O(1)`). |
| **Queue (P13)** | Antrean permintaan pengisian ulang (*restock*) dari stasiun yang stok baterai penuhnya kritis (`< 3` unit). | Prinsip **FIFO** (*First-In, First-Out*) menjamin stasiun yang lebih dulu kosong dilayani lebih dahulu; *circular array* memberi `enqueue`/`dequeue` `O(1)`. |
| **BST (P14)** | Indeks **24 unit baterai** terurut berdasarkan `batteryId` untuk pencarian cepat, laporan terurut (*inorder*), cek unit ID terendah/tertinggi (`min`/`max`), dan penghapusan unit rusak. | Pencarian berbasis kunci rata-rata `O(log n)` lebih cepat dari linear scan Linked List (`O(n)`), sekaligus menghasilkan laporan terurut tanpa proses *sorting* ulang. |
| **Graf Berbobot (P15)** | Peta jaringan jalan **10 simpul koridor & 15 sisi berbobot waktu tempuh (menit)** antara *Central Charging Hub* dan SPBKLU; Dijkstra mencari rute tercepat sambil menghindari jalur terganggu, BFS/DFS memeriksa konektivitas. | Jaringan jalan kota adalah relasi *many-to-many* berbobot; Dijkstra + *Min-Heap* menghitung jalur terpendek `O((V+E) log V)`, dan BFS mendeteksi stasiun terisolasi. |

---

### Fitur Pengayaan yang Dipilih (Tim 1 Orang Wajib Minimal 1 — Diimplementasikan 5)
1. **GUI Visual Interaktif (`javax.swing` + `Graphics2D`)** berdampingan dengan aplikasi konsol (*dual-mode*, peluang bonus +5).
2. **Simpan perubahan kembali ke file CSV** (*CSV write-back*).
3. **Hapus simpul BST dengan dua anak** menggunakan *inorder successor*.
4. **Priority Queue buatan sendiri (`MinHeapPriorityQueue`)** untuk algoritma Dijkstra.
5. **Deteksi graf tak terhubung** saat penutupan zona memutus akses ke suatu koridor.

---

### Pembagian Tugas & Rencana 7 Hari (Tim 1 Orang)
Seluruh modul dikerjakan mandiri dengan riwayat *commit* harian GitHub: **Hari 1** (analisis masalah, dataset CSV, proposal) → **Hari 2** (entitas domain, Linked List, Circular List, CSV reader) → **Hari 3** (Stack Undo & Queue Restock) → **Hari 4** (BST + delete 2 anak & Rekursi — *Checkpoint 2: 5/7 struktur*) → **Hari 5** (Min-Heap PQ, Graf Berbobot, BFS/DFS, Dijkstra, deteksi tak terhubung) → **Hari 6** (GUI Swing, CSV writer, uji kasus batas, laporan 6–10 hal, video demo 5–7 mnt) → **Hari 7** (presentasi & tanya jawab UAS).
