package foodrescue.strategy;

import foodrescue.model.DistributionRequest;

import java.time.LocalDateTime;

/**
 * Strategi prioritas berbobot:
 * skor = 0.4 * urgensi + 0.3 * jumlah jiwa + 0.2 * lama menunggu + 0.1 * kedekatan jarak
 * Setiap komponen dinormalisasi ke skala 0 - 100 agar bobot seimbang dan transparan.
 */
public class WeightedPriority implements PriorityStrategy {

    @Override
    public String getCode() {
        return "WEIGHTED";
    }

    @Override
    public String getName() {
        return "WeightedPriority";
    }

    @Override
    public String getFormulaDescription() {
        return "0.4 × urgensi + 0.3 × jumlah jiwa + 0.2 × lama menunggu + 0.1 × kedekatan jarak";
    }

    @Override
    public double calculateScore(DistributionRequest request, LocalDateTime now) {
        return explainScore(request, now).totalScore();
    }

    @Override
    public ScoreBreakdown explainScore(DistributionRequest request, LocalDateTime now) {
        // Urgensi (1..10) -> skala 0..100
        double urgency = clamp(request.getUrgencyLevel() * 10.0, 0.0, 100.0);
        // Jumlah jiwa -> skala 0..100 (100+ jiwa = 100)
        double people = clamp(request.getBeneficiaryCount(), 0.0, 100.0);
        // Lama menunggu (jam) -> 25 jam = 100
        double waiting = clamp(request.getWaitingHours(now) * 4.0, 0.0, 100.0);
        // Kedekatan jarak (0 km = 100, 20 km+ = 0)
        double proximity = clamp(100.0 - (request.getDistanceKm() * 5.0), 0.0, 100.0);

        double total = round2(0.4 * urgency + 0.3 * people + 0.2 * waiting + 0.1 * proximity);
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
