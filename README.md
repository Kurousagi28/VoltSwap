# VoltSwap — EV Battery Swap Station (SPBKLU) Operations & Route Optimization Engine

Aplikasi manajemen operasional, *rebalancing* stok baterai, penugasan teknisi lapangan (*battery runner*), pemetaan zona gangguan listrik, dan optimasi rute pengantaran pada jaringan **SPBKLU** (studi kasus koridor Banjarmasin–Banjarbaru, SDGs 7, 11, dan 13).

![VoltSwap Control Center](docs/screenshots/gui_dashboard_preview.png)

- **Bahasa**: Java 17+ (diuji pada JDK 24.0.2, *zero external dependency*)
- **Paket**: `uas.voltswap`
- **Tampilan**: Dual-mode (**Dashboard Visual Desktop Java Swing** + **Menu Konsol Interaktif**)

## 7 Struktur Data Buatan Sendiri (P09–P15)

| Materi | Kelas File | Peran Nyata di VoltSwap |
| :--- | :--- | :--- |
| **P09 — Rekursi** | `RecursionAnalytics.java` | *Flood fill* zona defisit/gangguan di grid `8×8`, total energi efektif kWh & jumlah baterai kritis dari BST |
| **P10 — Linked List** | `StationLinkedList.java` | Data master **20 stasiun SPBKLU** (insert depan/belakang, hapus, cari, tampil) |
| **P11 — Circular Linked List** | `TechnicianCircularList.java` | Rotasi giliran **5 teknisi *battery runner*** secara *round-robin* |
| **P12 — Stack** | `ActionStack.java` | Riwayat transaksi & **Undo / Rollback** LIFO |
| **P13 — Queue** | `RestockQueue.java` | Antrean permintaan *restock* stasiun kritis FIFO (*circular array*) |
| **P14 — BST** | `BatteryBST.java` | Indeks **24 unit baterai** by ID (search, inorder/preorder/postorder, min, max, **delete 2 anak**) |
| **P15 — Graf Berbobot** | `CityRoadGraph.java` | Peta jalan **10 simpul & 15 sisi berbobot menit** (BFS, DFS, Dijkstra + `MinHeapPriorityQueue`, deteksi graf tak terhubung) |

**Fitur Pengayaan yang Diimplementasikan (5 dari 7 pilihan):**
1. GUI Visual Desktop (`javax.swing` + `Graphics2D`)
2. Simpan perubahan kembali ke CSV (`CsvStorage.saveAll`)
3. Hapus simpul BST dua anak (*inorder successor*)
4. Priority Queue buatan sendiri (`MinHeapPriorityQueue`)
5. Deteksi graf tak terhubung (`findUnreachableVertices`)

> Tidak ada struktur inti yang menggunakan `java.util.LinkedList`, `Stack`, `ArrayDeque`, `TreeMap`, maupun `java.util.PriorityQueue`. Pustaka `ArrayList` hanya dipakai untuk *adjacency list* di `CityRoadGraph` sesuai izin panduan UAS.

## Struktur Folder

```text
c:\Proyek ASD UAS\
├── data/                         # Dataset awal CSV (20 stasiun, 24 baterai, 5 teknisi, graf 10/15, grid 8x8)
├── docs/
│   └── screenshots/              # Diagram arsitektur & tangkapan layar GUI
├── src/uas/voltswap/
│   ├── MainConsole.java          # Menu konsol interaktif + simulasi demo + launcher GUI
│   ├── VoltSwapSelfTest.java     # Pengujian otomatis 53 skenario & 4 kasus batas
│   ├── model/                    # SwapStation, BatteryPack, Technician, RestockRequest, ActionLog
│   ├── datastructures/           # 7 struktur data wajib + MinHeapPriorityQueue
│   ├── io/CsvStorage.java        # Baca & simpan ulang CSV
│   ├── service/VoltSwapService.java
│   └── ui/VoltSwapGuiApp.java    # Dashboard visual Java Swing
└── .gitignore
```

## Cara Kompilasi & Menjalankan

Jalankan perintah berikut dari **root folder proyek** (PowerShell / Windows):

```powershell
# 1. Kompilasi seluruh file Java (UTF-8)
New-Item -ItemType Directory -Force -Path out | Out-Null
$files = Get-ChildItem -Recurse -Filter *.java -Path src | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -d out $files

# 2. Jalankan Mode Konsol Interaktif (bisa membuka GUI lewat menu 11)
java -cp out uas.voltswap.MainConsole

# 3. Atau langsung buka Dashboard Visual GUI (Swing)
java -cp out uas.voltswap.ui.VoltSwapGuiApp

# 4. Jalankan Simulasi Skenario Demo Otomatis di Konsol
java -cp out uas.voltswap.MainConsole --demo

# 5. Jalankan Pengujian Otomatis Kasus Batas (62 PASS / 0 FAIL)
java -cp out uas.voltswap.VoltSwapSelfTest
```

*(Untuk macOS/Linux, ganti perintah pengumpulan file dengan `javac -encoding UTF-8 -d out $(find src -name '*.java')`.)*
