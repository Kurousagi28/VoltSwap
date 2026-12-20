package uas.voltswap.model;

/**
 * Snapshot satu aksi operasional untuk mendukung pembatalan (Undo) berbasis Stack (LIFO).
 */
public class ActionLog {
    public enum ActionType {
        ADD_STATION,
        DELETE_STATION,
        ENQUEUE_RESTOCK,
        DISPATCH_RUNNER,
        ADD_BATTERY,
        DELETE_BATTERY,
        UPDATE_BATTERY_SOH,
        TOGGLE_EDGE_BLOCK,
        APPLY_OUTAGE_ZONE
    }

    private final ActionType type;
    private final String description;
    private final String timestampLabel;

    // Field snapshot opsional sesuai jenis aksi
    private SwapStation stationSnapshot;
    private BatteryPack batterySnapshot;
    private RestockRequest requestSnapshot;
    private Technician techSnapshot;
    private String previousTurnTechId;
    private int previousChargedCount;
    private int edgeU;
    private int edgeV;
    private boolean previousEdgeBlocked;
    private int[] affectedVertices;
    private boolean[] previousVertexBlocked;
    private int[][] affectedGridCells;
    private int[] previousGridValues;
    private int previousRouteTarget = -1;
    private String previousRouteLabel;
    private int previousStationIndex = -1;

    public ActionLog(ActionType type, String description, String timestampLabel) {
        this.type = type;
        this.description = description;
        this.timestampLabel = timestampLabel;
    }

    public ActionType getType() {
        return type;
    }

    public String getDescription() {
        return description;
    }

    public String getTimestampLabel() {
        return timestampLabel;
    }

    public SwapStation getStationSnapshot() {
        return stationSnapshot;
    }

    public ActionLog withStationSnapshot(SwapStation stationSnapshot) {
        this.stationSnapshot = stationSnapshot;
        return this;
    }

    public BatteryPack getBatterySnapshot() {
        return batterySnapshot;
    }

    public ActionLog withBatterySnapshot(BatteryPack batterySnapshot) {
        this.batterySnapshot = batterySnapshot;
        return this;
    }

    public RestockRequest getRequestSnapshot() {
        return requestSnapshot;
    }

    public ActionLog withRequestSnapshot(RestockRequest requestSnapshot) {
        this.requestSnapshot = requestSnapshot;
        return this;
    }

    public Technician getTechSnapshot() {
        return techSnapshot;
    }

    public ActionLog withTechSnapshot(Technician techSnapshot) {
        this.techSnapshot = techSnapshot;
        return this;
    }

    public String getPreviousTurnTechId() {
        return previousTurnTechId;
    }

    public ActionLog withPreviousTurnTechId(String previousTurnTechId) {
        this.previousTurnTechId = previousTurnTechId;
        return this;
    }

    public int getPreviousChargedCount() {
        return previousChargedCount;
    }

    public ActionLog withPreviousChargedCount(int previousChargedCount) {
        this.previousChargedCount = previousChargedCount;
        return this;
    }

    public int getEdgeU() {
        return edgeU;
    }

    public int getEdgeV() {
        return edgeV;
    }

    public boolean isPreviousEdgeBlocked() {
        return previousEdgeBlocked;
    }

    public ActionLog withEdgeState(int u, int v, boolean previousBlocked) {
        this.edgeU = u;
        this.edgeV = v;
        this.previousEdgeBlocked = previousBlocked;
        return this;
    }

    public int[] getAffectedVertices() {
        return affectedVertices;
    }

    public boolean[] getPreviousVertexBlocked() {
        return previousVertexBlocked;
    }

    public int[][] getAffectedGridCells() {
        return affectedGridCells;
    }

    public int[] getPreviousGridValues() {
        return previousGridValues;
    }

    public ActionLog withZoneState(int[] affectedVertices, boolean[] previousVertexBlocked,
                                   int[][] affectedGridCells, int[] previousGridValues) {
        this.affectedVertices = affectedVertices;
        this.previousVertexBlocked = previousVertexBlocked;
        this.affectedGridCells = affectedGridCells;
        this.previousGridValues = previousGridValues;
        return this;
    }

    public int getPreviousRouteTarget() {
        return previousRouteTarget;
    }

    public String getPreviousRouteLabel() {
        return previousRouteLabel;
    }

    public ActionLog withPreviousRoute(int targetVertex, String routeLabel) {
        this.previousRouteTarget = targetVertex;
        this.previousRouteLabel = routeLabel;
        return this;
    }

    public int getPreviousStationIndex() {
        return previousStationIndex;
    }

    public ActionLog withPreviousStationIndex(int index) {
        this.previousStationIndex = index;
        return this;
    }

    @Override
    public String toString() {
        return String.format("[%s] %-18s | %s", timestampLabel, type, description);
    }
}
