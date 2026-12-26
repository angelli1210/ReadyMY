package com.swe401.readymy.domain

/**
 * A round of flash cards. Cards are numbered from 0 to [size] - 1. The student marks each card as known or
 * still learning, and can then repeat a round with only the still-learning cards.
 */
class CardDeck(val size: Int) {
    private val knownSet = mutableSetOf<Int>()
    private val stillLearningSet = mutableSetOf<Int>()

    var round: List<Int> = (0 until size).toList()
        private set
    var roundPos: Int = 0
        private set

    val known: Set<Int> get() = knownSet
    val stillLearning: Set<Int> get() = stillLearningSet
    val isRoundComplete: Boolean get() = roundPos >= round.size
    val card: Int? get() = round.getOrNull(roundPos)

    fun previous() {
        if (isRoundComplete) return
        if (roundPos > 0) roundPos--
    }

    fun mark(known: Boolean) {
        val c = card ?: return
        if (known) {
            knownSet.add(c); stillLearningSet.remove(c)
        } else {
            stillLearningSet.add(c); knownSet.remove(c)
        }
        roundPos++
    }

    fun restartWithStillLearning(): Boolean {
        if (stillLearningSet.isEmpty()) return false
        round = stillLearningSet.sorted()
        roundPos = 0
        return true
    }
}
