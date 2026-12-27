package de.cardscoring

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CardScoringTest {
    @Test
    fun noMercyScoresKnockoutsOnlyInTheirOwnHand() {
        val first = scoreCardRound(listOf(0, 25, 3), listOf(null, null, 35), setOf(1), true, false)
        val next = scoreCardRound(listOf(2, 0, 1), listOf(10, null, 5), emptySet(), true, false)
        assertEquals(CardRoundResult.Success(0, 285), first)
        assertEquals(CardRoundResult.Success(1, 15), next)
    }

    @Test
    fun noMercyLastSurvivorWinsHandNotAnAutomaticOverallVictory() {
        assertEquals(
            CardRoundResult.Success(2, 500),
            scoreCardRound(listOf(25, 30, null), listOf(null, null, null), setOf(0, 1), true, false)
        )
    }

    @Test
    fun noMercyRequiresCorrectKnockoutThreshold() {
        assertEquals(CardRoundResult.Error(CardRoundError.KNOCKOUT_BELOW_THRESHOLD), scoreCardRound(listOf(0, 24), listOf(null, null), setOf(1), true, false))
        assertEquals(CardRoundResult.Error(CardRoundError.ACTIVE_ABOVE_THRESHOLD), scoreCardRound(listOf(0, 25), listOf(null, 20), emptySet(), true, false))
        assertTrue(scoreCardRound(listOf(25, 25), listOf(null, null), setOf(0, 1), true, false) is CardRoundResult.Error)
    }

    @Test
    fun fewestCardsRequiresUniqueWinnerAndOpponentPoints() {
        assertTrue(scoreCardRound(listOf(2, 2, 3), listOf(null, 10, 5), emptySet(), false, true) is CardRoundResult.Error)
        assertTrue(scoreCardRound(listOf(1, 2), listOf(null, null), emptySet(), false, true) is CardRoundResult.Error)
        assertEquals(CardRoundResult.Success(0, 12), scoreCardRound(listOf(1, 2), listOf(null, 12), emptySet(), false, true))
    }

    @Test
    fun standardUnoRequiresOneEmptyHandAndScoresOpponentsCards() {
        assertEquals(CardRoundResult.Success(0, 42), scoreCardRound(listOf(0, 3, 1), listOf(null, 20, 22), emptySet(), false, false))
        assertTrue(scoreCardRound(listOf(1, 3), listOf(null, 20), emptySet(), false, false) is CardRoundResult.Error)
        assertTrue(scoreCardRound(listOf(0, null), listOf(null, 20), emptySet(), false, false) is CardRoundResult.Error)
    }

    @Test
    fun mauMauExtremeRequiresOneEmptyHandForAChip() {
        assertEquals(CardRoundResult.Success(0, 1), scoreMauMauRound(listOf(0, 3, 5), true))
        assertTrue(scoreMauMauRound(listOf(1, 3, 5), true) is CardRoundResult.Error)
        assertTrue(scoreMauMauRound(listOf(0, 0, 5), true) is CardRoundResult.Error)
        assertTrue(scoreMauMauRound(listOf(0, null), true) is CardRoundResult.Error)
    }

    @Test
    fun mauMauHouseRuleStillAcceptsUniqueLowestNonzeroHand() {
        assertEquals(CardRoundResult.Success(0, 1), scoreMauMauRound(listOf(1, 3), false))
        assertTrue(scoreMauMauRound(listOf(1, 1), false) is CardRoundResult.Error)
    }

    @Test
    fun elferRequiresOneEmptyHandAndLowestPenaltyWinsIncludingTies() {
        assertTrue(validRoundPenaltyPoints(listOf(0, 12, 12)))
        assertFalse(validRoundPenaltyPoints(listOf(0, 0, 12)))
        assertFalse(validRoundPenaltyPoints(listOf(0, null, 12)))
        assertFalse(validRoundPenaltyPoints(listOf(0, -1)))
        val scores = listOf(12, 12, 20)
        val winning = winningScore(scores, true)
        assertEquals(listOf(0, 1), scores.indices.filter { scores[it] == winning })
    }

    @Test
    fun phaseTenOnlyComparesPlayersWhoCompletedTheTenthPhase() {
        assertEquals(emptyList<Int>(), phaseTenWinners(listOf(9, 8), listOf(20, 10)))
        assertEquals(listOf(0), phaseTenWinners(listOf(10, 9), listOf(50, 0)))
        assertEquals(listOf(1), phaseTenWinners(listOf(10, 10, 9), listOf(50, 30, 0)))
        assertEquals(listOf(0, 1), phaseTenWinners(listOf(10, 10), listOf(30, 30)))
    }

    @Test
    fun phaseTenRequiresRoundWinnerToHaveLaidTheirPhase() {
        assertTrue(validPhaseTenRound(listOf(0, 15), listOf(true, false)))
        assertFalse(validPhaseTenRound(listOf(0, 15), listOf(false, true)))
        assertFalse(validPhaseTenRound(listOf(0, 15), listOf(true)))
        assertFalse(validPhaseTenRound(listOf(0, null), listOf(true, false)))
    }
}
