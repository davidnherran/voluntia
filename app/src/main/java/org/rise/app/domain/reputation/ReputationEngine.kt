package org.rise.app.domain.reputation

import org.rise.app.domain.model.VerificationStatus
import kotlin.math.roundToInt

/** Raw signals that feed the reputation score. */
data class ReputationSignals(
    val missionsAccepted: Int,
    val missionsCompleted: Int,
    val cancellations: Int,
    val avgResponseMinutes: Int,
    val avgRating: Float,
    val verification: VerificationStatus,
)

data class ReputationResult(
    val score: Int,            // 0..100
    val tierLabel: String,     // human "confiabilidad" band, not a bare star count
    val completionRate: Float,
)

/**
 * Reputation communicates *reliability*, not a single star. It blends completion rate,
 * cancellations, responsiveness, ratings and professional verification into a 0..100 score
 * and a human-readable trust band.
 */
object ReputationEngine {

    fun evaluate(s: ReputationSignals): ReputationResult {
        val completion = if (s.missionsAccepted == 0) 1f
        else (s.missionsCompleted.toFloat() / s.missionsAccepted).coerceIn(0f, 1f)

        // Weighted components (each 0..1), then scaled to 100.
        val completionComp = completion                                   // 35%
        val cancelComp = (1f - cancelPenalty(s.cancellations, s.missionsAccepted)) // 20%
        val responseComp = responsiveness(s.avgResponseMinutes)           // 15%
        val ratingComp = (s.avgRating / 5f).coerceIn(0f, 1f)              // 20%
        val verifiedComp = if (s.verification == VerificationStatus.VERIFIED) 1f else 0f // 10%

        val score = (
            completionComp * 35 +
                cancelComp * 20 +
                responseComp * 15 +
                ratingComp * 20 +
                verifiedComp * 10
            ).roundToInt().coerceIn(0, 100)

        return ReputationResult(score, tierFor(score), completion)
    }

    private fun cancelPenalty(cancellations: Int, accepted: Int): Float {
        if (accepted == 0) return 0f
        return (cancellations.toFloat() / accepted).coerceIn(0f, 1f)
    }

    private fun responsiveness(minutes: Int): Float = when {
        minutes <= 15 -> 1f
        minutes <= 60 -> 0.8f
        minutes <= 240 -> 0.5f
        minutes <= 1440 -> 0.3f
        else -> 0.1f
    }

    fun tierFor(score: Int): String = when {
        score >= 85 -> "Muy confiable"
        score >= 65 -> "Confiable"
        score >= 40 -> "En construcción"
        else -> "Nuevo"
    }
}
