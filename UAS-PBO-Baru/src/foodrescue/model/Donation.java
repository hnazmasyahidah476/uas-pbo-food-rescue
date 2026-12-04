package foodrescue.model;

import foodrescue.exception.InvalidDataException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * COMPOSITION: Donation memiliki/membungkus banyak FoodItem dalam ArrayList.
 */
public class Donation {
    private final String donationId;
    private final String donorId;
    private final String donorName;
    private final DonorType donorType;
    private final LocalDateTime createdAt;
    private final String notes;
    private final ArrayList<FoodItem> items = new ArrayList<>();

    public Donation(String donationId, String donorId, String donorName, DonorType donorType,
                    LocalDateTime createdAt, String notes) {
        if (donationId == null || donationId.isBlank()) throw new InvalidDataException("ID Donasi wajib diisi");
        if (donorId == null || donorId.isBlank()) throw new InvalidDataException("ID Donor wajib diisi");
        this.donationId = donationId.trim();
        this.donorId = donorId.trim();
        this.donorName = (donorName == null || donorName.isBlank()) ? "Donor" : donorName.trim();
        this.donorType = donorType == null ? DonorType.RESTAURANT : donorType;
        this.createdAt = createdAt == null ? LocalDateTime.now() : createdAt;
        this.notes = notes == null ? "" : notes.trim();
    }

    public void addItem(FoodItem item) {
        if (item == null) throw new InvalidDataException("FoodItem tidak boleh null");
        items.add(item);
    }

    public List<FoodItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public List<FoodItem> getEligibleItems(LocalDateTime now) {
        List<FoodItem> result = new ArrayList<>();
        for (FoodItem item : items) {
            if (item.isDistributable(now)) {
                result.add(item);
            }
        }
        return result;
    }

    public int getTotalInitialPortions() {
        int total = 0;
        for (FoodItem item : items) total += item.getInitialQuantity();
        return total;
    }

    public int getTotalRemainingPortions() {
        int total = 0;
        for (FoodItem item : items) total += item.getRemainingQuantity();
        return total;
    }

    public String getDonationId() { return donationId; }
    public String getDonorId() { return donorId; }
    public String getDonorName() { return donorName; }
    public DonorType getDonorType() { return donorType; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public String getNotes() { return notes; }
}
