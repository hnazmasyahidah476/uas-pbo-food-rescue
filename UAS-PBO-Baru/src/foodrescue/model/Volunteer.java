package foodrescue.model;

import foodrescue.exception.InvalidDataException;

import java.time.LocalDateTime;

/**
 * INHERITANCE: Volunteer adalah relawan/kurir yang bertugas mengantar donasi makanan.
 */
public class Volunteer extends User {
    private final String vehicleType;
    private final int maxCapacityPortions;
    private boolean available;
    private int completedDeliveries;

    public Volunteer(String userId, String name, String email, String passwordHash,
                     String phone, String address, String vehicleType,
                     int maxCapacityPortions, boolean available, int completedDeliveries,
                     LocalDateTime createdAt) {
        super(userId, name, email, passwordHash, phone, address, createdAt);
        if (maxCapacityPortions <= 0) throw new InvalidDataException("Kapasitas kurir harus > 0");
        this.vehicleType = (vehicleType == null || vehicleType.isBlank()) ? "Motor Box" : vehicleType.trim();
        this.maxCapacityPortions = maxCapacityPortions;
        this.available = available;
        this.completedDeliveries = Math.max(0, completedDeliveries);
    }

    @Override
    public Role getRole() {
        return Role.VOLUNTEER;
    }

    @Override
    public String getProfileSummary() {
        return vehicleType + " • Kapasitas " + maxCapacityPortions + " porsi (" + (available ? "Siap" : "Bertugas") + ")";
    }

    public String getVehicleType() { return vehicleType; }
    public int getMaxCapacityPortions() { return maxCapacityPortions; }
    public boolean isAvailable() { return available; }
    public int getCompletedDeliveries() { return completedDeliveries; }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public void incrementCompletedDeliveries() {
        this.completedDeliveries++;
    }
}
