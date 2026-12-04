package foodrescue.model;

import foodrescue.exception.InvalidDataException;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Permintaan bantuan pangan dari Recipient, menjadi elemen dalam PriorityQueue penyaluran.
 */
public class DistributionRequest {
    private final String requestId;
    private final String recipientId;
    private final String recipientName;
    private final RecipientType recipientType;
    private final String preferredFoodType; // ANY, CookedFood, PackagedFood, FreshProduce
    private final int requestedQuantity;
    private int fulfilledQuantity;
    private final int urgencyLevel; // 1 (rendah) - 10 (darurat)
    private final int beneficiaryCount;
    private final double distanceKm;
    private final LocalDateTime requestedAt;
    private RequestStatus status;
    private final String notes;

    public DistributionRequest(String requestId, String recipientId, String recipientName,
                               RecipientType recipientType, String preferredFoodType,
                               int requestedQuantity, int urgencyLevel, int beneficiaryCount,
                               double distanceKm, LocalDateTime requestedAt, String notes) {
        this(requestId, recipientId, recipientName, recipientType, preferredFoodType,
                requestedQuantity, 0, urgencyLevel, beneficiaryCount, distanceKm,
                requestedAt, RequestStatus.OPEN, notes);
    }

    public DistributionRequest(String requestId, String recipientId, String recipientName,
                               RecipientType recipientType, String preferredFoodType,
                               int requestedQuantity, int fulfilledQuantity, int urgencyLevel,
                               int beneficiaryCount, double distanceKm, LocalDateTime requestedAt,
                               RequestStatus status, String notes) {
        if (requestId == null || requestId.isBlank()) throw new InvalidDataException("ID Permintaan wajib diisi");
        if (recipientId == null || recipientId.isBlank()) throw new InvalidDataException("ID Penerima wajib diisi");
        if (requestedQuantity <= 0) throw new InvalidDataException("Jumlah permintaan harus > 0");
        if (urgencyLevel < 1 || urgencyLevel > 10) throw new InvalidDataException("Tingkat urgensi harus antara 1 - 10");
        if (beneficiaryCount <= 0) throw new InvalidDataException("Jumlah jiwa harus > 0");
        if (distanceKm < 0) throw new InvalidDataException("Jarak lokasi tidak boleh negatif");

        this.requestId = requestId.trim();
        this.recipientId = recipientId.trim();
        this.recipientName = (recipientName == null || recipientName.isBlank()) ? "Penerima" : recipientName.trim();
        this.recipientType = recipientType == null ? RecipientType.COMMUNITY : recipientType;
        this.preferredFoodType = (preferredFoodType == null || preferredFoodType.isBlank()) ? "ANY" : preferredFoodType.trim();
        this.requestedQuantity = requestedQuantity;
        this.fulfilledQuantity = Math.max(0, Math.min(fulfilledQuantity, requestedQuantity));
        this.urgencyLevel = urgencyLevel;
        this.beneficiaryCount = beneficiaryCount;
        this.distanceKm = distanceKm;
        this.requestedAt = requestedAt == null ? LocalDateTime.now() : requestedAt;
        this.status = status == null ? RequestStatus.OPEN : status;
        this.notes = notes == null ? "" : notes.trim();
    }

    public int getRemainingNeeded() {
        return Math.max(0, requestedQuantity - fulfilledQuantity);
    }

    public double getWaitingHours(LocalDateTime now) {
        if (now.isBefore(requestedAt)) return 0.0;
        return Duration.between(requestedAt, now).toMinutes() / 60.0;
    }

    public boolean isOpen() {
        return (status == RequestStatus.OPEN || status == RequestStatus.PARTIALLY_FULFILLED)
                && getRemainingNeeded() > 0;
    }

    public void recordFulfillment(int qty) {
        if (qty <= 0) throw new InvalidDataException("Jumlah pemenuhan harus > 0");
        this.fulfilledQuantity = Math.min(requestedQuantity, this.fulfilledQuantity + qty);
        if (this.fulfilledQuantity >= requestedQuantity) {
            this.status = RequestStatus.FULFILLED;
        } else if (this.fulfilledQuantity > 0) {
            this.status = RequestStatus.PARTIALLY_FULFILLED;
        }
    }

    public void cancel() {
        this.status = RequestStatus.CANCELLED;
    }

    public String getRequestId() { return requestId; }
    public String getRecipientId() { return recipientId; }
    public String getRecipientName() { return recipientName; }
    public RecipientType getRecipientType() { return recipientType; }
    public String getPreferredFoodType() { return preferredFoodType; }
    public int getRequestedQuantity() { return requestedQuantity; }
    public int getFulfilledQuantity() { return fulfilledQuantity; }
    public int getUrgencyLevel() { return urgencyLevel; }
    public int getBeneficiaryCount() { return beneficiaryCount; }
    public double getDistanceKm() { return distanceKm; }
    public LocalDateTime getRequestedAt() { return requestedAt; }
    public RequestStatus getStatus() { return status; }
    public String getNotes() { return notes; }
}
