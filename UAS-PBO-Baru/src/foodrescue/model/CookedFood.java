package foodrescue.model;

import foodrescue.exception.InvalidDataException;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * POLYMORPHISM: Makanan matang layak maksimal 4 jam setelah dibuat.
 */
public class CookedFood extends FoodItem {
    public static final int MAX_ELIGIBLE_HOURS = 4;

    private final LocalDateTime cookedAt;
    private final boolean keptWarm;

    public CookedFood(String itemId, String donationId, String donorId, String donorName,
                      String name, int quantity, String unit, double weightKgPerUnit,
                      LocalDateTime cookedAt, boolean keptWarm, LocalDateTime createdAt) {
        this(itemId, donationId, donorId, donorName, name, quantity, quantity, unit, weightKgPerUnit,
                cookedAt, keptWarm, createdAt);
    }

    public CookedFood(String itemId, String donationId, String donorId, String donorName,
                      String name, int initialQuantity, int remainingQuantity,
                      String unit, double weightKgPerUnit,
                      LocalDateTime cookedAt, boolean keptWarm, LocalDateTime createdAt) {
        super(itemId, donationId, donorId, donorName, name, initialQuantity, remainingQuantity, unit, weightKgPerUnit, createdAt);
        if (cookedAt == null) throw new InvalidDataException("Waktu masak (cookedAt) wajib diisi");
        this.cookedAt = cookedAt;
        this.keptWarm = keptWarm;
    }

    @Override
    public String getFoodType() {
        return "CookedFood";
    }

    @Override
    public String getCategoryLabel() {
        return "Makanan Matang";
    }

    @Override
    public boolean isEligible(LocalDateTime now) {
        if (now.isBefore(cookedAt)) {
            return false;
        }
        long elapsedMinutes = Duration.between(cookedAt, now).toMinutes();
        return elapsedMinutes <= MAX_ELIGIBLE_HOURS * 60L;
    }

    @Override
    public String getEligibilityRuleDescription() {
        return "Maksimal " + MAX_ELIGIBLE_HOURS + " jam setelah dimasak";
    }

    @Override
    public long getRemainingMinutes(LocalDateTime now) {
        LocalDateTime deadline = cookedAt.plusHours(MAX_ELIGIBLE_HOURS);
        return Math.max(0L, Duration.between(now, deadline).toMinutes());
    }

    @Override
    public String getIneligibilityReason(LocalDateTime now) {
        if (now.isBefore(cookedAt)) {
            return "Waktu masak berada di masa depan";
        }
        long hours = Duration.between(cookedAt, now).toHours();
        long mins = Duration.between(cookedAt, now).toMinutes() % 60;
        return String.format("Sudah melewati batas 4 jam makanan matang (%d jam %d menit sejak dimasak)", hours, mins);
    }

    @Override
    public String getSpecialDetail() {
        return keptWarm ? "Disimpan hangat (food warmer)" : "Suhu ruang sajian";
    }

    public LocalDateTime getCookedAt() { return cookedAt; }
    public boolean isKeptWarm() { return keptWarm; }
}
