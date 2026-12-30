package com.nakibul.hassan.habitbuilder.ui.habitform

import com.nakibul.hassan.habitbuilder.domain.EveryDay
import com.nakibul.hassan.habitbuilder.domain.GoalType
import com.nakibul.hassan.habitbuilder.domain.Habit
import com.nakibul.hassan.habitbuilder.ui.component.minutesText
import java.time.DayOfWeek
import java.time.LocalDate

/** A ready-made habit the user can start from. */
data class Preset(
    val name: String, val icon: String, val goalType: GoalType = GoalType.CHECK, val target: Int = 1, val unit: String = "",
    val days: Set<DayOfWeek> = EveryDay,
) {
    val intro: String
        get() = when {
            days.size == 1 -> "Once a week"
            goalType == GoalType.COUNT -> "$target $unit a day"
            goalType == GoalType.TIME -> "${minutesText(target)} a day"
            else -> "Once a day"
        }

    fun toHabit(today: LocalDate) = Habit(
        name = name, icon = icon, goalType = goalType, goalTarget = target, goalUnit = unit, days = days, createdOn = today,
    )
}

private fun check(name: String, icon: String, vararg days: DayOfWeek) =
    Preset(name, icon, days = days.toSet().ifEmpty { EveryDay })
private fun minutes(name: String, icon: String, target: Int) = Preset(name, icon, GoalType.TIME, target)
private fun count(name: String, icon: String, target: Int, unit: String) = Preset(name, icon, GoalType.COUNT, target, unit)

/** Every ready-made habit, by group. Names must be different from each other. */
val HabitLibrary: List<Pair<String, List<Preset>>> = listOf(
    "Faith and mind" to listOf(
        check("Prayer", "pray"), count("Daily prayers", "mosque", 5, "prayers"), minutes("Meditate", "brain", 10),
        check("Be thankful", "heart"), minutes("Write a journal", "notebook", 10), minutes("Deep breathing", "leaf", 5),
    ),
    "Sleep and rest" to listOf(
        check("Sleep on time", "bed"), check("Wake up early", "alarm"), minutes("Rest", "armchair", 20),
        minutes("Short nap", "zzz", 20), check("No phone in bed", "no-phone"), check("Morning sunlight", "sun"),
    ),
    "Movement" to listOf(
        minutes("Walk", "walk", 15), minutes("Stretch", "stretch", 10), minutes("Exercise", "barbell", 30),
        minutes("Run", "run", 20), minutes("Yoga", "yoga", 20), minutes("Cycle", "bike", 30),
        minutes("Swim", "swim", 30), check("Take the stairs", "stairs"),
    ),
    "Health" to listOf(
        count("Drink water", "drop", 8, "glasses"), check("Take medicine", "pill"), count("Eat fruit", "apple", 2, "pieces"),
        check("Eat a healthy meal", "salad"), count("Brush teeth", "tooth", 2, "times"), check("No smoking", "no-smoking"),
        count("Rest my eyes", "eye", 3, "times"), check("Check my weight", "scale", DayOfWeek.SUNDAY),
    ),
    "People I love" to listOf(
        minutes("Time with my partner", "hearts", 30), minutes("Time with my children", "child", 30),
        minutes("Family time", "family", 30), check("Call my parents", "call"),
        check("Meet a friend", "friends", DayOfWeek.SATURDAY), check("Help someone", "handshake"),
    ),
    "Home and pets" to listOf(
        check("Care for my plants", "plant"), count("Feed my pet", "paw", 2, "times"), minutes("Walk the dog", "dog", 20),
        minutes("Play with the cat", "cat", 10), minutes("Tidy up", "home", 10), check("Cook at home", "cook"),
        check("Do the laundry", "laundry", DayOfWeek.SATURDAY), check("Take out the rubbish", "bin"),
    ),
    "Learn and create" to listOf(
        minutes("Reading", "book", 20), minutes("Study", "school", 30), minutes("Learn a language", "language", 15),
        minutes("Write", "pencil", 15), minutes("Practise music", "music", 20), minutes("Draw", "palette", 15),
        minutes("Practise coding", "code", 30),
    ),
    "Focus and money" to listOf(
        check("Plan my day", "list"), check("Less screen time", "no-phone"), check("Save money", "piggy"),
        check("Write down spending", "coin"),
    ),
)

/** Ready-made habits with a word that starts with the typed text. When nothing starts with it, any place in the name will do. */
fun searchPresets(text: String): List<Preset> {
    val typed = text.trim()
    if (typed.isEmpty()) return emptyList()
    val all = HabitLibrary.flatMap { it.second }
    return all.filter { p -> p.name.startsWith(typed, true) || p.name.contains(" $typed", true) }
        .ifEmpty { all.filter { it.name.contains(typed, true) } }
}

fun presetNamed(name: String): Preset? = HabitLibrary.firstNotNullOfOrNull { (_, l) -> l.firstOrNull { it.name == name } }

val FirstHabits = listOf("Prayer", "Walk", "Drink water").mapNotNull(::presetNamed)

private val IconWords = listOf(
    "pray" to "pray", "namaz" to "pray", "salah" to "pray", "salat" to "pray", "quran" to "book", "bible" to "book", "mosque" to "mosque",
    "church" to "church", "meditat" to "brain", "gratitude" to "heart", "journal" to "notebook", "diary" to "notebook", "breath" to "leaf",
    "sleep" to "bed", "bed" to "bed", "wake" to "alarm", "nap" to "zzz", "relax" to "armchair", "rest" to "armchair",
    "dog" to "dog", "cat" to "cat", "pet" to "paw", "stretch" to "stretch", "yoga" to "yoga", "walk" to "walk", "run" to "run",
    "jog" to "run", "gym" to "barbell", "exercise" to "barbell", "workout" to "barbell", "bike" to "bike", "cycl" to "bike",
    "swim" to "swim", "football" to "football", "water" to "drop", "fruit" to "apple", "vegetable" to "salad", "medicine" to "pill",
    "vitamin" to "pill", "pill" to "pill", "teeth" to "tooth", "smok" to "no-smoking", "partner" to "hearts", "wife" to "hearts",
    "husband" to "hearts", "baby" to "baby", "child" to "child", "kid" to "child", "son" to "child", "daughter" to "child",
    "family" to "family", "friend" to "friends", "call" to "call", "plant" to "plant", "garden" to "plant", "flower" to "flower",
    "clean" to "bucket", "laundry" to "laundry", "cook" to "cook", "read" to "book", "study" to "school", "learn" to "school",
    "write" to "pencil", "music" to "music", "guitar" to "music", "draw" to "palette", "paint" to "palette", "photo" to "camera",
    "code" to "code", "coding" to "code", "phone" to "no-phone", "screen" to "no-phone", "save" to "piggy", "money" to "coin", "coffee" to "coffee",
)

/** A fitting icon for a name the user typed, or null. Matches the start of words, so "rest" is not found in "wrestle". */
fun guessIcon(name: String): String? {
    val words = name.lowercase().split(Regex("[^\\p{L}]+"))
    return IconWords.firstOrNull { (key, _) ->
        // Short words must match exactly, so "cat" is not found in "catch up".
        words.any { if (key.length <= 3) it == key || it == key + "s" else it.startsWith(key) }
    }?.second
}
