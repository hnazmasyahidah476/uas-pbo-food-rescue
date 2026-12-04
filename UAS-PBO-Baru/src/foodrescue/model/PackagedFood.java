package foodrescue.model;

import foodrescue.exception.InvalidDataException;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * POLYMORPHISM: Makanan kemasan dilihat dari tanggal kedaluwarsa dan keutuhan segel kemasan.
 */
public class PackagedFood extends FoodItem {
    private final LocalDate expiryDate;
    private final boolean sealed;
    private final String brand;

    public PackagedFood(String itemId, String donationId, String donorId, String donorName,
                        String name, int quantity, String unit, double weightKgPerUnit,
                        LocalDate expiryDate, boolean sealed, String brand, LocalDateTime createdAt) {
        this(itemId, donationId, donorId, donorName, name, quantity, quantity, unit, weightKgPerUnit,
                expiryDate, sealed, brand, createdAt);
    }

    public PackagedFood(String itemId, String donationId, String donorId, String donorName,
                        String name, int initialQuantity, int remainingQuantity,
                        String unit, double weightKgPerUnit,
                        LocalDate expiryDate, boolean sealed, String brand, LocalDateTime createdAt) {
        super(itemId, donationId, donorId, donorName, name, initialQuantity, remainingQuantity, unit, weightKgPerUnit, createdAt);
        if (expiryDate == null) throw new InvalidDataException("Tanggal kedaluwarsa wajib diisi");
        this.expiryDate = expiryDate;
        this.sealed = sealed;
        this.brand = (brand == null || brand.isBlank()) ? "Standar" : brand.trim();
    }

    @Override
    public String getFoodType() {
        return "PackagedFood";
    }

    @Override
    public String getCategoryLabel() {
        return "Makanan Kemasan";
    }

    @Override
    public boolean isEligible(LocalDateTime now) {
        return sealed && !now.toLocalDate().isAfter(expiryDate);
    }

    @Override
    public String getEligibilityRuleDescription() {
        return "Tanggal kedaluwarsa >= hari ini & kemasan tersegel";
    }

    @Override
    public long getRemainingMinutes(LocalDateTime now) {
        if (!sealed) return 0L;
        LocalDateTime endOfExpiryDay = expiryDate.atTime(LocalTime.of(23, 59));
        return Math.max(0L, Duration.between(now, endOfExpiryDay).toMinutes());
    }

    @Override
    public String getIneligibilityReason(LocalDateTime now) {
        if (!sealed) {
            return "Segel kemasan tidak utuh / rusak";
        }
        return "Melewati tanggal kedaluwarsa (" + expiryDate + ")";
    }

    @Override
    public String getSpecialDetail() {
        return "Merek: " + brand + " • " + (sealed ? "Segel utuh" : "Segel rusak");
    }

    public LocalDate getExpiryDate() { return expiryDate; }
    public boolean isSealed() { return sealed; }
    public String getBrand() { return brand; }
}
