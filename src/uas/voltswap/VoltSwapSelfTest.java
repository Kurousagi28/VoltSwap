package uas.voltswap;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import uas.voltswap.datastructures.ActionStack;
import uas.voltswap.datastructures.BatteryBST;
import uas.voltswap.datastructures.CityRoadGraph;
import uas.voltswap.datastructures.CityRoadGraph.RouteResult;
import uas.voltswap.datastructures.MinHeapPriorityQueue;
import uas.voltswap.datastructures.RecursionAnalytics;
import uas.voltswap.datastructures.RestockQueue;
import uas.voltswap.datastructures.StationLinkedList;
import uas.voltswap.datastructures.TechnicianCircularList;
import uas.voltswap.model.ActionLog;
import uas.voltswap.model.ActionLog.ActionType;
import uas.voltswap.model.BatteryPack;
import uas.voltswap.model.RestockRequest;
import uas.voltswap.model.SwapStation;
import uas.voltswap.model.Technician;
import uas.voltswap.service.VoltSwapService;
import uas.voltswap.service.VoltSwapService.DispatchSummary;
import uas.voltswap.service.VoltSwapService.FloodZoneReport;

/**
 * Pengujian otomatis mandiri (tanpa library JUnit eksternal) untuk seluruh struktur data P09-P15,
 * fitur pengayaan, alur terpadu, dan 4 kasus batas rubrik K2:
 * kosong, penuh, tidak ditemukan, serta graf tak terhubung.
 */
public class VoltSwapSelfTest {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws IOException {
        System.out.println("=== MENJALANKAN VOLTSWAP SELF-TEST (P09-P15 + KASUS BATAS) ===");

        testStationLinkedList();
        testTechnicianCircularList();
        testActionStackEmptyAndFull();
        testRestockQueueEmptyFullAndCircular();
        testBatteryBSTAndTwoChildDelete();
        testMinHeapAndGraphDisconnected();
        testRecursionAnalytics();
        testIntegratedServiceAndUndo();
        testCsvWriteBackRoundTrip();

        System.out.println("--------------------------------------------------------------");
        System.out.printf("RINGKASAN: %d PASS | %d FAIL%n", passed, failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void testStationLinkedList() {
        StationLinkedList list = new StationLinkedList();
        assertTrue("P10 LL kosong saat inisialisasi", list.isEmpty() && list.size() == 0);
        assertTrue("P10 LL hapus pada list kosong mengembalikan null", list.deleteById("STN-999") == null);
        assertTrue("P10 LL cari tidak ditemukan mengembalikan null", list.searchById("STN-999") == null);

        list.insertLast(new SwapStation("STN-002", "Siring", 2, 5, 10, 2, 2, true));
        list.insertFirst(new SwapStation("STN-001", "Kayutangi", 1, 1, 10, 1, 1, true));
        list.insertLast(new SwapStation("STN-003", "Gambut", 6, 3, 10, 4, 5, true));
        assertTrue("P10 LL ukuran = 3 & head = STN-001",
                list.size() == 3 && list.getHead().data.getStationId().equals("STN-001"));
        assertTrue("P10 LL cari kata kunci 'siring' ditemukan",
                list.searchByKeyword("siring").size() == 1);
        assertTrue("P10 LL hapus head STN-001 berhasil",
                list.deleteById("STN-001") != null && list.size() == 2);
        assertTrue("P10 LL hapus tail STN-003 berhasil",
                list.deleteById("STN-003") != null && list.size() == 1);
        assertTrue("P10 LL hapus sisa STN-002 menjadi kosong",
                list.deleteById("STN-002") != null && list.isEmpty());
    }

    private static void testTechnicianCircularList() {
        TechnicianCircularList cll = new TechnicianCircularList();
        assertTrue("P11 CLL rotateNext saat kosong mengembalikan null", cll.rotateNext() == null);
        assertTrue("P11 CLL delete tidak ditemukan mengembalikan null", cll.deleteById("TEC-99") == null);

        cll.insert(new Technician("TEC-01", "Raka", "DA 1", 6, 0));
        cll.insert(new Technician("TEC-02", "Nadia", "DA 2", 6, 0));
        cll.insert(new Technician("TEC-03", "Bagas", "DA 3", 8, 0));

        assertEquals("P11 CLL putaran 1 = TEC-01", "TEC-01", cll.rotateNext().getTechId());
        assertEquals("P11 CLL putaran 2 = TEC-02", "TEC-02", cll.rotateNext().getTechId());
        assertEquals("P11 CLL putaran 3 = TEC-03", "TEC-03", cll.rotateNext().getTechId());
        assertEquals("P11 CLL berputar kembali ke TEC-01", "TEC-01", cll.rotateNext().getTechId());

        assertTrue("P11 CLL hapus TEC-02 berhasil & giliran tetap valid",
                cll.deleteById("TEC-02") != null && cll.size() == 2 && cll.peekCurrent() != null);
        assertTrue("P11 CLL hapus TEC-01 & TEC-03 menjadi kosong",
                cll.deleteById("TEC-01") != null && cll.deleteById("TEC-03") != null && cll.isEmpty());
    }

    private static void testActionStackEmptyAndFull() {
        ActionStack stack = new ActionStack(2);
        assertTrue("P12 Stack kosong pop=null & peek=null",
                stack.isEmpty() && stack.pop() == null && stack.peek() == null);
        assertTrue("P12 Stack push 1 berhasil",
                stack.push(new ActionLog(ActionType.ADD_STATION, "A1", "00:00:01")));
        assertTrue("P12 Stack push 2 berhasil & menjadi penuh",
                stack.push(new ActionLog(ActionType.DELETE_STATION, "A2", "00:00:02")) && stack.isFull());
        assertTrue("P12 Stack penuh menolak push ke-3",
                !stack.push(new ActionLog(ActionType.ADD_BATTERY, "A3", "00:00:03")));
        assertEquals("P12 Stack LIFO pop mengembalikan A2", "A2", stack.pop().getDescription());
        assertEquals("P12 Stack peek mengembalikan A1", "A1", stack.peek().getDescription());
        stack.clear();
        assertTrue("P12 Stack clear mengosongkan stack", stack.isEmpty() && stack.size() == 0);
    }

    private static void testRestockQueueEmptyFullAndCircular() {
        RestockQueue q = new RestockQueue(2);
        assertTrue("P13 Queue kosong dequeue=null & peek=null",
                q.isEmpty() && q.dequeue() == null && q.peek() == null);
        assertTrue("P13 Queue enqueue R1 berhasil",
                q.enqueue(new RestockRequest("R1", "STN-001", 4, "08:00:00")));
        assertTrue("P13 Queue enqueue R2 berhasil & penuh",
                q.enqueue(new RestockRequest("R2", "STN-002", 3, "08:01:00")) && q.isFull());
        assertTrue("P13 Queue penuh menolak enqueue R3",
                !q.enqueue(new RestockRequest("R3", "STN-003", 2, "08:02:00")));
        assertEquals("P13 Queue FIFO dequeue R1", "R1", q.dequeue().getRequestId());
        assertTrue("P13 Queue circular wrap enqueue R3 berhasil",
                q.enqueue(new RestockRequest("R3", "STN-003", 2, "08:02:00")));
        assertTrue("P13 Queue prependFront mengembalikan R1 ke depan",
                q.removeByRequestId("R3") != null
                        && q.prependFront(new RestockRequest("R1", "STN-001", 4, "08:00:00"))
                        && q.peek().getRequestId().equals("R1"));
        q.clear();
        assertTrue("P13 Queue clear mengosongkan antrean", q.isEmpty());
    }

    private static void testBatteryBSTAndTwoChildDelete() {
        BatteryBST bst = new BatteryBST();
        assertTrue("P14 BST kosong search/min/max/delete aman",
                bst.isEmpty() && bst.search(100) == null && bst.min() == null
                        && bst.max() == null && !bst.delete(100));

        int[] ids = {50, 30, 70, 20, 40, 60, 80};
        for (int id : ids) {
            bst.insert(new BatteryPack(id, "S-" + id, "STN-001", id == 20 ? 60 : 90, 2.4, 100));
        }
        assertTrue("P14 BST min=20 & max=80 & size=7",
                bst.min().getBatteryId() == 20 && bst.max().getBatteryId() == 80 && bst.size() == 7);
        assertTrue("P14 BST search 60 ditemukan & 999 tidak ditemukan",
                bst.search(60) != null && bst.search(999) == null);

        // Hapus simpul root (50) yang memiliki DUA ANAK (30 dan 70)
        assertTrue("Pengayaan P14 BST hapus simpul 2 anak (50) berhasil",
                bst.delete(50) && bst.size() == 6 && bst.search(50) == null);

        // Verifikasi urutan inorder tetap terurut naik: [20, 30, 40, 60, 70, 80]
        BatteryPack[] inorder = bst.toInorderArray();
        boolean sorted = true;
        for (int i = 1; i < inorder.length; i++) {
            if (inorder[i].getBatteryId() <= inorder[i - 1].getBatteryId()) {
                sorted = false;
            }
        }
        assertTrue("P14 BST tetap terurut naik pasca hapus simpul 2 anak", sorted && inorder.length == 6);
        assertTrue("P14 BST findLowestSoH menemukan BAT-20 (60%)", bst.findLowestSoH().getBatteryId() == 20);
    }

    private static void testMinHeapAndGraphDisconnected() {
        MinHeapPriorityQueue pq = new MinHeapPriorityQueue(4);
        pq.insert(1, 30);
        pq.insert(2, 10);
        pq.insert(3, 20);
        pq.insert(4, 5);
        pq.insert(5, 15);
        assertTrue("Pengayaan MinHeapPQ extractMin urut (5,10,15,20,30)",
                pq.extractMin().distance == 5
                        && pq.extractMin().distance == 10
                        && pq.extractMin().distance == 15
                        && pq.extractMin().distance == 20
                        && pq.extractMin().distance == 30
                        && pq.isEmpty());

        CityRoadGraph g = new CityRoadGraph(5);
        g.addEdge(0, 1, 5, "A");
        g.addEdge(1, 2, 5, "B");
        g.addEdge(0, 2, 20, "C");
        g.addEdge(2, 3, 4, "D");
        // Simpul 4 sengaja tidak terhubung
        RouteResult r1 = g.dijkstra(0, 3);
        assertTrue("P15 Dijkstra memilih rute terpendek 0->1->2->3 (14 mnt)",
                r1.reachable && r1.totalMinutes == 14 && r1.pathVertices.length == 4);
        RouteResult rIso = g.dijkstra(0, 4);
        int[] unreachable = g.findUnreachableVertices(0);
        assertTrue("P15 Kasus batas graf tak terhubung terdeteksi (simpul 4)",
                !rIso.reachable && unreachable.length == 1 && unreachable[0] == 4);
        assertTrue("P15 BFS & DFS mengunjungi 4 simpul terhubung",
                g.bfsOrder(0).length == 4 && g.dfsOrder(0).length == 4);

        // Tutup jalan 1-2 -> Dijkstra harus otomatis pindah ke jalur 0->2->3 (24 mnt)
        g.setEdgeBlocked(1, 2, true);
        RouteResult rAlt = g.dijkstra(0, 3);
        assertTrue("P15 Dijkstra mengalihkan rute saat jalan ditutup (24 mnt)",
                rAlt.reachable && rAlt.totalMinutes == 24);
    }

    private static void testRecursionAnalytics() {
        int[][] grid = {
                {1, 1, 0},
                {0, 1, 0},
                {0, 0, 1}
        };
        boolean[][] visited = new boolean[3][3];
        int area = RecursionAnalytics.floodFillOutageZone(grid, visited, 0, 0);
        assertTrue("P09 Flood fill menghitung 3 sel terhubung (abaikan diagonal)", area == 3);

        BatteryBST bst = new BatteryBST();
        bst.insert(new BatteryPack(10, "A", "S1", 50, 2.0, 10));  // 1.0 kWh (kritis)
        bst.insert(new BatteryPack(20, "B", "S1", 100, 3.0, 10)); // 3.0 kWh (sehat)
        double totalKwh = RecursionAnalytics.sumEffectiveEnergyRecursive(bst.getRoot());
        int critical = RecursionAnalytics.countCriticalSoHRecursive(bst.getRoot(), 75);
        assertTrue("P09 Rekursi total energi = 4.0 kWh & kritis = 1",
                Math.abs(totalKwh - 4.0) < 0.001 && critical == 1);
    }

    private static void testIntegratedServiceAndUndo() throws IOException {
        VoltSwapService service = new VoltSwapService(Path.of("data"));
        assertTrue("Dataset CSV memuat >=20 stasiun, >=20 baterai, graf >=8 simpul & >=12 sisi",
                service.getStations().size() >= 20
                        && service.getBatteries().size() >= 20
                        && service.getRoadGraph().getVertexCount() >= 8
                        && service.getRoadGraph().getEdgeCount() >= 12);

        int criticalQueued = service.scanAndEnqueueCriticalStations();
        assertTrue("Alur terpadu: 5 stasiun kritis masuk antrean FIFO", criticalQueued == 5);

        RouteResult beforeFlood = service.previewShortestRoute(9);
        assertTrue("Rute normal Hub [0] -> BJB [9] = 45 menit (0->5->6->8->9)",
                beforeFlood.reachable && beforeFlood.totalMinutes == 45);

        String firstTech = service.getTechnicians().peekCurrent().getTechId();
        DispatchSummary dispatch = service.dispatchNextRestock();
        assertTrue("Alur terpadu: dispatch berhasil menugaskan teknisi & menambah stok",
                dispatch.success && dispatch.technician.getTechId().equals(firstTech));

        // Undo dispatch harus mengembalikan giliran teknisi, antrean, stok, DAN rute peta sebelumnya
        int stockAfterDispatch = dispatch.station.getChargedCount();
        service.undoLastAction();
        assertTrue("P12 Undo dispatch memulihkan giliran teknisi, antrean, stok & rute peta sebelumnya",
                service.getTechnicians().peekCurrent().getTechId().equals(firstTech)
                        && service.getRestockQueue().size() == 5
                        && dispatch.station.getChargedCount() < stockAfterDispatch
                        && service.getLastRouteResult() != null
                        && service.getLastRouteResult().totalMinutes == 45);

        // Flood fill di (2,5) harus menutup koridor 8 & mengalihkan rute 0->9 menjadi 46 menit
        FloodZoneReport flood = service.triggerOutageFloodFill(2, 5);
        RouteResult afterFlood = service.previewShortestRoute(9);
        assertTrue("P09+P15 Flood fill (2,5) luas 4 sel & rute dialihkan ke 46 menit",
                flood.cellCount == 4 && afterFlood.reachable && afterFlood.totalMinutes == 46);

        // Undo flood fill harus OTOMATIS memperbarui lastRouteResult ke 45 menit tanpa preview manual
        service.undoLastAction();
        RouteResult autoRestoredAfterFlood = service.getLastRouteResult();
        assertTrue("P12 Undo flood fill otomatis mengembalikan jalur peta ke 45 menit",
                autoRestoredAfterFlood != null && autoRestoredAfterFlood.reachable
                        && autoRestoredAfterFlood.totalMinutes == 45);

        // Tutup ruas 6-8 -> rute 0->9 jadi 46 menit -> Undo harus otomatis balik ke 45 menit
        service.toggleEdgeBlock(6, 8);
        RouteResult afterEdgeBlock = service.previewShortestRoute(9);
        assertTrue("Tutup ruas 6-8 mengalihkan rute Hub->BJB ke 46 menit",
                afterEdgeBlock.reachable && afterEdgeBlock.totalMinutes == 46);
        service.undoLastAction();
        RouteResult autoRestoredAfterEdge = service.getLastRouteResult();
        assertTrue("P12 Undo blokade jalan otomatis mengembalikan jalur peta ke 45 menit",
                autoRestoredAfterEdge != null && autoRestoredAfterEdge.reachable
                        && autoRestoredAfterEdge.totalMinutes == 45);

        // Flood fill di (6,1) menutup koridor 4 (Basirih) sehingga terputus dari Hub
        FloodZoneReport isoFlood = service.triggerOutageFloodFill(6, 1);
        assertTrue("Pengayaan graf tak terhubung terdeteksi saat koridor 4 diblokir",
                isoFlood.unreachableFromHub.length >= 1 && isoFlood.unreachableFromHub[0] == 4);

        // Servis baterai soak BAT-107 (58% -> 100%) lalu Undo mengembalikannya ke 58%
        int critBefore = service.getCriticalBatteryCount();
        double kwhBefore = service.getTotalEffectiveEnergyKwh();
        assertTrue("Servis baterai soak BAT-107 memulihkan SoH 100%, kurangi kritis & naikkan kWh",
                service.serviceBattery(107)
                        && service.getBatteries().search(107).getSohPercent() == 100
                        && service.getBatteries().search(107).getCycleCount() == 0
                        && service.getCriticalBatteryCount() == critBefore - 1
                        && service.getTotalEffectiveEnergyKwh() > kwhBefore);
        service.undoLastAction();
        assertTrue("Undo servis baterai mengembalikan BAT-107 ke SoH 58%",
                service.getBatteries().search(107).getSohPercent() == 58
                        && service.getCriticalBatteryCount() == critBefore);

        // Hapus stasiun STN-001 (indeks 0) lalu Undo -> harus kembali tepat ke indeks 0, bukan di paling bawah
        service.deleteStation("STN-001");
        assertTrue("Hapus STN-001 mengurangi ukuran stasiun menjadi 19", service.getStations().size() == 19);
        service.undoLastAction();
        assertTrue("Undo hapus STN-001 mengembalikan tepat ke baris pertama (indeks 0)",
                service.getStations().size() == 20
                        && service.getStations().toArray()[0].getStationId().equals("STN-001"));

        // Hapus stasiun tengah STN-005 (indeks 4) lalu Undo -> harus kembali tepat ke indeks 4
        service.deleteStation("STN-005");
        service.undoLastAction();
        assertTrue("Undo hapus STN-005 mengembalikan tepat ke baris indeks 4",
                service.getStations().toArray()[4].getStationId().equals("STN-005"));

        // Hapus baterai BST 2-anak BAT-112 lalu Undo -> harus kembali ke BST dengan ukuran 24
        service.deleteBattery(112);
        assertTrue("Hapus BAT-112 mengurangi ukuran BST menjadi 23",
                service.getBatteries().size() == 23 && service.getBatteries().search(112) == null);
        service.undoLastAction();
        assertTrue("Undo hapus BAT-112 mengembalikan BAT-112 ke BST (ukuran 24)",
                service.getBatteries().size() == 24 && service.getBatteries().search(112) != null);
    }

    private static void testCsvWriteBackRoundTrip() throws IOException {
        Path tempDir = Files.createTempDirectory("voltswap_csv_test");
        try {
            // Salin file CSV awal ke direktori sementara agar data/ asli tidak berubah saat test
            String[] files = {"stations.csv", "batteries.csv", "technicians.csv", "roads.csv", "city_grid.csv"};
            for (String f : files) {
                Files.copy(Path.of("data").resolve(f), tempDir.resolve(f));
            }
            VoltSwapService svc = new VoltSwapService(tempDir);
            svc.addStation(new SwapStation("STN-999", "Stasiun Uji", 5, 4, 10, 1, 5, true), false);
            svc.saveToCsv();

            VoltSwapService reloaded = new VoltSwapService(tempDir);
            assertTrue("Pengayaan CSV write-back: stasiun baru tersimpan dan terbaca kembali",
                    reloaded.getStations().searchById("STN-999") != null
                            && reloaded.getStations().size() == 21);
        } finally {
            try (var stream = Files.list(tempDir)) {
                stream.forEach(p -> {
                    try {
                        Files.deleteIfExists(p);
                    } catch (IOException ignored) {
                    }
                });
            }
            Files.deleteIfExists(tempDir);
        }
    }

    private static void assertTrue(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("[PASS] " + name);
        } else {
            failed++;
            System.out.println("[FAIL] " + name);
        }
    }

    private static void assertEquals(String name, String expected, String actual) {
        assertTrue(name + " (diharapkan=" + expected + ", aktual=" + actual + ")",
                expected.equals(actual));
    }
}
