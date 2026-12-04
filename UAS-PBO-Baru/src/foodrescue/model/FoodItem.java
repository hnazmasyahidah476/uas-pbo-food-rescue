package foodrescue.model;

import foodrescue.exception.InsufficientStockException;
import foodrescue.exception.InvalidDataException;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * ABSTRACTION & POLYMORPHISM:
 * Kelas abstrak FoodItem merepresentasikan item makanan donasi.
 * Setiap subclass wajib meng-override isEligible(LocalDateTime) sesuai aturan kelayakan konsumsi.
 */
public abstract class FoodItem {
    private final String itemId;
    private final String donationId;
    private final String donorId;
    private final String donorName;
    private final String name;
    private final int initialQuantity;
    private int remainingQuantity;
    private final String unit;
    private final double weightKgPerUnit;
    private final LocalDateTime createdAt;

    protected FoodItem(String itemId, String donationId, String donorId, String donorName,
                       String name, int quantity, String unit, double weightKgPerUnit,
                       LocalDateTime createdAt) {
        this(itemId, donationId, donorId, donorName, name, quantity, quantity, unit, weightKgPerUnit, createdAt);
    }

    protected FoodItem(String itemId, String donationId, String donorId, String donorName,
                       String name, int initialQuantity, int remainingQuantity,
                       String unit, double weightKgPerUnit, LocalDateTime createdAt) {
        requireText(itemId, "ID Item");
        requireText(donationId, "ID Donasi");
        requireText(donorId, "ID Donor");
        requireText(name, "Nama makanan");
        if (initialQuantity <= 0) throw new InvalidDataException("Jumlah donasi harus > 0");
        if (remainingQuantity < 0 || remainingQuantity > initialQuantity) {
            throw new InvalidDataException("Sisa stok item tidak valid");
        }
        if (weightKgPerUnit <= 0) throw new InvalidDataException("Berat per unit harus > 0 kg");

        this.itemId = itemId.trim();
        this.donationId = donationId.trim();
        this.donorId = donorId.trim();
        this.donorName = (donorName == null || donorName.isBlank()) ? "Donor" : donorName.trim();
        this.name = name.trim();
        this.initialQuantity = initialQuantity;
        this.remainingQuantity = remainingQuantity;
        this.unit = (unit == null || unit.isBlank()) ? "porsi" : unit.trim();
        this.weightKgPerUnit = weightKgPerUnit;
        this.createdAt = createdAt == null ? LocalDateTime.now() : createdAt;
    }

    private static void requireText(String val, String label) {
        if (val == null || val.isBlank()) {
            throw new InvalidDataException(label + " wajib diisi");
        }
    }

    // ------------------------------------------------------------------
    // ABSTRACT METHODS (Polymorphism)
    // ------------------------------------------------------------------
    public abstract String getFoodType();
    public abstract String getCategoryLabel();
    public abstract boolean isEligible(LocalDateTime now);
    public abstract String getEligibilityRuleDescription();
    public abstract long getRemainingMinutes(LocalDateTime now);
    public abstract String getIneligibilityReason(LocalDateTime now);
    public abstract String getSpecialDetail();

    // ------------------------------------------------------------------
    // BUSINESS LOGIC
    // ------------------------------------------------------------------
    public boolean isDistributable(LocalDateTime now) {
        return remainingQuantity > 0 && isEligible(now);
    }

    public String getRemainingShelfLifeLabel(LocalDateTime now) {
        long mins = getRemainingMinutes(now);
        if (!isEligible(now) || mins <= 0) {
            return "Tidak Layak / Kedaluwarsa";
        }
        if (mins >= 24 * 60) {
            long days = mins / (24 * 60);
            long hours = (mins % (24 * 60)) / 60;
            return days + " hari " + hours + " jam tersisa";
        }
        long hours = mins / 60;
        long remMins = mins % 60;
        if (hours > 0) {
            return hours + " jam " + remMins + " mnt tersisa";
        }
        return remMins + " menit tersisa";
    }

    public void reduceStock(int amount) throws InsufficientStockException {
        if (amount <= 0) {
            throw new InvalidDataException("Jumlah penyaluran harus > 0");
        }
        if (amount > remainingQuantity) {
            throw new InsufficientStockException(itemId, amount, remainingQuantity);
        }
        this.remainingQuantity -= amount;
    }

    public String getItemId() { return itemId; }
    public String getDonationId() { return donationId; }
    public String getDonorId() { return donorId; }
    public String getDonorName() { return donorName; }
    public String getName() { return name; }
    public int getInitialQuantity() { return initialQuantity; }
    public int getRemainingQuantity() { return remainingQuantity; }
    public String getUnit() { return unit; }
    public double getWeightKgPerUnit() { return weightKgPerUnit; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof FoodItem other)) return false;
        return itemId.equals(other.itemId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(itemId);
    }
}
