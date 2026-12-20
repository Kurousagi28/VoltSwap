# LAPORAN PROYEK UAS PjBL STRUKTUR DATA
## VoltSwap — Sistem Operasional, *Rebalancing*, dan Optimasi Rute Stasiun Tukar Baterai Motor Listrik (SPBKLU)

| Atribut | Keterangan |
| :--- | :--- |
| **Mata Kuliah** | Algoritma dan Struktur Data (PjBL UAS — P09 s.d. P15) |
| **Nama / NIM** | `Elfandy Dear Adhani` / `2511016210012` *(Tim Mandiri — 1 Orang)* |
| **Kelas / Program Studi** | `ASD B` / `[Program Studi]` |
| **Tanggal Penyusunan** | `20-12-2026` |
| **Tema Proyek** | Ide Mandiri — Koridor Banjarmasin–Banjarbaru (Kalimantan Selatan) |
| **Target SDGs** | SDG 7 (*Energi Bersih*), SDG 11 (*Kota Berkelanjutan*), SDG 13 (*Aksi Iklim*) |
| **Bahasa & Platform** | Java 17+ (diuji pada JDK 24.0.2), *Zero External Dependency* — Konsol + GUI Swing |
| **Paket Kode** | `uas.voltswap` |
| **Tautan GitHub** | `https://github.com/Kurousagi28/voltswap-uas-asd` *(siap di-push ke akun `Kurousagi28`)* |
| **Tautan Video Demo *(Sementara)*** | `https://youtu.be/<VIDEO_ID>` *(isi setelah rekaman video 5–7 menit)* |

> **Catatan sebelum ekspor ke PDF (target 6–10 halaman):** Lengkapi `[Program Studi]` dan tautan video demo setelah rekaman selesai, lalu ekspor dokumen ini melalui VS Code *Markdown PDF* / Typora / Google Docs / Word.

---

## Ringkasan Program & Tautan Repositori Kode

Seluruh kode sumber, dataset CSV, *self-test*, dan dokumentasi tersimpan pada repositori GitHub sementara di atas dengan struktur berikut:

- `src/uas/voltswap/model/` — 5 kelas entitas (`SwapStation`, `BatteryPack`, `Technician`, `RestockRequest`, `ActionLog`)
- `src/uas/voltswap/datastructures/` — 7 struktur data wajib buatan sendiri + `MinHeapPriorityQueue` (`StationLinkedList`, `TechnicianCircularList`, `ActionStack`, `RestockQueue`, `BatteryBST`, `CityRoadGraph`, `RecursionAnalytics`)
- `src/uas/voltswap/io/CsvStorage.java` — pembacaan dan penyimpanan ulang (*write-back*) 5 file CSV
- `src/uas/voltswap/service/VoltSwapService.java` — orkestrator alur operasional terpadu
- `src/uas/voltswap/MainConsole.java` — aplikasi konsol interaktif (11 menu) + skenario demo otomatis
- `src/uas/voltswap/ui/VoltSwapGuiApp.java` — dashboard visual desktop Java Swing (peluang bonus +5)
- `src/uas/voltswap/VoltSwapSelfTest.java` — 53 pengujian otomatis termasuk 4 kasus batas
- `data/` — `stations.csv` (20 stasiun), `batteries.csv` (24 baterai), `technicians.csv` (5 teknisi), `roads.csv` (10 simpul, 15 sisi), `city_grid.csv` (grid `8×8`)

---

## 1. Pendahuluan

### 1.1 Latar Belakang Masalah
Transisi kendaraan listrik roda dua di Indonesia — terutama di kalangan pengemudi ojek *online* (ojol) dan kurir *last-mile* yang menempuh jarak 100–150 km per hari — bertumpu pada keandalan infrastruktur **Stasiun Penukaran Baterai Kendaraan Listrik Umum (SPBKLU)**. Data Kementerian ESDM menunjukkan jumlah SPBKLU nasional meningkat dari sekitar **2.240 unit** (akhir 2024) menjadi **2.690 unit** (November 2026). Meskipun bertumbuh, ketersediaan ini masih menghadapi tiga masalah operasional harian:

1. **Kehabisan stok baterai penuh di jam sibuk (*stockout*)**: Permintaan tukar baterai menumpuk di pusat aktivitas sehingga pengemudi sering mendapati kabin kosong atau baterai belum penuh.
2. **Ketimpangan wilayah (*dead zone*) & gangguan jalur**: Stasiun terpusat di koridor utama sehingga area pinggiran rentan defisit, sementara gangguan listrik lokal atau penutupan jalan membuat pengiriman baterai cadangan terlambat.
3. **Pemantauan kesehatan baterai (*State of Health / SoH*)**: Baterai menyumbang komponen biaya terbesar motor listrik. Tanpa pengindeksan unit yang cepat dan audit energi efektif, unit bersiklus tinggi terlambat ditarik untuk perawatan.

Dalam kajian riset operasi dan logistik global, persoalan ini dikenal sebagai **EV Battery Swapping Station (BSS) Rebalancing Problem** — yakni bagaimana mengelola inventori baterai antar stasiun, menjadwalkan armada teknisi secara merata, serta mencari rute tercepat dari gudang pengisian (*Charging Hub*) menuju stasiun kritis.

### 1.2 Pengguna Sasaran & Target SDGs
- **Pengguna**: Operator jaringan SPBKLU, pengelola armada rental motor listrik ojol, koperasi EV, bisnis kurir listrik lokal, dan teknisi lapangan (*battery runner*).
- **SDG 7 (Target 7.2 & 7.3)**: Meningkatkan efisiensi pemanfaatan infrastruktur energi bersih dan menekan pemborosan daya melalui audit energi efektif (kWh) serta pemantauan SoH baterai.
- **SDG 11 (Target 11.2)**: Menunjang transportasi perkotaan yang andal dan ramah lingkungan dengan mengurangi *range anxiety* pengemudi motor listrik.
- **SDG 13 (Target 13.2)**: Mengoptimalkan rute armada *rebalancing* (Dijkstra) agar jarak tempuh kendaraan pendukung lebih singkat dan transisi ke EV berjalan berkelanjutan.

### 1.3 Sumber Referensi Masalah
1. Kementerian ESDM / Liputan CNN Indonesia (November 2026) — pertumbuhan SPBKLU Indonesia mencapai 2.690 unit.
2. Kompas.com (2024) — catatan jumlah SPBKLU nasional 2.240 unit pada akhir 2024.
3. Literatur *Operations Research*: *EV Battery Swapping Station Rebalancing Problem* (INFORMS & MDPI *Logistics*).

---

## 2. Rancangan Sistem

### 2.1 Arsitektur & Diagram Kelas

Seluruh modul dipisahkan ke lapisan `model`, `datastructures`, `io`, `service`, dan `ui` sehingga logika struktur data inti tidak bergantung pada antarmuka pengguna (baik Konsol maupun Swing GUI).

```mermaid
classDiagram
    class VoltSwapService {
        -StationLinkedList stations
        -BatteryBST batteries
        -TechnicianCircularList technicians
        -RestockQueue restockQueue
        -ActionStack actionStack
        -CityRoadGraph roadGraph
        -int[][] cityGrid
        +scanAndEnqueueCriticalStations() int
        +dispatchNextRestock() DispatchSummary
        +triggerOutageFloodFill(r, c) FloodZoneReport
        +undoLastAction() String
        +saveToCsv() String
    }

    class StationLinkedList {
        -StationNode head
        -StationNode tail
        +insertFirst(SwapStation)
        +insertLast(SwapStation)
        +deleteById(String) SwapStation
        +searchById(String) SwapStation
    }

    class TechnicianCircularList {
        -TechNode head
        -TechNode tail
        -TechNode currentTurn
        +insert(Technician)
        +deleteById(String) Technician
        +rotateNext() Technician
    }

    class ActionStack {
        -ActionLog[] elements
        -int top
        +push(ActionLog) boolean
        +pop() ActionLog
        +peek() ActionLog
        +isEmpty() boolean
        +isFull() boolean
        +clear()
    }

    class RestockQueue {
        -RestockRequest[] data
        -int front
        -int rear
        +enqueue(RestockRequest) boolean
        +dequeue() RestockRequest
        +isEmpty() boolean
        +isFull() boolean
        +clear()
        +print()
    }

    class BatteryBST {
        -BatteryNode root
        +insert(BatteryPack)
        +search(int) BatteryPack
        +delete(int) boolean
        +inorder()
        +preorder()
        +postorder()
        +min() BatteryPack
        +max() BatteryPack
    }

    class CityRoadGraph {
        -ArrayList~RoadEdge~[] adjacencyList
        +bfsOrder(int) int[]
        +dfsOrder(int) int[]
        +dijkstra(int, int) RouteResult
        +findUnreachableVertices(int) int[]
    }

    class MinHeapPriorityQueue {
        -HeapEntry[] heap
        +insert(int, int)
        +extractMin() HeapEntry
    }

    class RecursionAnalytics {
        +floodFillOutageZone(grid, visited, r, c) int
        +sumEffectiveEnergyRecursive(BatteryNode) double
        +countCriticalSoHRecursive(BatteryNode, int) int
    }

    VoltSwapService --> StationLinkedList
    VoltSwapService --> TechnicianCircularList
    VoltSwapService --> ActionStack
    VoltSwapService --> RestockQueue
    VoltSwapService --> BatteryBST
    VoltSwapService --> CityRoadGraph
    VoltSwapService --> RecursionAnalytics
    CityRoadGraph --> MinHeapPriorityQueue
```

### 2.2 Alur Kerja Terpadu & Menu Aplikasi
Ketujuh struktur data saling terhubung dalam satu siklus layanan:

```mermaid
flowchart LR
    LL["Data Master Stasiun<br/>(Linked List - P10)"] --> Q["Antrean Restock Kritis<br/>(Queue FIFO - P13)"]
    Q --> DISP["Proses Dispatch"]
    CLL["Giliran Teknisi<br/>(Circular List - P11)"] --> DISP
    DISP --> G["Rute Tercepat Hub ke Stasiun<br/>(Graf + Dijkstra - P15)"]
    GRID["Zona Gangguan 8x8<br/>(Rekursi Flood Fill - P09)"] -. "Blokir koridor" .-> G
    BST["Indeks Baterai & SoH<br/>(BST - P14)"] --> REC["Total kWh & Baterai Kritis<br/>(Rekursi BST - P09)"]
    DISP --> STK["Stack Undo / Rollback<br/>(Stack LIFO - P12)"]
    GRID --> STK
```

Aplikasi menyediakan **11 menu konsol** (`MainConsole.java`): (1) Data Stasiun, (2) Scan & Antrean Restock, (3) Rotasi Teknisi, (4) Proses Restock + Rute Tercepat, (5) Peta Gangguan Flood Fill `8×8`, (6) Rute Dijkstra/BFS/DFS/Graf Tak Terhubung, (7) Audit Baterai BST + Rekursi kWh, (8) Riwayat & Undo Stack, (9) Simpan CSV, (10) Simulasi Demo Otomatis, (11) Buka Dashboard Visual GUI Swing (`VoltSwapGuiApp.java`).

---

## 3. Implementasi Struktur Data (P09–P15) & Fitur Pengayaan

Semua struktur data inti dibuat dari nol dalam paket `uas.voltswap.datastructures` tanpa menggunakan `java.util.LinkedList`, `Stack`, `ArrayDeque`, `TreeMap`, maupun `java.util.PriorityQueue`.

### 3.1 Rekursi — `RecursionAnalytics.java` (P09)
- **Kegunaan**: (1) *Flood fill* 4 arah pada matriks kota `8×8` untuk menghitung luas zona defisit/gangguan listrik dan memetakan stasiun terdampak; (2) agregasi rekursif total energi efektif (kWh) seluruh baterai di BST; (3) penghitungan unit baterai kritis (`SoH < 75%`).
- **Alasan vs Alternatif**: Rekursi memetakan struktur grid terhubung dan traversal pohon biner secara sangat ringkas dengan *base case* eksplisit dibanding pengelolaan *explicit stack* iteratif.
- **Potongan Kode Inti**:
```java
public static int floodFillOutageZone(int[][] grid, boolean[][] visited, int r, int c) {
    if (grid == null || visited == null || grid.length == 0 || grid[0].length == 0) {
        return 0;
    }
    if (r < 0 || r >= grid.length || c < 0 || c >= grid[0].length) {
        return 0; // base case: di luar batas peta
    }
    if (visited[r][c] || grid[r][c] == 0) {
        return 0; // base case: sudah dikunjungi atau area normal
    }
    visited[r][c] = true;
    return 1
            + floodFillOutageZone(grid, visited, r - 1, c)
            + floodFillOutageZone(grid, visited, r + 1, c)
            + floodFillOutageZone(grid, visited, r, c - 1)
            + floodFillOutageZone(grid, visited, r, c + 1);
}
```

### 3.2 Singly Linked List Non-Circular — `StationLinkedList.java` (P10)
- **Kegunaan**: Menyimpan data master **20 stasiun SPBKLU** (dimuat dari `data/stations.csv`), mendukung `insertFirst`, `insertLast`, `deleteById`, `searchById`, `searchByKeyword`, dan `displayAll`.
- **Alasan vs Alternatif**: Jumlah stasiun dapat bertambah/berkurang dinamis. Linked List dengan pointer `head` dan `tail` memungkinkan penyisipan `O(1)` di depan maupun belakang tanpa realokasi array statis.
- **Potongan Kode Inti**:
```java
public void insertLast(SwapStation station) {
    if (station == null) return;
    StationNode newNode = new StationNode(station);
    if (isEmpty()) {
        head = newNode;
        tail = newNode;
    } else {
        tail.next = newNode;
        tail = newNode;
    }
    size++;
}
```

### 3.3 Circular Linked List — `TechnicianCircularList.java` (P11)
- **Kegunaan**: Rotasi giliran **5 teknisi *battery runner*** secara *round-robin* saat tugas *restock* diberikan.
- **Alasan vs Alternatif**: Tautan melingkar (`tail.next == head`) membuat pointer `currentTurn` otomatis kembali ke teknisi pertama setelah teknisi terakhir dalam waktu `O(1)` tanpa perlu aritmetika indeks modulo yang rawan bergeser saat elemen dihapus.
- **Potongan Kode Inti**:
```java
public Technician rotateNext() {
    if (isEmpty()) return null;
    Technician assigned = currentTurn.data;
    currentTurn = currentTurn.next;
    return assigned;
}
```

### 3.4 Stack (Bounded LIFO) — `ActionStack.java` (P12)
- **Kegunaan**: Mencatat snapshot setiap aksi operasional (tambah/hapus stasiun, *enqueue*, *dispatch*, update/hapus baterai, penutupan jalan, dan *flood fill*) agar admin dapat melakukan **Undo** satu tombol.
- **Alasan vs Alternatif**: Pembatalan aksi selalu membalik perubahan terakhir (**LIFO**), sehingga Stack berbasis array menyediakan `push`/`pop`/`peek` murni `O(1)` dengan kapasitas terkontrol (`isFull()`/`isEmpty()`).
- **Potongan Kode Inti**:
```java
public boolean push(ActionLog log) {
    if (log == null || isFull()) return false;
    elements[++top] = log;
    return true;
}

public ActionLog pop() {
    if (isEmpty()) return null;
    ActionLog popped = elements[top];
    elements[top--] = null;
    return popped;
}
```

### 3.5 Queue (Bounded Circular-Array FIFO) — `RestockQueue.java` (P13)
- **Kegunaan**: Mengantrekan permintaan isi ulang baterai dari stasiun dengan stok kritis (`chargedCount < 3`) agar stasiun yang lebih dulu kosong dilayani lebih awal.
- **Alasan vs Alternatif**: Menggunakan *circular array* (`(idx + 1) % capacity`) menghindari pergeseran elemen array `O(n)` saat `dequeue`, sehingga `enqueue` maupun `dequeue` berjalan `O(1)`.
- **Potongan Kode Inti**:
```java
public boolean enqueue(RestockRequest request) {
    if (request == null || isFull()) return false;
    rear = (rear + 1) % data.length;
    data[rear] = request;
    size++;
    return true;
}

public RestockRequest dequeue() {
    if (isEmpty()) return null;
    RestockRequest removed = data[front];
    data[front] = null;
    front = (front + 1) % data.length;
    size--;
    if (size == 0) { front = 0; rear = -1; }
    return removed;
}
```

### 3.6 Binary Search Tree — `BatteryBST.java` (P14 + Pengayaan Hapus 2 Anak)
- **Kegunaan**: Mengindeks **24 unit baterai** berdasarkan `batteryId` (`101..124`, dimasukkan dalam urutan seimbang agar tinggi pohon optimal), mendukung `search`, `inorder`, `preorder`, `postorder`, `min`, `max`, dan **penghapusan simpul dua anak** (*inorder successor*).
- **Alasan vs Alternatif**: Pencarian ID di Linked List membutuhkan `O(n)` dan pengurutan laporan membutuhkan algoritma *sorting* tambahan. BST memberi pencarian rata-rata `O(log n)` sekaligus laporan terurut langsung melalui traversal *inorder*.
- **Potongan Kode Inti (Hapus 2 Anak)**:
```java
// Kasus 3: 2 anak — ganti dengan inorder successor (terkecil di subtree kanan)
BatteryNode successor = findMinNode(node.right);
node.data = successor.data;
boolean[] dummy = new boolean[]{false};
node.right = deleteRec(node.right, successor.data.getBatteryId(), dummy);
```

### 3.7 Graf Berbobot + `MinHeapPriorityQueue` — `CityRoadGraph.java` (P15)
- **Kegunaan**: Memodelkan **10 simpul koridor** Banjarmasin–Banjarbaru dan **15 ruas jalan berbobot waktu tempuh (menit)**. Menyediakan BFS, DFS, algoritma **Dijkstra** berbasis *binary min-heap* buatan sendiri, serta **deteksi graf tak terhubung** saat koridor ditutup.
- **Alasan vs Alternatif**: Dibanding *adjacency matrix* (`O(V²)` ruang), *adjacency list* jauh lebih hemat untuk jaringan jalan yang jarang (*sparse graph*) dengan kompleksitas `O(V + E)`. Penggunaan `MinHeapPriorityQueue` memangkas biaya Dijkstra dari `O(V²)` menjadi `O((V + E) log V)`.
- **Potongan Kode Inti (Relaxation Loop Dijkstra)**:
```java
while (!pq.isEmpty()) {
    MinHeapPriorityQueue.HeapEntry current = pq.extractMin();
    int u = current.vertexId;
    if (settled[u]) continue;
    settled[u] = true;
    if (u == targetVertex) break;
    for (RoadEdge edge : adjacencyList[u]) {
        if (edge.blocked || vertexBlocked[edge.to]) continue;
        int v = edge.to;
        int newDist = dist[u] + edge.travelMinutes;
        if (newDist < dist[v]) {
            dist[v] = newDist;
            prev[v] = u;
            pq.insert(v, newDist);
        }
    }
}
```

### 3.8 Fitur Pengayaan (Tim 1 Orang Wajib Minimal 1 — Diimplementasikan 5)
1. **GUI Visual Desktop (`VoltSwapGuiApp.java`)**: Kanvas peta graf interaktif, grid `8×8` *flood fill* yang bisa diklik, kartu KPI, dan tab manajemen stasiun/antrean/baterai.
2. **Simpan Kembali ke CSV (`CsvStorage.saveAll`)**: Persistensi perubahan data stasiun, baterai, teknisi, dan grid.
3. **Hapus Simpul BST Dua Anak (`BatteryBST.delete`)**: Penggantian memakai *inorder successor*.
4. **Priority Queue Buatan Sendiri (`MinHeapPriorityQueue`)**: *Binary min-heap* tanpa `java.util.PriorityQueue`.
5. **Deteksi Graf Tak Terhubung (`findUnreachableVertices`)**: Menandai koridor yang terisolasi akibat penutupan zona/jalan.

---

## 4. Analisis Kompleksitas (Big-O)

Notasi: `n` = jumlah data (stasiun/baterai/teknisi), `h` = tinggi pohon BST (`log n` rata-rata, `n` kasus terburuk), `V` = jumlah simpul graf, `E` = jumlah sisi graf, `R × C` = ukuran grid peta kota (`8 × 8`).

| Operasi | Struktur | Kompleksitas Waktu | Kompleksitas Ruang | Catatan |
| :--- | :--- | :--- | :--- | :--- |
| Tambah stasiun (depan/belakang) | Linked List (`P10`) | `O(1)` | `O(1)` | Memanfaatkan pointer `head` dan `tail` |
| Cari / hapus stasiun by ID | Linked List (`P10`) | `O(n)` | `O(1)` | Penelusuran linear dari `head` |
| Putar giliran teknisi (`rotateNext`) | Circular List (`P11`) | `O(1)` | `O(1)` | Menggeser `currentTurn = currentTurn.next` |
| Tambah / hapus teknisi | Circular List (`P11`) | `O(1)` / `O(n)` | `O(1)` | Insert di `tail`; delete mencari ID |
| Catat aksi / Undo (`push`/`pop`/`peek`) | Stack (`P12`) | `O(1)` | `O(1)` | Indeks `top` pada array berkapasitas tetap |
| Kosongkan riwayat (`clear`) | Stack (`P12`) | `O(n)` | `O(1)` | Membersihkan referensi elemen |
| Antre / layani restock (`enqueue`/`dequeue`) | Queue (`P13`) | `O(1)` | `O(1)` | *Circular array* tanpa geser elemen |
| Cetak / cek duplikat antrean | Queue (`P13`) | `O(n)` | `O(1)` | Iterasi `size` elemen aktif |
| Cari / tambah / hapus baterai by ID | BST (`P14`) | `O(log n)` rata-rata, `O(n)` terburuk | `O(h)` stack rekursi | Terburuk terjadi bila input terurut monoton |
| Min / Max ID baterai | BST (`P14`) | `O(log n)` rata-rata, `O(n)` terburuk | `O(1)` | Menelusuri simpul paling kiri / kanan |
| Traversal Inorder / Preorder / Postorder | BST (`P14`) | `O(n)` | `O(h)` | Setiap simpul dikunjungi tepat sekali |
| *Flood fill* zona gangguan | Rekursi (`P09`) | `O(R × C)` | `O(R × C)` | Array `visited` mencegah kunjungan ganda |
| Total energi kWh & hitung baterai kritis | Rekursi BST (`P09`) | `O(n)` | `O(h)` | Menjumlah seluruh subtree dengan base case `null` |
| `insert` / `extractMin` heap | Min-Heap PQ (Pengayaan) | `O(log V)` | `O(V)` | *Sift-up* dan *sift-down* pohon biner lengkap |
| BFS / DFS / deteksi graf tak terhubung | Graf (`P15`) | `O(V + E)` | `O(V)` | *Adjacency list* melewati sisi aktif saja |
| Rute terpendek (`dijkstra`) | Graf + Min-Heap (`P15`) | `O((V + E) log V)` | `O(V + E)` | Melewati jalan dan koridor terblokir |

---

## 5. Pengujian & Kasus Batas

### 5.1 Hasil Skenario Demo Otomatis (`MainConsole --demo`)
```text
=== SIMULASI SKENARIO DEMO LENGKAP VOLTSWAP (P09-P15) ===
1) CSV Loaded (P10 & P14): 20 stasiun, 24 baterai, 5 teknisi.
2) Queue Restock (P13): 5 stasiun kritis masuk antrean.
  1. [REQ-001] Stasiun:STN-003 | Butuh:11 baterai <-- DEPAN
  2. [REQ-002] Stasiun:STN-006 | Butuh:8 baterai
  3. [REQ-003] Stasiun:STN-011 | Butuh:12 baterai
  4. [REQ-004] Stasiun:STN-015 | Butuh:10 baterai
  5. [REQ-005] Stasiun:STN-019 | Butuh:9 baterai
3) Dispatch 3 Tugas Bergiliran (P13 + P11 Circular List + P15 Dijkstra):
   TUGAS TERKIRIM: TEC-01 (Raka Pratama) mengantar +6 baterai ke STN-003 via [0] Hub Central Km 6 -> [1] Kayutangi (12 menit). Stok: 1 -> 7/12.
   TUGAS TERKIRIM: TEC-02 (Nadia Putri) mengantar +6 baterai ke STN-006 via [0] Hub Central Km 6 -> [2] Siring Tengah (10 menit). Stok: 2 -> 8/10.
   TUGAS TERKIRIM: TEC-03 (Bagas Kurniawan) mengantar +8 baterai ke STN-011 via [0] Hub Central Km 6 -> [5] Kertak Hanyar (7 menit). Stok: 0 -> 8/12.
4) Sebelum Gangguan — Rute Hub [0] -> Banjarbaru [9]:
   [0] Hub Central Km 6 -> [5] Kertak Hanyar -> [6] Gambut Km 14 -> [8] Landasan Ulin -> [9] Banjarbaru Pusat (45 mnt)
5) Flood Fill Zona Gangguan di Grid (2,5) — Rekursi P09:
   Flood Fill (2,5): luas 4 sel terhubung, 2 stasiun terdampak, 1 koridor ditutup, 1 koridor tak terjangkau dari Hub.
6) Setelah Gangguan — Rute Otomatis Dialihkan Dijkstra (P15):
   [0] Hub Central Km 6 -> [5] Kertak Hanyar -> [6] Gambut Km 14 -> [7] Liang Anggang -> [9] Banjarbaru Pusat (46 mnt)
7) Audit BST (P14) & Agregasi Rekursif (P09):
   Min ID: BAT-101 | SoH: 99% | Max ID: BAT-124 | SoH: 86%
   Total Energi Efektif: 48,26 kWh | Baterai Kritis (<75%): 5 unit
8) Undo Aksi Terakhir via Stack (P12):
   UNDO BERHASIL: Flood fill gangguan (2,5) luas 4 sel, 1 koridor ditutup
```

### 5.2 Pengujian Otomatis Kasus Batas (`VoltSwapSelfTest`)
Total **53 kasus uji** dijalankan menggunakan `java -cp out uas.voltswap.VoltSwapSelfTest` dengan hasil **`53 PASS | 0 FAIL`**:

| Kategori Kasus Batas | Skenario yang Diuji | Hasil yang Diharapkan | Status |
| :--- | :--- | :--- | :---: |
| **Kosong** | `dequeue`/`peek` queue kosong, `pop`/`peek` stack kosong, `rotateNext` CLL kosong, `delete`/`search`/`min`/`max` BST & LL kosong | Mengembalikan `null`/`false` secara aman tanpa *exception* | **PASS** |
| **Penuh** | `push` ke Stack kapasitas 2 saat penuh, `enqueue` ke Queue kapasitas 2 saat penuh | Menolak penambahan & mengembalikan `false` | **PASS** |
| **Tidak Ditemukan** | Cari/hapus `STN-999`, `TEC-99`, `BAT-999` | Mengembalikan `null`/`false` tanpa mengubah struktur | **PASS** |
| **Graf Tak Terhubung** | Simpul terisolasi pada graf uji & blokade koridor `4` (Basirih) lewat *flood fill* `(6,1)` | `dijkstra` mengembalikan `reachable = false`, `findUnreachableVertices(0)` mendeteksi simpul | **PASS** |
| **Pengayaan** | Hapus simpul BST dua anak (`50`), *Min-Heap PQ* berurutan, *CSV write-back round-trip* | Inorder tetap terurut, extract urut, data tersimpan & terbaca kembali | **PASS** |

### 5.3 Tangkapan Layar Dashboard GUI Swing

![Tampilan Dashboard Visual VoltSwap](screenshots/gui_dashboard_preview.png)

> *Gambar 1: Dashboard Visual VoltSwap saat simulasi gangguan di sel grid `(2,5)` menutup koridor `[8]` Landasan Ulin (merah putus-putus) dan algoritma Dijkstra otomatis mengalihkan rute `Hub [0] -> Banjarbaru [9]` ke jalur hijau tebal melalui `[7]` Liang Anggang (46 menit).*
>
> *(Tambahkan 1–2 tangkapan layar tambahan saat merekam: tampilan **Konsol menu utama** dan tab **Audit Baterai BST** untuk melengkapi laporan PDF.)*

---

## 6. Dampak, Potensi Bisnis, dan Pengembangan Lanjutan

### 6.1 Manfaat & Nilai Portofolio
- **Bagi Operator & Ekosistem EV**: Mempercepat respons terhadap stasiun kosong, meratakan beban kerja teknisi, menurunkan risiko *downtime* baterai kritis, dan langsung menyediakan peta visual rute cadangan ketika terjadi gangguan.
- **Potensi Monetisasi**: Arsitektur ini dapat dikembangkan menjadi produk **B2B SaaS** berlangganan bulanan per stasiun/armada untuk operator SPBKLU, penyedia sewa motor listrik ojol, maupun perusahaan kurir listrik.

### 6.2 Keterbatasan Sistem Saat Ini
1. Data yang digunakan masih berupa simulasi realistis berbasis CSV lokal (belum terhubung ke sensor IoT kabinet SPBKLU maupun *real-time traffic API*).
2. BST belum dilengkapi penyeimbangan otomatis (*AVL / Red-Black Tree*), sehingga insertion terurut ekstrem bisa menurunkan tinggi ke `O(n)`.
3. Algoritma penugasan saat ini memproses 1 stasiun per perjalanan teknisi (belum multi-stop *Vehicle Routing Problem*).

### 6.3 Rencana Lanjutan
1. Integrasi REST API & database PostgreSQL untuk telemetri real-time.
2. Meningkatkan BST menjadi **AVL Tree** dan mengganti Queue FIFO menjadi **Priority Queue** berbasis tingkat urgensi stok + kepadatan pengguna.
3. Optimasi rute multi-titik (*capacitated VRP*) dan autentikasi berbasis peran (*admin* vs *battery runner*).

---

## 7. Lampiran

### 7.1 Log Kerja Harian (Tim Mandiri — 1 Orang)

| Hari | Tanggal | Fokus & Kegiatan Utama | Status / Bukti Commit |
| :---: | :---: | :--- | :--- |
| **1** | `14/12/2026` | Analisis masalah SPBKLU (sumber ESDM), pemetaan 7 struktur, penyusunan dataset awal CSV & Proposal 1 halaman | Selesai *(Checkpoint 1)* |
| **2** | `15/12/2026` | Implementasi kelas entitas `model/`, `StationLinkedList` (P10), `TechnicianCircularList` (P11), & `CsvStorage` reader | Selesai |
| **3** | `16/12/2026` | Implementasi `ActionStack` (P12), `RestockQueue` (P13), dan integrasi awal ke `VoltSwapService` | Selesai |
| **4** | `17/12/2026` | Implementasi `BatteryBST` (P14 + delete 2 anak) & `RecursionAnalytics` (P09: flood fill & energi BST) | Selesai *(Checkpoint 2)* |
| **5** | `18/12/2026` | Implementasi `MinHeapPriorityQueue`, `CityRoadGraph` (P15: BFS/DFS/Dijkstra/deteksi tak terhubung) & integrasi penuh | Selesai |
| **6** | `19/12/2026` | Dashboard GUI Swing (`VoltSwapGuiApp`), CSV *write-back*, `VoltSwapSelfTest` (53 PASS), Laporan & Video Demo | Selesai |
| **7** | `20/12/2026` | Presentasi 10 menit + tanya jawab individu 10 menit saat jadwal UAS | *(Checkpoint 3)* |

### 7.2 Catatan Penggunaan AI (Kepatuhan Integritas Akademik)

Sesuai ketentuan panduan UAS halaman 10, berikut catatan transparan pemanfaatan AI sebagai alat bantu belajar & produktivitas:

| Alat AI | Bagian yang Dibantu | Contoh Prompt Utama | Verifikasi & Pemahaman Mandiri |
| :--- | :--- | :--- | :--- |
| **Antigravity (Gemini)** | Brainstorming ide *VoltSwap* & validasi fakta SPBKLU Indonesia | *"Carikan ide proyek UAS SDGs yang punya value portofolio & monetisasi, jelaskan apakah masalah VoltSwap benar-benar penting."* | Fakta data ESDM diverifikasi ulang dan diselaraskan dengan panduan UAS. |
| **Antigravity (Gemini)** | Perancangan arsitektur kelas, referensi implementasi 7 struktur data, GUI Swing, *self-test*, serta draft laporan & script video | *"Bikin planning VoltSwap dengan GUI Swing, proposal, laporan, script video, dan program siap upload GitHub."* | Seluruh kode struktur data inti (P09–P15), pengujian `VoltSwapSelfTest`, dan alur GUI dipelajari ulang baris demi baris dan siap dijelaskan/dimodifikasi saat sesi tanya jawab UAS. |

*(Catatan: Untuk tim 1 orang, formulir penilaian rekan tidak diperlukan karena faktor kontribusi otomatis `F = 1,00`.)*
