package uas.voltswap.model;

/**
 * Merepresentasikan permintaan pengisian ulang stok baterai (restock) di Queue FIFO.
 */
public class RestockRequest {
    private final String requestId;
    private final String stationId;
    private final int batteriesNeeded;
    private final String timestampLabel;

    public RestockRequest(String requestId, String stationId,
                          int batteriesNeeded, String timestampLabel) {
        this.requestId = requestId;
        this.stationId = stationId;
        this.batteriesNeeded = Math.max(1, batteriesNeeded);
        this.timestampLabel = timestampLabel;
    }

    public String getRequestId() {
        return requestId;
    }

    public String getStationId() {
        return stationId;
    }

    public int getBatteriesNeeded() {
        return batteriesNeeded;
    }

    public String getTimestampLabel() {
        return timestampLabel;
    }

    @Override
    public String toString() {
        return String.format("[%s] Stasiun:%s | Butuh:%d baterai | Masuk:%s",
                requestId, stationId, batteriesNeeded, timestampLabel);
    }
}
