package com.AncientPar.AztecBalls

import android.content.Context

class SlotStore(context: Context) {
    private val prefs = context.getSharedPreferences("aztec_slots_v1", Context.MODE_PRIVATE)

    fun read(): SlotState {
        val board = prefs.getString("board", null)?.split(",")?.mapNotNull { it.toIntOrNull() }
        return SlotState(balance = prefs.getLong("balance", 10_000),
            bet = prefs.getInt("bet", 50),
            board = board?.takeIf { it.size == 20 && it.all { symbol -> symbol in 1..9 } } ?: Slots.openingBoard,
            lastBet = prefs.getInt("lastBet", 50), played = prefs.getBoolean("played", false),
            bonusTurns = prefs.getInt("bonusTurns", 0), lastClaim = prefs.getLong("lastClaim", -1),
            claimedDay = prefs.getInt("claimedDay", 0))
    }

    fun write(state: SlotState): Boolean = prefs.edit().putLong("balance", state.balance)
        .putInt("bet", state.bet).putInt("lastBet", state.lastBet)
        .putString("board", state.board.joinToString(",")).putBoolean("played", state.played)
        .putInt("bonusTurns", state.bonusTurns).putLong("lastClaim", state.lastClaim)
        .putInt("claimedDay", state.claimedDay).commit()

    fun enabled(name: String) = prefs.getBoolean(name, true)
    fun setEnabled(name: String, enabled: Boolean) = prefs.edit().putBoolean(name, enabled).apply()
}

