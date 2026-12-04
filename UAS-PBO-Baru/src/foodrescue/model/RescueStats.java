package foodrescue.model;

/**
 * Ringkasan statistik makanan terselamatkan dan kinerja distribusi.
 */
public record RescueStats(
        int totalDonations,
        int totalFoodItems,
        int eligibleItemsCount,
        int ineligibleItemsCount,
        int rejectedSubmissionsCount,
        int availablePortions,
        int rescuedPortions,
        double rescuedWeightKg,
        int openRequestsCount,
        int fulfilledRequestsCount,
        int totalDistributions,
        int pendingDistributions,
        int inProgressDistributions,
        int deliveredDistributions,
        int uniqueRecipientsHelped,
        int availableVolunteers,
        long lastMatchingDurationMs
) {
}
