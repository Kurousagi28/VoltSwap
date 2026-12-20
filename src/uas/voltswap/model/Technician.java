package uas.voltswap.model;

/**
 * Merepresentasikan teknisi lapangan (battery runner) pada rotasi Circular Linked List.
 */
public class Technician {
    private final String techId;
    private String name;
    private String vehiclePlate;
    private int carryCapacity;
    private int totalAssignedTasks;

    public Technician(String techId, String name, String vehiclePlate,
                      int carryCapacity, int totalAssignedTasks) {
        this.techId = techId;
        this.name = name;
        this.vehiclePlate = vehiclePlate;
        this.carryCapacity = Math.max(1, carryCapacity);
        this.totalAssignedTasks = Math.max(0, totalAssignedTasks);
    }

    public String getTechId() {
        return techId;
    }

    public String getName() {
        return name;
    }

    public String getVehiclePlate() {
        return vehiclePlate;
    }

    public int getCarryCapacity() {
        return carryCapacity;
    }

    public int getTotalAssignedTasks() {
        return totalAssignedTasks;
    }

    public void incrementTasks() {
        this.totalAssignedTasks++;
    }

    public void decrementTasks() {
        if (this.totalAssignedTasks > 0) {
            this.totalAssignedTasks--;
        }
    }

    public String toCsvRow() {
        return String.join(",",
                techId,
                name.replace(",", " "),
                vehiclePlate.replace(",", " "),
                String.valueOf(carryCapacity),
                String.valueOf(totalAssignedTasks));
    }

    @Override
    public String toString() {
        return String.format("%s | %-16s | Armada:%-10s | Kap:%d | Tugas:%d",
                techId, name, vehiclePlate, carryCapacity, totalAssignedTasks);
    }
}
