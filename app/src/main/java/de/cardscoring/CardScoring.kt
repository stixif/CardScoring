package de.cardscoring

internal sealed interface CardRoundResult {
    data class Success(val winner: Int, val points: Int) : CardRoundResult
    data class Error(val reason: CardRoundError) : CardRoundResult
}

internal enum class CardRoundError {
    INVALID_INPUT, NO_ACTIVE_PLAYER, KNOCKOUT_BELOW_THRESHOLD, ACTIVE_ABOVE_THRESHOLD,
    MISSING_COUNTS, NO_MERCY_WINNER, UNIQUE_LOWEST_HAND, MISSING_OPPONENT_POINTS,
    INVALID_MAU_COUNTS, MAU_EMPTY_HAND, MAU_UNIQUE_LOWEST
}

internal fun scoreCardRound(
    counts: List<Int?>,
    handPoints: List<Int?>,
    knockouts: Set<Int>,
    noMercy: Boolean,
    fewestCards: Boolean
): CardRoundResult {
    if (counts.size < 2 || handPoints.size != counts.size || knockouts.any { it !in counts.indices } ||
        (!noMercy && knockouts.isNotEmpty()) || counts.any { it != null && it < 0 } ||
        handPoints.any { it != null && it < 0 }
    ) return CardRoundResult.Error(CardRoundError.INVALID_INPUT)

    val active = counts.indices.filterNot { it in knockouts }
    if (active.isEmpty()) return CardRoundResult.Error(CardRoundError.NO_ACTIVE_PLAYER)
    if (knockouts.any { (counts[it] ?: 0) < 25 }) {
        return CardRoundResult.Error(CardRoundError.KNOCKOUT_BELOW_THRESHOLD)
    }
    if (noMercy && active.any { (counts[it] ?: 0) >= 25 }) {
        return CardRoundResult.Error(CardRoundError.ACTIVE_ABOVE_THRESHOLD)
    }
    val lastSurvivor = noMercy && active.size == 1
    if (!lastSurvivor && active.any { counts[it] == null }) {
        return CardRoundResult.Error(CardRoundError.MISSING_COUNTS)
    }
    val minimum = active.mapNotNull { counts[it] }.minOrNull()
    val candidates = when {
        lastSurvivor -> active
        fewestCards -> active.filter { counts[it] == minimum }
        else -> active.filter { counts[it] == 0 }
    }
    if (candidates.size != 1) {
        return CardRoundResult.Error(
            if (noMercy && !fewestCards) CardRoundError.NO_MERCY_WINNER
            else CardRoundError.UNIQUE_LOWEST_HAND
        )
    }
    val winner = candidates.single()
    val opponents = active.filter { it != winner }
    if (opponents.any { handPoints[it] == null }) {
        return CardRoundResult.Error(CardRoundError.MISSING_OPPONENT_POINTS)
    }
    return CardRoundResult.Success(winner, opponents.sumOf { handPoints[it]!! } + knockouts.size * 250)
}

internal fun validRoundPenaltyPoints(points: List<Int?>): Boolean =
    points.size >= 2 && points.all { it != null && it >= 0 } && points.count { it == 0 } == 1

internal fun validPhaseTenRound(points: List<Int?>, achieved: List<Boolean>): Boolean =
    points.size == achieved.size && validRoundPenaltyPoints(points) && achieved[points.indexOf(0)]

internal fun phaseTenWinners(phases: List<Int>, scores: List<Int>): List<Int> {
    require(phases.size == scores.size && phases.isNotEmpty())
    val finalists = phases.indices.filter { phases[it] == 10 }
    val bestScore = finalists.minOfOrNull { scores[it] }
    return finalists.filter { scores[it] == bestScore }
}

internal fun scoreMauMauRound(counts: List<Int?>, officialExtreme: Boolean): CardRoundResult {
    if (counts.size < 2 || counts.any { it == null || it < 0 }) {
        return CardRoundResult.Error(CardRoundError.INVALID_MAU_COUNTS)
    }
    val minimum = counts.filterNotNull().minOrNull()
    val winners = counts.indices.filter { counts[it] == if (officialExtreme) 0 else minimum }
    if (winners.size != 1) {
        return CardRoundResult.Error(
            if (officialExtreme) CardRoundError.MAU_EMPTY_HAND
            else CardRoundError.MAU_UNIQUE_LOWEST
        )
    }
    return CardRoundResult.Success(winners.single(), 1)
}

internal fun winningScore(scores: List<Int>, lowerWins: Boolean): Int =
    if (lowerWins) scores.min() else scores.max()
