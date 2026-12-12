package fr.habitudes.app

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

data class Habit(
    val id: Long,
    val name: String,
    val emoji: String,
    val completedDates: Set<String> = emptySet()
)

object HabitStore {
    private const val PREFS = "habitudes"
    private const val HABITS = "habits"
    private const val REMINDERS = "reminders_enabled"

    fun load(context: Context): List<Habit> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(HABITS, null) ?: return defaultHabits()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                val dates = item.getJSONArray("dates")
                Habit(
                    id = item.getLong("id"),
                    name = item.getString("name"),
                    emoji = item.getString("emoji"),
                    completedDates = (0 until dates.length()).map { dates.getString(it) }.toSet()
                )
            }
        } catch (error: Exception) {
            Log.e("HabitStore", "Unable to read saved habits", error)
            defaultHabits()
        }
    }

    fun save(context: Context, habits: List<Habit>) {
        val array = JSONArray()
        habits.forEach { habit ->
            array.put(
                JSONObject()
                    .put("id", habit.id)
                    .put("name", habit.name)
                    .put("emoji", habit.emoji)
                    .put("dates", JSONArray(habit.completedDates.sorted()))
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(HABITS, array.toString())
            .apply()
    }

    fun remindersEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(REMINDERS, false)

    fun setRemindersEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(REMINDERS, enabled)
            .apply()
    }

    private fun defaultHabits() = listOf(
        Habit(1, "Boire de l’eau", "💧"),
        Habit(2, "Lire 10 minutes", "📖"),
        Habit(3, "Bouger", "🏃")
    )
}

fun Habit.currentStreak(today: LocalDate = LocalDate.now()): Int {
    var date = if (today.toString() in completedDates) today else today.minusDays(1)
    var count = 0
    while (date.toString() in completedDates) {
        count++
        date = date.minusDays(1)
    }
    return count
}
