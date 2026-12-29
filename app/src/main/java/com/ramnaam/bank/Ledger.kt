package com.ramnaam.bank

import android.content.Context
import java.time.LocalDate

/** Stores the number of names deposited on each day, on this phone only. */
class Ledger(context: Context) {
    private val days = context.getSharedPreferences("days", Context.MODE_PRIVATE)
    private val settings = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var name: String
        get() = settings.getString("name", "") ?: ""
        set(value) = settings.edit().putString("name", value).apply()

    var dailyGoal: Int
        get() = settings.getInt("goal", 108)
        set(value) = settings.edit().putInt("goal", value).apply()

    fun entries(): Map<LocalDate, Int> =
        days.all.entries.associate { LocalDate.parse(it.key) to (it.value as Int) }

    fun deposit(count: Int = 1) {
        val key = LocalDate.now().toString()
        days.edit().putInt(key, days.getInt(key, 0) + count).apply()
    }

    /** Takes back one of today's deposits. */
    fun undo() {
        val key = LocalDate.now().toString()
        val count = days.getInt(key, 0)
        if (count > 1) days.edit().putInt(key, count - 1).apply()
        else days.edit().remove(key).apply()
    }
}

/** Consecutive days with at least one deposit. Today may still be empty. */
fun streak(entries: Map<LocalDate, Int>, today: LocalDate = LocalDate.now()): Int {
    var day = if ((entries[today] ?: 0) > 0) today else today.minusDays(1)
    var n = 0
    while ((entries[day] ?: 0) > 0) {
        n++
        day = day.minusDays(1)
    }
    return n
}
