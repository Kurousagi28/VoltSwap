package uas.voltswap.service;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import uas.voltswap.datastructures.ActionStack;
import uas.voltswap.datastructures.BatteryBST;
import uas.voltswap.datastructures.CityRoadGraph;
import uas.voltswap.datastructures.CityRoadGraph.RouteResult;
import uas.voltswap.datastructures.RecursionAnalytics;
import uas.voltswap.datastructures.RestockQueue;
import uas.voltswap.datastructures.StationLinkedList;
import uas.voltswap.datastructures.TechnicianCircularList;
import uas.voltswap.io.CsvStorage;
import uas.voltswap.model.ActionLog;
import uas.voltswap.model.ActionLog.ActionType;
import uas.voltswap.model.BatteryPack;
import uas.voltswap.model.RestockRequest;
import uas.voltswap.model.SwapStation;
import uas.voltswap.model.Technician;

/**
 * Orkestrator alur operasional VoltSwap yang menghubungkan ketujuh struktur data P09-P15
 * dalam satu siklus kerja terpadu.
 */
public class VoltSwapService {
    public static final int HUB_VERTEX = 0;
    public static final int LOW_STOCK_THRESHOLD = 3;
    public static final int CRITICAL_SOH_THRESHOLD = 75;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final CsvStorage storage;
    private StationLinkedList stations;
    private BatteryBST batteries;
    private TechnicianCircularList technicians;
    private RestockQueue restockQueue;
    private ActionStack actionStack;
    private CityRoadGraph roadGraph;
    private int[][] cityGrid;
    private int requestCounter = 1;

    // Status tampilan terakhir untuk disorot di Konsol maupun GUI Swing
    private RouteResult lastRouteResult;
    private int lastRouteTargetVertex = -1;
    private String lastRouteLabel = "Belum ada rute dihitung";
    private boolean[][] lastFloodHighlight;
    private int lastFloodAreaCount = 0;
    private String lastStatusMessage = "Sistem siap digunakan.";

    public static class DispatchSummary {
        public final boolean success;
        public final String message;
        public final RestockRequest request;
        public final SwapStation station;
        public final Technician technician;
        public final RouteResult route;

        public DispatchSummary(boolean success, String message, RestockRequest request,
                               SwapStation station, Technician technician, RouteResult route) {
            this.success = success;
            this.message = message;
            this.request = request;
            this.station = station;
            this.technician = technician;
            this.route = route;
        }
    }

    public static class FloodZoneReport {
        public final int startRow;
        public final int startCol;
        public final int cellCount;
        public final int[] affectedVertices;
        public final String[] affectedStationIds;
        public final int[] unreachableFromHub;
        public final String message;

        public FloodZoneReport(int startRow, int startCol, int cellCount,
                               int[] affectedVertices, String[] affectedStationIds,
                               int[] unreachableFromHub, String message) {
            this.startRow = startRow;
            this.startCol = startCol;
            this.cellCount = cellCount;
            this.affectedVertices = affectedVertices;
            this.affectedStationIds = affectedStationIds;
            this.unreachableFromHub = unreachableFromHub;
            this.message = message;
        }
    }

    public VoltSwapService(Path dataDir) throws IOException {
        this.storage = new CsvStorage(dataDir);
        reloadFromCsv();
    }

    /** Memuat ulang seluruh data awal dari folder CSV dan mereset antrean/riwayat. */
    public final void reloadFromCsv() throws IOException {
        this.stations = storage.loadStations();
        this.batteries = storage.loadBatteries();
        this.technicians = storage.loadTechnicians();
        this.roadGraph = storage.loadGraph();
        this.cityGrid = storage.loadGrid();
        this.restockQueue = new RestockQueue(20);
        this.actionStack = new ActionStack(50);
        this.requestCounter = 1;
        this.lastRouteResult = null;
        this.lastRouteTargetVertex = -1;
        this.lastRouteLabel = "Belum ada rute dihitung";
        this.lastFloodHighlight = new boolean[cityGrid.length][cityGrid[0].length];
        this.lastFloodAreaCount = 0;
        this.lastStatusMessage = String.format(
                "Data dimuat: %d stasiun, %d baterai, %d teknisi, graf %d simpul/%d sisi.",
                stations.size(), batteries.size(), technicians.size(),
                roadGraph.getVertexCount(), roadGraph.getEdgeCount());
    }

    /** Menyimpan perubahan kembali ke file CSV (Fitur pengayaan). */
    public String saveToCsv() throws IOException {
        storage.saveAll(stations, batteries, technicians, cityGrid);
        lastStatusMessage = "Perubahan berhasil disimpan ke folder data/ (CSV).";
        return lastStatusMessage;
    }

    // ==================== P10: Stasiun (Linked List) ====================

    public boolean addStation(SwapStation station, boolean atFront) {
        if (station == null || stations.searchById(station.getStationId()) != null) {
            lastStatusMessage = "Gagal tambah: ID stasiun sudah terdaftar atau tidak valid.";
            return false;
        }
        if (atFront) {
            stations.insertFirst(station);
        } else {
            stations.insertLast(station);
        }
        recordAction(new ActionLog(
                ActionType.ADD_STATION,
                "Tambah stasiun " + station.getStationId() + " (" + station.getName() + ")",
                now()).withStationSnapshot(station.copy()));
        lastStatusMessage = "Stasiun " + station.getStationId() + " ditambahkan.";
        return true;
    }

    public SwapStation deleteStation(String stationId) {
        int prevIdx = stations.indexOf(stationId);
        SwapStation deleted = stations.deleteById(stationId);
        if (deleted == null) {
            lastStatusMessage = "Stasiun " + stationId + " tidak ditemukan.";
            return null;
        }
        recordAction(new ActionLog(
                ActionType.DELETE_STATION,
                "Hapus stasiun " + deleted.getStationId(),
                now())
                .withStationSnapshot(deleted.copy())
                .withPreviousStationIndex(prevIdx));
        lastStatusMessage = "Stasiun " + deleted.getStationId() + " dihapus.";
        return deleted;
    }

    // ==================== P13: Antrean Restock (Queue) ====================

    public int scanAndEnqueueCriticalStations() {
        int added = 0;
        for (SwapStation st : stations.toArray()) {
            if (st.needsRestock(LOW_STOCK_THRESHOLD) && !restockQueue.containsStation(st.getStationId())) {
                if (enqueueRestockRequest(st.getStationId(), st.getMissingBatteries())) {
                    added++;
                } else {
                    break;
                }
            }
        }
        lastStatusMessage = added > 0
                ? added + " stasiun kritis masuk antrean restock."
                : "Tidak ada stasiun kritis baru (atau antrean penuh).";
        return added;
    }

    public boolean enqueueRestockRequest(String stationId, int batteriesNeeded) {
        SwapStation st = stations.searchById(stationId);
        if (st == null) {
            lastStatusMessage = "Gagal enqueue: stasiun " + stationId + " tidak ditemukan.";
            return false;
        }
        if (restockQueue.isFull()) {
            lastStatusMessage = "Gagal enqueue: antrean restock PENUH (" + restockQueue.getCapacity() + ").";
            return false;
        }
        if (restockQueue.containsStation(st.getStationId())) {
            lastStatusMessage = "Stasiun " + st.getStationId() + " sudah berada di antrean.";
            return false;
        }
        int needed = batteriesNeeded > 0 ? batteriesNeeded : Math.max(1, st.getMissingBatteries());
        String reqId = String.format("REQ-%03d", requestCounter++);
        RestockRequest req = new RestockRequest(reqId, st.getStationId(), needed, now());
        restockQueue.enqueue(req);
        recordAction(new ActionLog(
                ActionType.ENQUEUE_RESTOCK,
                "Antrekan " + reqId + " untuk " + st.getStationId() + " (butuh " + needed + ")",
                now()).withRequestSnapshot(req));
        lastStatusMessage = "Tiket " + reqId + " (" + st.getStationId() + ") masuk antrean.";
        return true;
    }

    // ============ P13 + P11 + P15 + P10 + P12: Alur Dispatch Terpadu ============

    public DispatchSummary dispatchNextRestock() {
        if (restockQueue.isEmpty()) {
            String msg = "Antrean restock KOSONG — tidak ada permintaan untuk diproses.";
            lastStatusMessage = msg;
            return new DispatchSummary(false, msg, null, null, null, null);
        }
        if (technicians.isEmpty()) {
            String msg = "Tidak ada teknisi tersedia pada Circular List.";
            lastStatusMessage = msg;
            return new DispatchSummary(false, msg, null, null, null, null);
        }

        RestockRequest req = restockQueue.peek();
        SwapStation st = stations.searchById(req.getStationId());
        if (st == null) {
            restockQueue.dequeue();
            String msg = "Stasiun " + req.getStationId() + " sudah tidak ada; tiket dibuang.";
            lastStatusMessage = msg;
            return new DispatchSummary(false, msg, req, null, null, null);
        }

        int prevRouteTarget = lastRouteTargetVertex;
        String prevRouteLbl = lastRouteLabel;
        RouteResult route = roadGraph.dijkstra(HUB_VERTEX, st.getCorridorNodeId());
        lastRouteResult = route;
        lastRouteTargetVertex = st.getCorridorNodeId();
        lastRouteLabel = "Hub [0] -> " + st.getStationId() + " (Koridor [" + st.getCorridorNodeId() + "])";

        if (!route.reachable) {
            String msg = String.format(
                    "RUTE TERPUTUS ke %s (Koridor %d)! Koridor terblokir/terisolasi. Tiket tetap di depan antrean.",
                    st.getStationId(), st.getCorridorNodeId());
            lastStatusMessage = msg;
            return new DispatchSummary(false, msg, req, st, null, route);
        }

        // Jalankan transaksi: keluarkan dari Queue, putar Circular List, update stok stasiun
        restockQueue.dequeue();
        String prevTurnId = technicians.peekCurrent().getTechId();
        Technician tech = technicians.rotateNext();
        int delivered = Math.min(tech.getCarryCapacity(), req.getBatteriesNeeded());
        int prevStock = st.getChargedCount();
        st.setChargedCount(prevStock + delivered);
        tech.incrementTasks();

        recordAction(new ActionLog(
                ActionType.DISPATCH_RUNNER,
                String.format("Kirim %s ke %s (+%d unit, %d mnt)",
                        tech.getTechId(), st.getStationId(), delivered, route.totalMinutes),
                now())
                .withRequestSnapshot(req)
                .withStationSnapshot(st.copy())
                .withTechSnapshot(tech)
                .withPreviousTurnTechId(prevTurnId)
                .withPreviousChargedCount(prevStock)
                .withPreviousRoute(prevRouteTarget, prevRouteLbl));

        String msg = String.format(
                "TUGAS TERKIRIM: %s (%s) mengantar +%d baterai ke %s via %s (%d menit). Stok: %d -> %d/%d.",
                tech.getTechId(), tech.getName(), delivered, st.getStationId(),
                roadGraph.formatPath(route), route.totalMinutes,
                prevStock, st.getChargedCount(), st.getSlotCapacity());
        lastStatusMessage = msg;
        return new DispatchSummary(true, msg, req, st, tech, route);
    }

    public RouteResult previewShortestRoute(int targetVertex) {
        RouteResult route = roadGraph.dijkstra(HUB_VERTEX, targetVertex);
        lastRouteResult = route;
        lastRouteTargetVertex = targetVertex;
        lastRouteLabel = "Pratinjau Hub [0] -> [" + targetVertex + "] " + roadGraph.getVertexName(targetVertex);
        lastStatusMessage = route.reachable
                ? lastRouteLabel + ": " + route.totalMinutes + " menit."
                : lastRouteLabel + ": TIDAK TERJANGKAU (graf terputus/terblokir).";
        return route;
    }

    // ==================== P09 + P15: Flood Fill Zona Gangguan ====================

    public FloodZoneReport triggerOutageFloodFill(int row, int col) {
        int rows = cityGrid.length;
        int cols = cityGrid[0].length;
        if (row < 0 || row >= rows || col < 0 || col >= cols) {
            return new FloodZoneReport(row, col, 0, new int[0], new String[0],
                    roadGraph.findUnreachableVertices(HUB_VERTEX), "Koordinat grid di luar batas.");
        }

        int oldClickedValue = cityGrid[row][col];
        cityGrid[row][col] = 1; // tandai gangguan listrik / defisit di sel yang dipilih

        boolean[][] visited = new boolean[rows][cols];
        int[][] cells = new int[rows * cols][2];
        int[] countHolder = new int[]{0};
        int areaCount = RecursionAnalytics.collectOutageZoneCells(cityGrid, visited, row, col, cells, countHolder);

        int[][] exactCells = new int[countHolder[0]][2];
        int[] prevCellVals = new int[countHolder[0]];
        for (int i = 0; i < countHolder[0]; i++) {
            exactCells[i][0] = cells[i][0];
            exactCells[i][1] = cells[i][1];
            prevCellVals[i] = (exactCells[i][0] == row && exactCells[i][1] == col) ? oldClickedValue : 1;
        }

        // Identifikasi stasiun & koridor yang berada di dalam zona flood fill
        SwapStation[] allStations = stations.toArray();
        boolean[] vertexFlag = new boolean[roadGraph.getVertexCount()];
        String[] tempStIds = new String[allStations.length];
        int stCount = 0;
        for (SwapStation st : allStations) {
            if (visited[st.getGridRow()][st.getGridCol()]) {
                tempStIds[stCount++] = st.getStationId();
                if (st.getCorridorNodeId() != HUB_VERTEX) {
                    vertexFlag[st.getCorridorNodeId()] = true;
                }
            }
        }

        int vCount = 0;
        for (boolean f : vertexFlag) {
            if (f) {
                vCount++;
            }
        }
        int[] affectedVertices = new int[vCount];
        boolean[] prevVertexBlocked = new boolean[vCount];
        int vi = 0;
        for (int v = 0; v < vertexFlag.length; v++) {
            if (vertexFlag[v]) {
                affectedVertices[vi] = v;
                prevVertexBlocked[vi] = roadGraph.isVertexBlocked(v);
                roadGraph.setVertexBlocked(v, true);
                vi++;
            }
        }

        String[] affectedStationIds = new String[stCount];
        System.arraycopy(tempStIds, 0, affectedStationIds, 0, stCount);

        lastFloodHighlight = visited;
        lastFloodAreaCount = areaCount;

        recordAction(new ActionLog(
                ActionType.APPLY_OUTAGE_ZONE,
                String.format("Flood fill gangguan (%d,%d) luas %d sel, %d koridor ditutup",
                        row, col, areaCount, affectedVertices.length),
                now()).withZoneState(affectedVertices, prevVertexBlocked, exactCells, prevCellVals));

        int[] unreachable = roadGraph.findUnreachableVertices(HUB_VERTEX);
        String msg = String.format(
                "Flood Fill (%d,%d): luas %d sel terhubung, %d stasiun terdampak, %d koridor ditutup, %d koridor tak terjangkau dari Hub.",
                row, col, areaCount, affectedStationIds.length, affectedVertices.length, unreachable.length);
        lastStatusMessage = msg;
        return new FloodZoneReport(row, col, areaCount, affectedVertices, affectedStationIds, unreachable, msg);
    }

    public boolean toggleEdgeBlock(int u, int v) {
        boolean oldBlocked = roadGraph.isEdgeBlocked(u, v);
        boolean ok = roadGraph.setEdgeBlocked(u, v, !oldBlocked);
        if (!ok) {
            lastStatusMessage = String.format("Ruas jalan %d - %d tidak ditemukan.", u, v);
            return false;
        }
        recordAction(new ActionLog(
                ActionType.TOGGLE_EDGE_BLOCK,
                String.format("%s ruas [%d]-[%d]", !oldBlocked ? "Tutup" : "Buka", u, v),
                now()).withEdgeState(u, v, oldBlocked));
        lastStatusMessage = String.format("Ruas [%d] %s <-> [%d] %s sekarang %s.",
                u, roadGraph.getVertexName(u), v, roadGraph.getVertexName(v),
                !oldBlocked ? "DITUTUP" : "DIBUKA");
        return true;
    }

    public void clearAllOutages() {
        for (int r = 0; r < cityGrid.length; r++) {
            for (int c = 0; c < cityGrid[r].length; c++) {
                cityGrid[r][c] = 0;
            }
        }
        for (int v = 0; v < roadGraph.getVertexCount(); v++) {
            roadGraph.setVertexBlocked(v, false);
        }
        for (CityRoadGraph.RoadEdge e : roadGraph.getAllEdges()) {
            roadGraph.setEdgeBlocked(e.from, e.to, false);
        }
        lastFloodHighlight = new boolean[cityGrid.length][cityGrid[0].length];
        lastFloodAreaCount = 0;
        lastStatusMessage = "Seluruh gangguan listrik dan blokade jalan telah dibersihkan.";
    }

    // ==================== P14: Unit Baterai (BST) ====================

    public boolean addOrUpdateBattery(BatteryPack pack) {
        if (pack == null) {
            return false;
        }
        BatteryPack existing = batteries.search(pack.getBatteryId());
        if (existing == null) {
            batteries.insert(pack);
            recordAction(new ActionLog(
                    ActionType.ADD_BATTERY,
                    "Tambah baterai BAT-" + pack.getBatteryId(),
                    now()).withBatterySnapshot(pack.copy()));
            lastStatusMessage = "Baterai BAT-" + pack.getBatteryId() + " ditambahkan ke BST.";
        } else {
            BatteryPack before = existing.copy();
            batteries.insert(pack);
            recordAction(new ActionLog(
                    ActionType.UPDATE_BATTERY_SOH,
                    String.format("Update BAT-%d SoH %d%% -> %d%%",
                            pack.getBatteryId(), before.getSohPercent(), pack.getSohPercent()),
                    now()).withBatterySnapshot(before));
            lastStatusMessage = "Data BAT-" + pack.getBatteryId() + " diperbarui.";
        }
        return true;
    }

    /** Rekondisi/servis baterai soak: memulihkan SoH ke 100% dan mereset siklus charge (mendukung Undo). */
    public boolean serviceBattery(int batteryId) {
        BatteryPack existing = batteries.search(batteryId);
        if (existing == null) {
            lastStatusMessage = "Baterai BAT-" + batteryId + " tidak ditemukan di BST.";
            return false;
        }
        if (existing.getSohPercent() >= 100 && existing.getCycleCount() == 0) {
            lastStatusMessage = "Baterai BAT-" + batteryId + " sudah dalam kondisi 100% (tidak perlu servis).";
            return false;
        }
        BatteryPack before = existing.copy();
        BatteryPack refurbished = new BatteryPack(
                existing.getBatteryId(),
                existing.getSerialCode(),
                existing.getStationId(),
                100,
                existing.getCapacityKwh(),
                0);
        batteries.insert(refurbished);
        recordAction(new ActionLog(
                ActionType.UPDATE_BATTERY_SOH,
                String.format("Servis BAT-%d (SoH %d%% -> 100%%)", batteryId, before.getSohPercent()),
                now()).withBatterySnapshot(before));
        lastStatusMessage = String.format(
                "Servis selesai: BAT-%d pulih dari SoH %d%% menjadi 100%% (siklus direset ke 0).",
                batteryId, before.getSohPercent());
        return true;
    }

    public boolean deleteBattery(int batteryId) {
        BatteryPack existing = batteries.search(batteryId);
        if (existing == null) {
            lastStatusMessage = "Baterai BAT-" + batteryId + " tidak ditemukan di BST.";
            return false;
        }
        boolean deleted = batteries.delete(batteryId);
        if (deleted) {
            recordAction(new ActionLog(
                    ActionType.DELETE_BATTERY,
                    "Hapus baterai BAT-" + batteryId + " dari BST",
                    now()).withBatterySnapshot(existing.copy()));
            lastStatusMessage = "Baterai BAT-" + batteryId + " dihapus dari BST.";
        }
        return deleted;
    }

    // ==================== P12: Undo / Rollback (Stack) ====================

    public String undoLastAction() {
        if (actionStack.isEmpty()) {
            lastStatusMessage = "Tidak ada aksi yang bisa dibatalkan (Stack KOSONG).";
            return lastStatusMessage;
        }
        ActionLog log = actionStack.pop();
        switch (log.getType()) {
            case ADD_STATION -> stations.deleteById(log.getStationSnapshot().getStationId());
            case DELETE_STATION -> {
                if (log.getPreviousStationIndex() >= 0) {
                    stations.insertAt(log.getPreviousStationIndex(), log.getStationSnapshot());
                } else {
                    stations.insertLast(log.getStationSnapshot());
                }
            }
            case ENQUEUE_RESTOCK -> restockQueue.removeByRequestId(log.getRequestSnapshot().getRequestId());
            case DISPATCH_RUNNER -> {
                SwapStation st = stations.searchById(log.getStationSnapshot().getStationId());
                if (st != null) {
                    st.setChargedCount(log.getPreviousChargedCount());
                }
                if (log.getTechSnapshot() != null) {
                    log.getTechSnapshot().decrementTasks();
                }
                if (log.getPreviousTurnTechId() != null) {
                    technicians.setCurrentById(log.getPreviousTurnTechId());
                }
                if (log.getRequestSnapshot() != null) {
                    restockQueue.prependFront(log.getRequestSnapshot());
                }
                lastRouteTargetVertex = log.getPreviousRouteTarget();
                lastRouteLabel = log.getPreviousRouteLabel() != null
                        ? log.getPreviousRouteLabel() : "Belum ada rute dihitung";
                recomputeActiveRoute();
            }
            case ADD_BATTERY -> batteries.delete(log.getBatterySnapshot().getBatteryId());
            case DELETE_BATTERY, UPDATE_BATTERY_SOH -> batteries.insert(log.getBatterySnapshot());
            case TOGGLE_EDGE_BLOCK -> {
                roadGraph.setEdgeBlocked(log.getEdgeU(), log.getEdgeV(), log.isPreviousEdgeBlocked());
                recomputeActiveRoute();
            }
            case APPLY_OUTAGE_ZONE -> {
                int[] verts = log.getAffectedVertices();
                boolean[] prevVerts = log.getPreviousVertexBlocked();
                if (verts != null && prevVerts != null) {
                    for (int i = 0; i < verts.length; i++) {
                        roadGraph.setVertexBlocked(verts[i], prevVerts[i]);
                    }
                }
                int[][] cells = log.getAffectedGridCells();
                int[] prevVals = log.getPreviousGridValues();
                if (cells != null && prevVals != null) {
                    for (int i = 0; i < cells.length; i++) {
                        cityGrid[cells[i][0]][cells[i][1]] = prevVals[i];
                    }
                }
                lastFloodHighlight = new boolean[cityGrid.length][cityGrid[0].length];
                lastFloodAreaCount = 0;
                recomputeActiveRoute();
            }
        }
        lastStatusMessage = "UNDO BERHASIL: " + log.getDescription();
        return lastStatusMessage;
    }

    /** Menghitung ulang rute Dijkstra aktif setelah status graf/blokade berubah atau di-Undo. */
    private void recomputeActiveRoute() {
        if (lastRouteTargetVertex >= 0) {
            lastRouteResult = roadGraph.dijkstra(HUB_VERTEX, lastRouteTargetVertex);
        } else {
            lastRouteResult = null;
            lastRouteLabel = "Belum ada rute dihitung";
        }
    }

    // ==================== Analitik Rekursif (P09) ====================

    public double getTotalEffectiveEnergyKwh() {
        return RecursionAnalytics.sumEffectiveEnergyRecursive(batteries.getRoot());
    }

    public int getCriticalBatteryCount() {
        return RecursionAnalytics.countCriticalSoHRecursive(batteries.getRoot(), CRITICAL_SOH_THRESHOLD);
    }

    public int countActiveStations() {
        int count = 0;
        for (SwapStation st : stations.toArray()) {
            if (st.isActive()) {
                count++;
            }
        }
        return count;
    }

    private void recordAction(ActionLog log) {
        if (!actionStack.push(log)) {
            // Stack penuh: tidak melempar crash, hanya memberi catatan di status
            lastStatusMessage = "Peringatan: Stack Undo PENUH (" + actionStack.getCapacity() + ").";
        }
    }

    private String now() {
        return LocalTime.now().format(TIME_FMT);
    }

    // ==================== Getters ====================

    public StationLinkedList getStations() {
        return stations;
    }

    public BatteryBST getBatteries() {
        return batteries;
    }

    public TechnicianCircularList getTechnicians() {
        return technicians;
    }

    public RestockQueue getRestockQueue() {
        return restockQueue;
    }

    public ActionStack getActionStack() {
        return actionStack;
    }

    public CityRoadGraph getRoadGraph() {
        return roadGraph;
    }

    public int[][] getCityGrid() {
        return cityGrid;
    }

    public RouteResult getLastRouteResult() {
        return lastRouteResult;
    }

    public String getLastRouteLabel() {
        return lastRouteLabel;
    }

    public boolean[][] getLastFloodHighlight() {
        return lastFloodHighlight;
    }

    public int getLastFloodAreaCount() {
        return lastFloodAreaCount;
    }

    public String getLastStatusMessage() {
        return lastStatusMessage;
    }
}
