package com.AncientPar.AztecBalls

import java.util.TimeZone
import kotlin.random.Random

data class LineWin(val row: Int, val count: Int, val multiplier: Int)
data class TurnResult(val lines: List<LineWin>, val scatters: Int) {
    fun coins(bet: Int): Long = lines.sumOf { it.multiplier.toLong() * bet }
    val bonusTurns get() = if (scatters >= 3) 5 else 0
}

object Slots {
    const val ROWS = 4
    const val COLS = 5
    const val WILD = 8
    const val SCATTER = 9
    val bets = listOf(10, 25, 50, 100, 250, 500)
    val daily = listOf(100, 150, 200, 250, 300, 400, 500)
    val pay = mapOf(3 to 2, 4 to 5, 5 to 20)
    data class Jackpot(val name: String, val symbol: Int, val multiplier: Int)
    val jackpots = listOf(Jackpot("Grand", 3, 1000), Jackpot("Major", 6, 200),
        Jackpot("Minor", 5, 50), Jackpot("Mini", 7, 20))
    private val weights = listOf(19, 17, 8, 15, 12, 10, 12, 4, 3)
    private val weightTotal = weights.sum()
    val openingBoard = listOf(5, 3, 9, 1, 4, 1, 6, 7, 2, 8, 2, 9, 4, 6, 3, 7, 5, 1, 8, 2)

    fun roll(random: Random = Random.Default): List<Int> = List(ROWS * COLS) {
        var ticket = random.nextInt(weightTotal)
        weights.indexOfFirst { weight ->
            ticket -= weight
            ticket < 0
        } + 1
    }

    fun evaluate(board: List<Int>): TurnResult {
        require(board.size == ROWS * COLS && board.all { it in 1..9 })
        val lines = board.chunked(COLS).mapIndexedNotNull { row, symbols ->
            val symbol = symbols.firstOrNull { it != WILD } ?: WILD
            val length = symbols.takeWhile { it == WILD || (symbol != SCATTER && it == symbol) }.size
            val normal = pay[length] ?: return@mapIndexedNotNull null
            val jackpot = if (length == COLS && WILD !in symbols) jackpots.find { it.symbol == symbol } else null
            LineWin(row, length, jackpot?.multiplier ?: normal)
        }
        return TurnResult(lines, board.count { it == SCATTER })
    }

    fun localDay(time: Long = System.currentTimeMillis(), zone: TimeZone = TimeZone.getDefault()): Long =
        Math.floorDiv(time + zone.getOffset(time), 86_400_000L)
}

data class SlotState(
    val balance: Long = 10_000,
    val bet: Int = 50,
    val board: List<Int> = Slots.openingBoard,
    val lastBet: Int = 50,
    val played: Boolean = false,
    val bonusTurns: Int = 0,
    val lastClaim: Long = -1,
    val claimedDay: Int = 0
) {
    val result: TurnResult by lazy { Slots.evaluate(board) }
    fun play(symbols: List<Int>): SlotState? {
        if (bonusTurns == 0 && balance < bet) return null
        val outcome = Slots.evaluate(symbols)
        return copy(balance = balance - (if (bonusTurns > 0) 0 else bet) + outcome.coins(bet),
            board = symbols, lastBet = bet, played = true,
            bonusTurns = (bonusTurns - 1).coerceAtLeast(0) + outcome.bonusTurns)
    }

    fun changeBet(direction: Int): SlotState {
        if (bonusTurns > 0) return this
        val index = (Slots.bets.indexOf(bet) + direction).coerceIn(Slots.bets.indices)
        return copy(bet = Slots.bets[index])
    }

    fun rewardDay(today: Long): Int = when {
        today <= lastClaim -> claimedDay
        today == lastClaim + 1 && claimedDay < 7 -> claimedDay + 1
        else -> 1
    }

    fun claim(today: Long): SlotState? {
        if (today <= lastClaim) return null
        val day = rewardDay(today)
        return copy(balance = balance + Slots.daily[day - 1], lastClaim = today, claimedDay = day)
    }
}

