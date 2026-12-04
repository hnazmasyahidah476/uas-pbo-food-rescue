package foodrescue.strategy;

import foodrescue.model.DistributionRequest;

import java.time.LocalDateTime;

/**
 * STRATEGY PATTERN & POLYMORPHISM:
 * Antarmuka penentuan skor prioritas penyaluran permintaan bantuan pangan.
 */
public interface PriorityStrategy {

    record ScoreBreakdown(
            double totalScore,
            double urgencyScore,
            double beneficiaryScore,
            double waitingScore,
            double proximityScore
    ) { }

    String getCode();

    String getName();

    String getFormulaDescription();

    double calculateScore(DistributionRequest request, LocalDateTime now);

    ScoreBreakdown explainScore(DistributionRequest request, LocalDateTime now);
}
