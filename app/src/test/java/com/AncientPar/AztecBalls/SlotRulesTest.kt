package com.AncientPar.AztecBalls

import org.junit.Assert.*
import org.junit.Test

class SlotRulesTest {
    private val miss = listOf(1,2,3,4,5)
    private fun board(first: List<Int>, second: List<Int> = miss) = first + second + miss + miss

    @Test fun lineLengthsAndWildPrefixes() {
        for ((line, factor) in listOf(listOf(1,1,1,2,2) to 2, listOf(8,8,2,2,1) to 5,
            listOf(8,8,8,8,8) to 20, listOf(3,8,3,3,3) to 20, listOf(8,8,8,9,9) to 2,
            listOf(9,9,9,9,9) to 0, listOf(2,1,1,1,1) to 0, listOf(8,9,8,8,8) to 0)) {
            assertEquals(line.toString(),factor*50L, Slots.evaluate(board(line)).coins(50))
        }
    }

    @Test fun jackpotsReplaceOrdinaryWinAndOtherLinesAdd() {
        for (prize in Slots.jackpots) {
            val result = Slots.evaluate(board(List(5){prize.symbol},listOf(2,2,2,3,1)))
            assertEquals((prize.multiplier+2)*50L,result.coins(50))
            assertEquals(listOf(5,3),result.lines.map { it.count })
        }
    }

    @Test fun freeTurnsLockBetAndCanAwardMore() {
        val trigger = board(listOf(9,2,9,3,9))
        val start = SlotState(balance=50)
        val paid = start.play(trigger)!!
        assertEquals(0L,paid.balance)
        assertEquals(5,paid.bonusTurns)
        assertEquals(50,paid.changeBet(1).bet)
        val again = paid.play(trigger)!!
        assertEquals(9,again.bonusTurns)
        var current = again
        repeat(9) { current = current.play(board(miss))!! }
        assertEquals(0,current.bonusTurns)
        assertNull(current.play(board(miss)))
    }

    @Test fun dailyCycleAndMissedDay() {
        var s = SlotState()
        for(day in 0L..6L) {
            val before = s.balance
            s = s.claim(100+day)!!
            assertEquals(before+Slots.daily[day.toInt()],s.balance)
            assertNull(s.claim(100+day))
            assertNull(s.claim(99+day))
        }
        assertEquals(1,s.rewardDay(107))
        assertEquals(1,s.claim(110)!!.claimedDay)
    }
}

