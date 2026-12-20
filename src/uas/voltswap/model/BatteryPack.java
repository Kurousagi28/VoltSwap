package uas.voltswap.model;

import java.util.Locale;

/**
 * Merepresentasikan satu paket baterai motor listrik yang diindeks di Binary Search Tree (BST).
 */
public class BatteryPack {
    private final int batteryId;
    private String serialCode;
    private String stationId;
    private int sohPercent;
    private double capacityKwh;
    private int cycleCount;

    public BatteryPack(int batteryId, String serialCode, String stationId,
                       int sohPercent, double capacityKwh, int cycleCount) {
        this.batteryId = batteryId;
        this.serialCode = serialCode;
        this.stationId = stationId;
        this.sohPercent = Math.max(0, Math.min(100, sohPercent));
        this.capacityKwh = Math.max(0.1, capacityKwh);
        this.cycleCount = Math.max(0, cycleCount);
    }

    public int getBatteryId() {
        return batteryId;
    }

    public String getSerialCode() {
        return serialCode;
    }

    public void setSerialCode(String serialCode) {
        this.serialCode = serialCode;
    }

    public String getStationId() {
        return stationId;
    }

    public void setStationId(String stationId) {
        this.stationId = stationId;
    }

    public int getSohPercent() {
        return sohPercent;
    }

    public void setSohPercent(int sohPercent) {
        this.sohPercent = Math.max(0, Math.min(100, sohPercent));
    }

    public double getCapacityKwh() {
        return capacityKwh;
    }

    public int getCycleCount() {
        return cycleCount;
    }

    public void setCycleCount(int cycleCount) {
        this.cycleCount = Math.max(0, cycleCount);
    }

    /** Kapasitas energi riil berdasarkan persentase kesehatan baterai (SoH). */
    public double effectiveEnergyKwh() {
        return capacityKwh * (sohPercent / 100.0);
    }

    public boolean isCritical(int sohThreshold) {
        return sohPercent < sohThreshold;
    }

    public BatteryPack copy() {
        return new BatteryPack(batteryId, serialCode, stationId,
                sohPercent, capacityKwh, cycleCount);
    }

    public String toCsvRow() {
        return String.format(Locale.US, "%d,%s,%s,%d,%.2f,%d",
                batteryId, serialCode, stationId, sohPercent, capacityKwh, cycleCount);
    }

    @Override
    public String toString() {
        return String.format("BAT-%d (%s) | Stasiun:%s | SoH:%3d%% | Energi:%.2f/%.2f kWh | Siklus:%d",
                batteryId, serialCode, stationId, sohPercent,
                effectiveEnergyKwh(), capacityKwh, cycleCount);
    }
}
