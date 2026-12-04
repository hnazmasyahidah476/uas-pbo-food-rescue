package foodrescue.model;

import foodrescue.exception.InvalidDataException;

import java.time.LocalDateTime;

/**
 * Catatan transaksi penyaluran makanan dari FoodItem ke Recipient dan pengantaran oleh Volunteer.
 */
public class Distribution {
    private final String distributionId;
    private final String requestId;
    private final String recipientId;
    private final String recipientName;
    private final String donationId;
    private final String foodItemId;
    private final String foodItemName;
    private final String foodType;
    private final String donorName;
    private final int quantity;
    private final double totalWeightKg;
    private final double priorityScore;
    private final String strategyUsed;
    private String volunteerId;
    private String volunteerName;
    private DistributionStatus status;
    private final LocalDateTime createdAt;
    private LocalDateTime assignedAt;
    private LocalDateTime deliveredAt;
    private String notes;

    public Distribution(String distributionId, String requestId, String recipientId, String recipientName,
                        String donationId, String foodItemId, String foodItemName, String foodType,
                        String donorName, int quantity, double totalWeightKg, double priorityScore,
                        String strategyUsed, LocalDateTime createdAt, String notes) {
        this(distributionId, requestId, recipientId, recipientName, donationId, foodItemId, foodItemName,
                foodType, donorName, quantity, totalWeightKg, priorityScore, strategyUsed,
                null, null, DistributionStatus.PENDING, createdAt, null, null, notes);
    }

    public Distribution(String distributionId, String requestId, String recipientId, String recipientName,
                        String donationId, String foodItemId, String foodItemName, String foodType,
                        String donorName, int quantity, double totalWeightKg, double priorityScore,
                        String strategyUsed, String volunteerId, String volunteerName,
                        DistributionStatus status, LocalDateTime createdAt, LocalDateTime assignedAt,
                        LocalDateTime deliveredAt, String notes) {
        if (distributionId == null || distributionId.isBlank()) throw new InvalidDataException("ID Distribusi wajib diisi");
        if (quantity <= 0) throw new InvalidDataException("Jumlah penyaluran harus > 0");
        this.distributionId = distributionId.trim();
        this.requestId = requestId;
        this.recipientId = recipientId;
        this.recipientName = recipientName;
        this.donationId = donationId;
        this.foodItemId = foodItemId;
        this.foodItemName = foodItemName;
        this.foodType = foodType;
        this.donorName = donorName;
        this.quantity = quantity;
        this.totalWeightKg = totalWeightKg;
        this.priorityScore = priorityScore;
        this.strategyUsed = strategyUsed;
        this.volunteerId = volunteerId;
        this.volunteerName = volunteerName;
        this.status = status == null ? DistributionStatus.PENDING : status;
        this.createdAt = createdAt == null ? LocalDateTime.now() : createdAt;
        this.assignedAt = assignedAt;
        this.deliveredAt = deliveredAt;
        this.notes = notes == null ? "" : notes;
    }

    public void assignVolunteer(Volunteer volunteer, LocalDateTime now) {
        if (volunteer == null) throw new InvalidDataException("Relawan wajib dipilih");
        if (this.status == DistributionStatus.DELIVERED || this.status == DistributionStatus.CANCELLED) {
            throw new InvalidDataException("Distribusi sudah selesai/dibatalkan");
        }
        this.volunteerId = volunteer.getUserId();
        this.volunteerName = volunteer.getName();
        this.status = DistributionStatus.ASSIGNED;
        this.assignedAt = now;
    }

    public void updateStatus(DistributionStatus nextStatus, LocalDateTime now) {
        if (nextStatus == null) throw new InvalidDataException("Status distribusi tidak boleh kosong");
        if (this.status == DistributionStatus.DELIVERED) {
            throw new InvalidDataException("Distribusi sudah berstatus DELIVERED");
        }
        this.status = nextStatus;
        if (nextStatus == DistributionStatus.DELIVERED) {
            this.deliveredAt = now;
        }
    }

    public String getDistributionId() { return distributionId; }
    public String getRequestId() { return requestId; }
    public String getRecipientId() { return recipientId; }
    public String getRecipientName() { return recipientName; }
    public String getDonationId() { return donationId; }
    public String getFoodItemId() { return foodItemId; }
    public String getFoodItemName() { return foodItemName; }
    public String getFoodType() { return foodType; }
    public String getDonorName() { return donorName; }
    public int getQuantity() { return quantity; }
    public double getTotalWeightKg() { return totalWeightKg; }
    public double getPriorityScore() { return priorityScore; }
    public String getStrategyUsed() { return strategyUsed; }
    public String getVolunteerId() { return volunteerId; }
    public String getVolunteerName() { return volunteerName; }
    public DistributionStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getAssignedAt() { return assignedAt; }
    public LocalDateTime getDeliveredAt() { return deliveredAt; }
    public String getNotes() { return notes; }
}
