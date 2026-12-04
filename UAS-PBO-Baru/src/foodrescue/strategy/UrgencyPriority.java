package foodrescue.strategy;

import foodrescue.model.DistributionRequest;

import java.time.LocalDateTime;

/**
 * Strategi prioritas berbasis tingkat urgensi murni (darurat diutamakan),
 * dengan tie-breaker lama menunggu, jumlah jiwa, dan kedekatan jarak.
 */
public class UrgencyPriority implements PriorityStrategy {

    @Override
    public String getCode() {
        return "URGENCY";
    }

    @Override
    public String getName() {
        return "UrgencyPriority";
    }

    @Override
    public String getFormulaDescription() {
        return "Urgensi tertinggi diutamakan (Skala 1-10 × 10), tie-breaker waktu tunggu & jarak";
    }

    @Override
    public double calculateScore(DistributionRequest request, LocalDateTime now) {
        return explainScore(request, now).totalScore();
    }

    @Override
    public ScoreBreakdown explainScore(DistributionRequest request, LocalDateTime now) {
        double urgency = clamp(request.getUrgencyLevel() * 10.0, 0.0, 100.0);
        double waiting = clamp(request.getWaitingHours(now) * 4.0, 0.0, 100.0);
        double people = clamp(request.getBeneficiaryCount(), 0.0, 100.0);
        double proximity = clamp(100.0 - (request.getDistanceKm() * 5.0), 0.0, 100.0);

        // Urgensi mendominasi penuh; faktor lain hanya sebagai tie-breaker kecil
        double total = round2(urgency + 0.05 * waiting + 0.02 * people + 0.01 * proximity);
        return new ScoreBreakdown(
                total,
                round2(urgency),
                round2(people),
                round2(waiting),
                round2(proximity)
        );
    }

    private static double clamp(double val, double min, double max) {
        return Math.max(min, Math.min(max, val));
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
