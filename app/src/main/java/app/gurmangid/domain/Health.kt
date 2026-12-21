package app.gurmangid.domain

import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

enum class Sex(val title: String) { MALE("Мужской"), FEMALE("Женский") }

enum class Activity(val title: String, val factor: Double) {
    MIN("Минимальная (сидячая работа)", 1.2),
    LIGHT("Лёгкая (1–3 тренировки в неделю)", 1.375),
    MEDIUM("Средняя (3–5 тренировок)", 1.55),
    HIGH("Высокая (6–7 тренировок)", 1.725),
    EXTREME("Очень высокая (физический труд + спорт)", 1.9),
}

enum class Goal(val title: String, val kcalShift: Double) {
    LOSE("Похудеть", -0.18),
    KEEP("Держать вес", 0.0),
    GAIN("Набрать массу", 0.12),
}

@Serializable
data class Profile(
    val name: String = "",
    val sex: Sex = Sex.MALE,
    val age: Int = 35,
    val heightCm: Int = 175,
    val weightKg: Double = 80.0,
    val targetKg: Double = 75.0,
    val activity: Activity = Activity.LIGHT,
    val goal: Goal = Goal.KEEP,
    /** id из [app.gurmangid.data.Diet]: диеты, которые учитываются при подборе меню. */
    val diets: Set<String> = emptySet(),
    val waterGoalMl: Int = 2000,
    val filled: Boolean = false,
)

data class Targets(
    val bmr: Int,
    val tdee: Int,
    val kcal: Int,
    val protein: Int,
    val fat: Int,
    val carbs: Int,
    val sugarMax: Int,
    val bmi: Double,
)

object HealthCalc {
    /** Формула Миффлина — Сан Жеора. */
    fun targets(p: Profile): Targets {
        val base = 10 * p.weightKg + 6.25 * p.heightCm - 5 * p.age
        val bmr = if (p.sex == Sex.MALE) base + 5 else base - 161
        val tdee = bmr * p.activity.factor
        var kcal = tdee * (1 + p.goal.kcalShift)
        // Не опускаемся ниже безопасного минимума.
        kcal = kcal.coerceAtLeast(if (p.sex == Sex.MALE) 1500.0 else 1200.0)
        val proteinPerKg = when (p.goal) {
            Goal.LOSE -> 1.6
            Goal.GAIN -> 1.8
            Goal.KEEP -> 1.2
        }
        val table5 = "table5" in p.diets
        val diabetic = "diabetic" in p.diets
        val protein = proteinPerKg * p.weightKg
        // Стол №5: жиры ограничены (~25 % энергии), при диабете углеводы снижены.
        val fatShare = if (table5) 0.25 else 0.30
        val fat = kcal * fatShare / 9
        val carbs = ((kcal - protein * 4 - fat * 9) / 4).coerceAtLeast(80.0)
        val sugarMax = if (diabetic) kcal * 0.05 / 4 else kcal * 0.10 / 4
        val h = p.heightCm / 100.0
        return Targets(
            bmr = bmr.roundToInt(), tdee = tdee.roundToInt(), kcal = kcal.roundToInt(),
            protein = protein.roundToInt(), fat = fat.roundToInt(), carbs = carbs.roundToInt(),
            sugarMax = sugarMax.roundToInt(), bmi = p.weightKg / (h * h),
        )
    }

    fun bmiText(bmi: Double) = when {
        bmi < 18.5 -> "недостаток веса"
        bmi < 25 -> "норма"
        bmi < 30 -> "избыточный вес"
        else -> "ожирение"
    }
}
