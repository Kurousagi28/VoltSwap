package uas.voltswap;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Scanner;
import javax.swing.SwingUtilities;
import uas.voltswap.datastructures.CityRoadGraph;
import uas.voltswap.datastructures.CityRoadGraph.RouteResult;
import uas.voltswap.model.BatteryPack;
import uas.voltswap.model.SwapStation;
import uas.voltswap.model.Technician;
import uas.voltswap.service.VoltSwapService;
import uas.voltswap.service.VoltSwapService.DispatchSummary;
import uas.voltswap.service.VoltSwapService.FloodZoneReport;
import uas.voltswap.ui.VoltSwapGuiApp;

/**
 * Antarmuka konsol utama VoltSwap (paket uas.voltswap).
 * Mendukung mode menu teks lengkap sekaligus membuka Dashboard Visual GUI (Swing).
 */
public class MainConsole {
    private static final Path DEFAULT_DATA_DIR = Path.of("data");

    public static void main(String[] args) {
        try {
            VoltSwapService service = new VoltSwapService(DEFAULT_DATA_DIR);
            if (args.length > 0 && "--gui".equalsIgnoreCase(args[0])) {
                launchGui(service, true);
                return;
            }
            if (args.length > 0 && "--demo".equalsIgnoreCase(args[0])) {
                runDemoScenario(service);
                return;
            }
            runMenuLoop(service);
        } catch (IOException e) {
            System.err.println("Gagal memuat file CSV dari folder 'data/': " + e.getMessage());
            System.err.println("Pastikan perintah dijalankan dari root folder proyek 'c:\\Proyek ASD UAS'.");
        }
    }

    private static void runMenuLoop(VoltSwapService service) {
        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        while (running) {
            printBanner(service);
            System.out.println("  1. Kelola Data Stasiun SPBKLU        (Linked List - P10)");
            System.out.println("  2. Scan & Lihat Antrean Restock      (Queue FIFO  - P13)");
            System.out.println("  3. Kelola Rotasi Teknisi Lapangan    (Circular LL - P11)");
            System.out.println("  4. Proses Restock & Rute Tercepat    (Q + CLL + Dijkstra - P15)");
            System.out.println("  5. Peta Gangguan Listrik (Flood Fill)(Rekursi P09 + Graf P15)");
            System.out.println("  6. Rute, BFS/DFS & Cek Graf Putus    (Graf Berbobot - P15)");
            System.out.println("  7. Audit Unit Baterai & Energi kWh   (BST P14 + Rekursi P09)");
            System.out.println("  8. Undo Aksi Terakhir / Riwayat      (Stack LIFO  - P12)");
            System.out.println("  9. Simpan Perubahan ke CSV           (Fitur Pengayaan)");
            System.out.println(" 10. Jalankan Skenario Demo Otomatis   (Simulasi Video)");
            System.out.println(" 11. Buka Dashboard Visual GUI (Swing) (Bonus GUI +5)");
            System.out.println("  0. Keluar");
            System.out.println("------------------------------------------------------------------");

            int choice = readInt(scanner, "Pilih menu (0-11): ", 0, 11);
            System.out.println();

            switch (choice) {
                case 1 -> menuStations(scanner, service);
                case 2 -> menuQueue(scanner, service);
                case 3 -> menuTechnicians(scanner, service);
                case 4 -> menuDispatch(service);
                case 5 -> menuFloodFill(scanner, service);
                case 6 -> menuGraph(scanner, service);
                case 7 -> menuBatteries(scanner, service);
                case 8 -> menuUndoStack(scanner, service);
                case 9 -> saveCsvAction(service);
                case 10 -> runDemoScenario(service);
                case 11 -> launchGui(service, false);
                case 0 -> {
                    running = false;
                    System.out.println("Terima kasih telah menggunakan VoltSwap.");
                }
                default -> System.out.println("Pilihan tidak dikenali.");
            }
        }
    }

    private static void printBanner(VoltSwapService service) {
        System.out.println();
        System.out.println("==================================================================");
        System.out.println("  VOLTSWAP — Sistem Operasional & Rebalancing SPBKLU (SDGs 7,11,13)");
        System.out.println("==================================================================");
        System.out.printf("  Stasiun: %d | Antrean: %d/%d | Teknisi Aktif: %s | Stack Undo: %d/%d%n",
                service.getStations().size(),
                service.getRestockQueue().size(),
                service.getRestockQueue().getCapacity(),
                service.getTechnicians().peekCurrent() != null
                        ? service.getTechnicians().peekCurrent().getTechId() : "-",
                service.getActionStack().size(),
                service.getActionStack().getCapacity());
        System.out.printf("  Energi Efektif: %.2f kWh | Baterai Kritis (<%d%%): %d | Status: %s%n",
                service.getTotalEffectiveEnergyKwh(),
                VoltSwapService.CRITICAL_SOH_THRESHOLD,
                service.getCriticalBatteryCount(),
                service.getLastStatusMessage());
        System.out.println("------------------------------------------------------------------");
    }

    private static void menuStations(Scanner scanner, VoltSwapService service) {
        System.out.println("[1] DATA MASTER STASIUN (Linked List Non-Circular - P10)");
        System.out.println("  1. Tampilkan semua stasiun");
        System.out.println("  2. Tambah stasiun di DEPAN (insertFirst)");
        System.out.println("  3. Tambah stasiun di BELAKANG (insertLast)");
        System.out.println("  4. Cari stasiun (ID / kata kunci nama)");
        System.out.println("  5. Hapus stasiun berdasarkan ID");
        int sub = readInt(scanner, "Pilih aksi: ", 1, 5);
        switch (sub) {
            case 1 -> service.getStations().displayAll();
            case 2, 3 -> {
                String id = readNonEmpty(scanner, "ID Stasiun (mis. STN-021): ");
                String name = readNonEmpty(scanner, "Nama Stasiun: ");
                int corridor = readInt(scanner, "Koridor simpul graf (0-9): ", 0, service.getRoadGraph().getVertexCount() - 1);
                int cap = readInt(scanner, "Kapasitas slot (4-20): ", 4, 20);
                int stock = readInt(scanner, "Stok baterai penuh awal (0-" + cap + "): ", 0, cap);
                int row = readInt(scanner, "Baris grid (0-7): ", 0, 7);
                int col = readInt(scanner, "Kolom grid (0-7): ", 0, 7);
                SwapStation st = new SwapStation(id, name, corridor, stock, cap, row, col, true);
                service.addStation(st, sub == 2);
                System.out.println("-> " + service.getLastStatusMessage());
            }
            case 4 -> {
                String key = readNonEmpty(scanner, "Masukkan ID atau kata kunci nama: ");
                service.getStations().searchByKeyword(key).displayAll();
            }
            case 5 -> {
                String id = readNonEmpty(scanner, "ID Stasiun yang dihapus: ");
                SwapStation removed = service.deleteStation(id);
                System.out.println("-> " + (removed != null ? "Terhapus: " + removed : service.getLastStatusMessage()));
            }
        }
    }

    private static void menuQueue(Scanner scanner, VoltSwapService service) {
        System.out.println("[2] ANTREAN PERMINTAAN RESTOCK (Queue FIFO - P13)");
        System.out.println("  1. Scan otomatis semua stasiun kritis (stok < " + VoltSwapService.LOW_STOCK_THRESHOLD + ")");
        System.out.println("  2. Tambah permintaan restock manual");
        System.out.println("  3. Lihat seluruh isi antrean");
        System.out.println("  4. Kosongkan antrean (clear)");
        int sub = readInt(scanner, "Pilih aksi: ", 1, 4);
        switch (sub) {
            case 1 -> {
                service.scanAndEnqueueCriticalStations();
                System.out.println("-> " + service.getLastStatusMessage());
                service.getRestockQueue().print();
            }
            case 2 -> {
                String id = readNonEmpty(scanner, "ID Stasiun: ");
                int needed = readInt(scanner, "Jumlah baterai dibutuhkan (1-12): ", 1, 12);
                service.enqueueRestockRequest(id, needed);
                System.out.println("-> " + service.getLastStatusMessage());
            }
            case 3 -> service.getRestockQueue().print();
            case 4 -> {
                service.getRestockQueue().clear();
                System.out.println("-> Antrean restock dikosongkan.");
            }
        }
    }

    private static void menuTechnicians(Scanner scanner, VoltSwapService service) {
        System.out.println("[3] ROTASI TEKNISI LAPANGAN (Circular Linked List - P11)");
        System.out.println("  1. Tampilkan daftar & giliran aktif");
        System.out.println("  2. Tambah teknisi baru");
        System.out.println("  3. Hapus teknisi berdasarkan ID");
        System.out.println("  4. Putar giliran manual (rotateNext)");
        int sub = readInt(scanner, "Pilih aksi: ", 1, 4);
        switch (sub) {
            case 1 -> service.getTechnicians().displayRotation();
            case 2 -> {
                String id = readNonEmpty(scanner, "ID Teknisi (mis. TEC-06): ");
                String name = readNonEmpty(scanner, "Nama Teknisi: ");
                String plate = readNonEmpty(scanner, "Nomor Polisi Armada: ");
                int cap = readInt(scanner, "Kapasitas angkut baterai (2-12): ", 2, 12);
                service.getTechnicians().insert(new Technician(id, name, plate, cap, 0));
                System.out.println("-> Teknisi " + id + " ditambahkan ke lingkaran rotasi.");
            }
            case 3 -> {
                String id = readNonEmpty(scanner, "ID Teknisi yang dihapus: ");
                Technician removed = service.getTechnicians().deleteById(id);
                System.out.println("-> " + (removed != null ? "Terhapus: " + removed : "Teknisi tidak ditemukan."));
            }
            case 4 -> {
                Technician t = service.getTechnicians().rotateNext();
                System.out.println("-> " + (t != null
                        ? "Giliran dilewatkan: " + t.getTechId() + " (" + t.getName() + "). Berikutnya: "
                        + service.getTechnicians().peekCurrent().getTechId()
                        : "Daftar teknisi kosong."));
            }
        }
    }

    private static void menuDispatch(VoltSwapService service) {
        System.out.println("[4] PROSES RESTOCK TERPADU (Queue + Circular List + Dijkstra)");
        DispatchSummary summary = service.dispatchNextRestock();
        System.out.println("-> " + summary.message);
    }

    private static void menuFloodFill(Scanner scanner, VoltSwapService service) {
        System.out.println("[5] PETA GANGGUAN LISTRIK 8x8 (Rekursi Flood Fill - P09)");
        printGrid(service);
        System.out.println("  1. Picu/Hitung Flood Fill di koordinat (baris, kolom)");
        System.out.println("  2. Bersihkan semua gangguan & buka seluruh koridor");
        int sub = readInt(scanner, "Pilih aksi: ", 1, 2);
        if (sub == 1) {
            int r = readInt(scanner, "Baris (0-7): ", 0, 7);
            int c = readInt(scanner, "Kolom (0-7): ", 0, 7);
            FloodZoneReport report = service.triggerOutageFloodFill(r, c);
            System.out.println("-> " + report.message);
            printGrid(service);
        } else {
            service.clearAllOutages();
            System.out.println("-> " + service.getLastStatusMessage());
        }
    }

    private static void printGrid(VoltSwapService service) {
        int[][] grid = service.getCityGrid();
        boolean[][] hl = service.getLastFloodHighlight();
        System.out.print("     ");
        for (int c = 0; c < grid[0].length; c++) {
            System.out.printf(" %d ", c);
        }
        System.out.println();
        for (int r = 0; r < grid.length; r++) {
            System.out.printf("  %d: ", r);
            for (int c = 0; c < grid[r].length; c++) {
                String sym = (hl != null && hl[r][c]) ? "[*]" : (grid[r][c] == 1 ? " X " : " . ");
                System.out.print(sym);
            }
            System.out.println();
        }
        System.out.println("  Legenda: '.' = Normal | 'X' = Gangguan/Defisit | '[*]' = Zona Flood Fill terakhir");
    }

    private static void menuGraph(Scanner scanner, VoltSwapService service) {
        CityRoadGraph g = service.getRoadGraph();
        System.out.println("[6] JARINGAN JALAN KOTA (Graf Berbobot - P15)");
        System.out.println("  1. Hitung rute tercepat Dijkstra dari Hub [0]");
        System.out.println("  2. Tampilkan urutan BFS & DFS dari Hub [0]");
        System.out.println("  3. Deteksi simpul tak terjangkau (Graf Tak Terhubung)");
        System.out.println("  4. Tutup / Buka satu ruas jalan");
        int sub = readInt(scanner, "Pilih aksi: ", 1, 4);
        switch (sub) {
            case 1 -> {
                for (int i = 0; i < g.getVertexCount(); i++) {
                    System.out.printf("  [%d] %s %s%n", i, g.getVertexName(i),
                            g.isVertexBlocked(i) ? "(TERBLOKIR)" : "");
                }
                int target = readInt(scanner, "Koridor tujuan (0-" + (g.getVertexCount() - 1) + "): ",
                        0, g.getVertexCount() - 1);
                RouteResult res = service.previewShortestRoute(target);
                System.out.println("-> Rute : " + g.formatPath(res));
                if (res.reachable) {
                    System.out.println("-> Waktu: " + res.totalMinutes + " menit");
                }
            }
            case 2 -> {
                System.out.print("-> BFS dari Hub [0]: ");
                printIntArray(g.bfsOrder(VoltSwapService.HUB_VERTEX));
                System.out.print("-> DFS dari Hub [0]: ");
                printIntArray(g.dfsOrder(VoltSwapService.HUB_VERTEX));
            }
            case 3 -> {
                int[] isolated = g.findUnreachableVertices(VoltSwapService.HUB_VERTEX);
                if (isolated.length == 0) {
                    System.out.println("-> Seluruh simpul TERHUBUNG ke Hub [0].");
                } else {
                    System.out.print("-> SIMPUL TAK TERJANGKAU: ");
                    printIntArray(isolated);
                }
            }
            case 4 -> {
                CityRoadGraph.RoadEdge[] edges = g.getAllEdges();
                for (int i = 0; i < edges.length; i++) {
                    System.out.printf("  %2d. [%d]<->[%d] (%d mnt) %s [%s]%n",
                            i + 1, edges[i].from, edges[i].to, edges[i].travelMinutes,
                            edges[i].roadName, edges[i].blocked ? "TUTUP" : "BUKA");
                }
                int idx = readInt(scanner, "Pilih nomor ruas (1-" + edges.length + "): ", 1, edges.length) - 1;
                service.toggleEdgeBlock(edges[idx].from, edges[idx].to);
                System.out.println("-> " + service.getLastStatusMessage());
            }
        }
    }

    private static void menuBatteries(Scanner scanner, VoltSwapService service) {
        System.out.println("[7] AUDIT BATERAI & ANALITIK REKURSIF (BST P14 + Rekursi P09)");
        System.out.println("  1. Laporan terurut Inorder (naik by ID)");
        System.out.println("  2. Traversal Preorder & Postorder");
        System.out.println("  3. Cari baterai berdasarkan ID (BST Search)");
        System.out.println("  4. Tampilkan Min ID, Max ID, SoH terendah & total energi rekursif");
        System.out.println("  5. Tambah / Update baterai");
        System.out.println("  6. Hapus baterai dari BST (mendukung 2 anak)");
        System.out.println("  7. Servis baterai soak (pulihkan SoH ke 100%)");
        int sub = readInt(scanner, "Pilih aksi: ", 1, 7);
        switch (sub) {
            case 1 -> service.getBatteries().inorder();
            case 2 -> {
                System.out.println("-- PREORDER --");
                service.getBatteries().preorder();
                System.out.println("-- POSTORDER --");
                service.getBatteries().postorder();
            }
            case 3 -> {
                int id = readInt(scanner, "Masukkan ID angka baterai (mis. 112): ", 1, 9999);
                BatteryPack bp = service.getBatteries().search(id);
                System.out.println("-> " + (bp != null ? bp : "Baterai BAT-" + id + " tidak ditemukan."));
            }
            case 4 -> {
                System.out.println("-> Min ID          : " + service.getBatteries().min());
                System.out.println("-> Max ID          : " + service.getBatteries().max());
                System.out.println("-> SoH Terendah    : " + service.getBatteries().findLowestSoH());
                System.out.println("-> Tinggi BST      : " + service.getBatteries().height());
                System.out.printf("-> Total Energi    : %.2f kWh (Rekursi P09)%n",
                        service.getTotalEffectiveEnergyKwh());
                System.out.printf("-> Baterai Kritis  : %d unit (<%d%% SoH, Rekursi P09)%n",
                        service.getCriticalBatteryCount(), VoltSwapService.CRITICAL_SOH_THRESHOLD);
            }
            case 5 -> {
                int id = readInt(scanner, "ID angka baterai: ", 1, 9999);
                String serial = readNonEmpty(scanner, "Kode serial (mis. VS-LFP-125): ");
                String stId = readNonEmpty(scanner, "ID Stasiun (mis. STN-001): ");
                int soh = readInt(scanner, "Persentase SoH (0-100): ", 0, 100);
                double kwh = readDouble(scanner, "Kapasitas nominal kWh (mis. 2.4): ", 0.1, 20.0);
                int cycles = readInt(scanner, "Jumlah siklus charge: ", 0, 10000);
                service.addOrUpdateBattery(new BatteryPack(id, serial, stId, soh, kwh, cycles));
                System.out.println("-> " + service.getLastStatusMessage());
            }
            case 6 -> {
                int id = readInt(scanner, "ID angka baterai yang dihapus: ", 1, 9999);
                service.deleteBattery(id);
                System.out.println("-> " + service.getLastStatusMessage());
            }
            case 7 -> {
                int id = readInt(scanner, "ID angka baterai yang diservis (mis. 107): ", 1, 9999);
                service.serviceBattery(id);
                System.out.println("-> " + service.getLastStatusMessage());
            }
        }
    }

    private static void menuUndoStack(Scanner scanner, VoltSwapService service) {
        System.out.println("[8] RIWAYAT & UNDO TRANSAKSI (Stack LIFO - P12)");
        System.out.println("  1. Tampilkan riwayat aksi (TOP ke bawah)");
        System.out.println("  2. Lihat aksi teratas (peek)");
        System.out.println("  3. Batalkan aksi terakhir (pop / UNDO)");
        System.out.println("  4. Kosongkan riwayat (clear)");
        int sub = readInt(scanner, "Pilih aksi: ", 1, 4);
        switch (sub) {
            case 1 -> service.getActionStack().displayHistory();
            case 2 -> System.out.println("-> TOP: " + service.getActionStack().peek());
            case 3 -> System.out.println("-> " + service.undoLastAction());
            case 4 -> {
                service.getActionStack().clear();
                System.out.println("-> Riwayat Stack dikosongkan.");
            }
        }
    }

    private static void saveCsvAction(VoltSwapService service) {
        try {
            System.out.println("-> " + service.saveToCsv());
        } catch (IOException e) {
            System.out.println("-> Gagal menyimpan CSV: " + e.getMessage());
        }
    }

    /** Skenario demo otomatis yang mengeksekusi seluruh 7 struktur P09-P15 secara berurutan. */
    public static void runDemoScenario(VoltSwapService service) {
        System.out.println("=== SIMULASI SKENARIO DEMO LENGKAP VOLTSWAP (P09-P15) ===");
        System.out.printf("1) CSV Loaded (P10 & P14): %d stasiun, %d baterai, %d teknisi.%n",
                service.getStations().size(), service.getBatteries().size(), service.getTechnicians().size());

        int enqueued = service.scanAndEnqueueCriticalStations();
        System.out.println("2) Queue Restock (P13): " + enqueued + " stasiun kritis masuk antrean.");
        service.getRestockQueue().print();

        System.out.println("3) Dispatch 3 Tugas Bergiliran (P13 + P11 Circular List + P15 Dijkstra):");
        for (int i = 0; i < 3; i++) {
            System.out.println("   " + service.dispatchNextRestock().message);
        }

        System.out.println("4) Sebelum Gangguan — Rute Hub [0] -> Banjarbaru [9]:");
        RouteResult before = service.previewShortestRoute(9);
        System.out.println("   " + service.getRoadGraph().formatPath(before) + " (" + before.totalMinutes + " mnt)");

        System.out.println("5) Flood Fill Zona Gangguan di Grid (2,5) — Rekursi P09:");
        FloodZoneReport flood = service.triggerOutageFloodFill(2, 5);
        System.out.println("   " + flood.message);

        System.out.println("6) Setelah Gangguan — Rute Otomatis Dialihkan Dijkstra (P15):");
        RouteResult after = service.previewShortestRoute(9);
        System.out.println("   " + service.getRoadGraph().formatPath(after) + " (" + after.totalMinutes + " mnt)");

        System.out.println("7) Audit BST (P14) & Agregasi Rekursif (P09):");
        System.out.println("   Min ID: " + service.getBatteries().min());
        System.out.println("   Max ID: " + service.getBatteries().max());
        System.out.printf("   Total Energi Efektif: %.2f kWh | Baterai Kritis (<75%%): %d unit%n",
                service.getTotalEffectiveEnergyKwh(), service.getCriticalBatteryCount());

        System.out.println("8) Undo Aksi Terakhir via Stack (P12):");
        System.out.println("   " + service.undoLastAction());
        System.out.println("=== SIMULASI DEMO SELESAI ===");
    }

    private static void launchGui(VoltSwapService service, boolean exitOnClose) {
        SwingUtilities.invokeLater(() -> {
            VoltSwapGuiApp app = new VoltSwapGuiApp(service, exitOnClose);
            app.setVisible(true);
        });
        System.out.println("-> Dashboard Visual GUI VoltSwap dibuka.");
    }

    private static void printIntArray(int[] arr) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < arr.length; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(arr[i]);
        }
        sb.append("]");
        System.out.println(sb);
    }

    private static int readInt(Scanner scanner, String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim();
            try {
                int val = Integer.parseInt(line);
                if (val >= min && val <= max) {
                    return val;
                }
                System.out.printf("  Input harus di antara %d dan %d.%n", min, max);
            } catch (NumberFormatException e) {
                System.out.println("  Masukkan angka bulat yang valid.");
            }
        }
    }

    private static double readDouble(Scanner scanner, String prompt, double min, double max) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim().replace(",", ".");
            try {
                double val = Double.parseDouble(line);
                if (val >= min && val <= max) {
                    return val;
                }
                System.out.printf("  Input harus di antara %.1f dan %.1f.%n", min, max);
            } catch (NumberFormatException e) {
                System.out.println("  Masukkan angka desimal yang valid.");
            }
        }
    }

    private static String readNonEmpty(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim();
            if (!line.isEmpty()) {
                return line;
            }
            System.out.println("  Input tidak boleh kosong.");
        }
    }
}
