package foodrescue.model;

import java.time.LocalDateTime;

/**
 * Catatan audit makanan yang otomatis ditolak karena gagal validasi isEligible() (ExpiredFoodException).
 */
public record RejectedFoodRecord(
        String recordId,
        String itemName,
        String foodType,
        String donorName,
        int quantity,
        String reason,
        LocalDateTime rejectedAt
) {
}
