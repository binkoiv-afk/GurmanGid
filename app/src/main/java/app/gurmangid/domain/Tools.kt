package app.gurmangid.domain

import app.gurmangid.data.Course
import app.gurmangid.data.Diet
import app.gurmangid.data.Recipe
import kotlin.math.abs
import kotlin.math.roundToInt

/** Красивое отображение граммовки, с учётом штук. */
fun formatAmount(grams: Double, pieceGrams: Double?, pieceName: String = "шт"): String {
    val g = formatGrams(grams)
    if (pieceGrams == null || pieceGrams <= 0) return g
    val pcs = grams / pieceGrams
    val pcsText = when {
        abs(pcs - pcs.roundToInt()) < 0.13 -> pcs.roundToInt().toString()
        pcs < 1 -> "½".takeIf { abs(pcs - 0.5) < 0.15 } ?: String.format("%.1f", pcs)
        else -> String.format("%.1f", pcs)
    }
    return "$pcsText ${pluralPiece(pieceName, pcs)} (≈$g)"
}

/**
 * Перевод в бытовые меры: штуки, стаканы (200 мл), столовые и чайные ложки.
 * Если для продукта мера неизвестна, остаются граммы.
 */
fun formatMeasure(grams: Double, ing: app.gurmangid.data.Ingredient): String {
    if (grams <= 0) return "по вкусу"
    ing.pc?.let { return formatAmount(grams, it, ing.pcName) }
    val tb = ing.tb ?: ing.cg?.let { it * 15.0 / 200.0 } ?: return formatGrams(grams)
    val g = formatGrams(grams)
    val glass = ing.cg ?: (tb * 200.0 / 15.0)
    fun frac(v: Double): String {
        val whole = v.toInt()
        val rest = v - whole
        val f = when {
            rest < 0.13 -> ""
            rest < 0.38 -> "¼"
            rest < 0.63 -> "½"
            rest < 0.88 -> "¾"
            else -> return (whole + 1).toString()
        }
        return if (whole == 0) f.ifEmpty { "0" } else "$whole$f"
    }
    return when {
        grams >= glass * 0.7 -> "${frac(grams / glass)} стак. (≈$g)"
        grams >= tb * 0.9 -> "${frac(grams / tb)} ст. л. (≈$g)"
        else -> "${frac(grams / (tb / 3))} ч. л. (≈$g)"
    }
}

private val pieceForms = mapOf(
    "луковица" to Triple("луковица", "луковицы", "луковиц"),
    "зубчик" to Triple("зубчик", "зубчика", "зубчиков"),
    "лист" to Triple("лист", "листа", "листов"),
    "стебель" to Triple("стебель", "стебля", "стеблей"),
    "ломтик" to Triple("ломтик", "ломтика", "ломтиков"),
    "желток" to Triple("желток", "желтка", "желтков"),
    "белок" to Triple("белок", "белка", "белков"),
    "веточка" to Triple("веточка", "веточки", "веточек"),
    "бутон" to Triple("бутон", "бутона", "бутонов"),
    "горошина" to Triple("горошина", "горошины", "горошин"),
)

/** Склонение названия штуки по числу: 1 луковица, 2 луковицы, 5 луковиц, 1,5 луковицы. */
fun pluralPiece(name: String, count: Double): String {
    val f = pieceForms[name] ?: return name
    val n = count.roundToInt()
    if (abs(count - n) >= 0.13) return f.second
    val m10 = n % 10
    val m100 = n % 100
    return when {
        m10 == 1 && m100 != 11 -> f.first
        m10 in 2..4 && m100 !in 12..14 -> f.second
        else -> f.third
    }
}

fun formatGrams(grams: Double): String = when {
    grams >= 1000 && grams % 100 < 1 -> String.format("%.1f кг", grams / 1000).replace(".0 ", " ")
    grams >= 10 -> "${grams.roundToInt()} г"
    grams >= 1 -> String.format("%.1f г", grams).replace(".0 ", " ")
    grams > 0 -> String.format("%.1f г", grams)
    else -> "по вкусу"
}

/** Подбор блюд по тому, что есть дома. */
object Fridge {
    data class Match(val recipe: Recipe, val have: Int, val need: Int, val missing: List<String>) {
        val ratio: Double get() = if (need == 0) 0.0 else have.toDouble() / need
    }

    fun find(all: List<Recipe>, have: Set<String>, maxMissing: Int = 3): List<Match> =
        all.mapNotNull { r ->
            val needed = r.lines.filter { !it.ingredient.st }.distinctBy { it.key }
            if (needed.isEmpty()) return@mapNotNull null
            val present = needed.count { it.key in have }
            if (present == 0) return@mapNotNull null
            val missing = needed.filter { it.key !in have }.map { it.ingredient.n }
            if (missing.size > maxMissing) return@mapNotNull null
            Match(r, present, needed.size, missing)
        }.sortedWith(compareBy<Match> { it.missing.size }.thenByDescending { it.ratio })
}

/** Автоподбор меню на день под цель по калориям и диеты. */
object MenuPlanner {
    data class Slot(val meal: String, val title: String, val recipe: Recipe, val portion: Double) {
        val kcal get() = recipe.perServing.kcal * portion
    }

    val meals = listOf(
        "breakfast" to "Завтрак",
        "lunch" to "Обед",
        "snack" to "Перекус",
        "dinner" to "Ужин",
    )

    fun mealTitle(id: String) = meals.firstOrNull { it.first == id }?.second ?: "Приём пищи"

    fun plan(all: List<Recipe>, targetKcal: Int, diets: Set<Diet>, seed: Long): List<Slot> {
        val rnd = kotlin.random.Random(seed)
        val ok = all.filter { r -> diets.all { it in r.diets } && r.perServing.kcal > 0 }
        // Авторские рецепты проверены вручную: меню строим из них, импортированные — только если своих мало.
        val curated = ok.filter { !it.isImported }
        val pool = if (curated.size >= 40) curated + ok.filter { it.isImported && it.id.startsWith("ru_") } else ok
        fun pick(courses: Set<Course>): Recipe? = pool.filter { it.course in courses }.randomOrNull(rnd)

        val breakfast = pick(setOf(Course.BREAKFAST)) ?: pick(setOf(Course.BAKING, Course.SALAD))
        val soup = pick(setOf(Course.SOUP))
        val main = pick(setOf(Course.MAIN))
        val salad = pick(setOf(Course.SALAD, Course.APPETIZER, Course.SIDE))
        val snack = pick(setOf(Course.DESSERT, Course.DRINK, Course.BAKING, Course.APPETIZER))
            ?.takeUnless { Diet.LOSE in diets && it.perServing.kcal > 300 }

        // Доли дневной нормы по приёмам пищи.
        val draft = buildList {
            breakfast?.let { add(Triple("breakfast", it, 0.25)) }
            soup?.let { add(Triple("lunch", it, 0.15)) }
            main?.let { add(Triple("lunch", it, 0.22)) }
            snack?.let { add(Triple("snack", it, 0.10)) }
            salad?.let { add(Triple("dinner", it, 0.10)) }
            val dinner = pool.filter { it.course == Course.MAIN && it != main }.randomOrNull(rnd)
            dinner?.let { add(Triple("dinner", it, 0.18)) }
        }
        val totalShare = draft.sumOf { it.third }.takeIf { it > 0 } ?: return emptyList()
        val slots = draft.map { (meal, r, share) ->
            val wanted = targetKcal * share / totalShare
            val portion = (wanted / r.perServing.kcal).coerceIn(0.5, 2.0)
            Slot(meal, mealTitle(meal), r, (portion * 4).roundToInt() / 4.0)
        }.toMutableList()
        // Если порций не хватило до нормы, добавляем ещё один перекус.
        val left = targetKcal - slots.sumOf { it.kcal }
        if (left > targetKcal * 0.1) {
            pool.filter { it.course in setOf(Course.BREAKFAST, Course.SALAD, Course.APPETIZER, Course.BAKING) && slots.none { s -> s.recipe == it } }
                .randomOrNull(rnd)?.let { r ->
                    val portion = (left / r.perServing.kcal).coerceIn(0.5, 2.0)
                    slots += Slot("snack", mealTitle("snack"), r, (portion * 4).roundToInt() / 4.0)
                }
        }
        return slots
    }
}
