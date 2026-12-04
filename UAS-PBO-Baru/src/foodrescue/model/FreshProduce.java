package foodrescue.model;

import foodrescue.exception.InvalidDataException;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * POLYMORPHISM: Produk segar layak maksimal 24 jam setelah panen/penerimaan.
 */
public class FreshProduce extends FoodItem {
    public static final int MAX_ELIGIBLE_HOURS = 24;

    private final LocalDateTime harvestedAt;
    private final boolean refrigerated;

    public FreshProduce(String itemId, String donationId, String donorId, String donorName,
                        String name, int quantity, String unit, double weightKgPerUnit,
                        LocalDateTime harvestedAt, boolean refrigerated, LocalDateTime createdAt) {
        this(itemId, donationId, donorId, donorName, name, quantity, quantity, unit, weightKgPerUnit,
                harvestedAt, refrigerated, createdAt);
    }

    public FreshProduce(String itemId, String donationId, String donorId, String donorName,
                        String name, int initialQuantity, int remainingQuantity,
                        String unit, double weightKgPerUnit,
                        LocalDateTime harvestedAt, boolean refrigerated, LocalDateTime createdAt) {
        super(itemId, donationId, donorId, donorName, name, initialQuantity, remainingQuantity, unit, weightKgPerUnit, createdAt);
        if (harvestedAt == null) throw new InvalidDataException("Waktu panen/terima (harvestedAt) wajib diisi");
        this.harvestedAt = harvestedAt;
        this.refrigerated = refrigerated;
    }

    @Override
    public String getFoodType() {
        return "FreshProduce";
    }

    @Override
    public String getCategoryLabel() {
        return "Produk Segar";
    }

    @Override
    public boolean isEligible(LocalDateTime now) {
        if (now.isBefore(harvestedAt)) {
            return false;
        }
        long elapsedMinutes = Duration.between(harvestedAt, now).toMinutes();
        return elapsedMinutes <= MAX_ELIGIBLE_HOURS * 60L;
    }

    @Override
    public String getEligibilityRuleDescription() {
        return "Maksimal " + MAX_ELIGIBLE_HOURS + " jam sejak panen/diterima";
    }

    @Override
    public long getRemainingMinutes(LocalDateTime now) {
        LocalDateTime deadline = harvestedAt.plusHours(MAX_ELIGIBLE_HOURS);
        return Math.max(0L, Duration.between(now, deadline).toMinutes());
    }

    @Override
    public String getIneligibilityReason(LocalDateTime now) {
        if (now.isBefore(harvestedAt)) {
            return "Waktu panen berada di masa depan";
        }
        long hours = Duration.between(harvestedAt, now).toHours();
        return "Sudah melewati batas 24 jam produk segar (" + hours + " jam sejak panen)";
    }

    @Override
    public String getSpecialDetail() {
        return refrigerated ? "Penyimpanan sejuk (chiller)" : "Suhu ruang segar";
    }

    public LocalDateTime getHarvestedAt() { return harvestedAt; }
    public boolean isRefrigerated() { return refrigerated; }
}
