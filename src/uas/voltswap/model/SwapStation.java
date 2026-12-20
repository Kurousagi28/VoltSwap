package uas.voltswap.model;

/**
 * Merepresentasikan satu unit Stasiun Penukaran Baterai Kendaraan Listrik Umum (SPBKLU).
 */
public class SwapStation {
    private final String stationId;
    private String name;
    private int corridorNodeId;
    private int chargedCount;
    private int slotCapacity;
    private int gridRow;
    private int gridCol;
    private boolean active;

    public SwapStation(String stationId, String name, int corridorNodeId,
                       int chargedCount, int slotCapacity,
                       int gridRow, int gridCol, boolean active) {
        this.stationId = stationId;
        this.name = name;
        this.corridorNodeId = corridorNodeId;
        this.chargedCount = Math.max(0, Math.min(chargedCount, slotCapacity));
        this.slotCapacity = Math.max(1, slotCapacity);
        this.gridRow = gridRow;
        this.gridCol = gridCol;
        this.active = active;
    }

    public String getStationId() {
        return stationId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getCorridorNodeId() {
        return corridorNodeId;
    }

    public void setCorridorNodeId(int corridorNodeId) {
        this.corridorNodeId = corridorNodeId;
    }

    public int getChargedCount() {
        return chargedCount;
    }

    public void setChargedCount(int chargedCount) {
        this.chargedCount = Math.max(0, Math.min(chargedCount, slotCapacity));
    }

    public int getSlotCapacity() {
        return slotCapacity;
    }

    public void setSlotCapacity(int slotCapacity) {
        this.slotCapacity = Math.max(1, slotCapacity);
        if (this.chargedCount > this.slotCapacity) {
            this.chargedCount = this.slotCapacity;
        }
    }

    public int getGridRow() {
        return gridRow;
    }

    public int getGridCol() {
        return gridCol;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean needsRestock(int threshold) {
        return active && chargedCount < threshold;
    }

    public int getMissingBatteries() {
        return Math.max(0, slotCapacity - chargedCount);
    }

    public SwapStation copy() {
        return new SwapStation(stationId, name, corridorNodeId,
                chargedCount, slotCapacity, gridRow, gridCol, active);
    }

    public String toCsvRow() {
        return String.join(",",
                stationId,
                name.replace(",", " "),
                String.valueOf(corridorNodeId),
                String.valueOf(chargedCount),
                String.valueOf(slotCapacity),
                String.valueOf(gridRow),
                String.valueOf(gridCol),
                String.valueOf(active));
    }

    @Override
    public String toString() {
        return String.format("%s | %-28s | Koridor:%d | Stok:%2d/%2d | Grid:(%d,%d) | %s",
                stationId, name, corridorNodeId, chargedCount, slotCapacity,
                gridRow, gridCol, active ? "AKTIF" : "NONAKTIF");
    }
}
