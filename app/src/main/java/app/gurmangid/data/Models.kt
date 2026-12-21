package app.gurmangid.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray

/** Пищевая ценность на 100 г продукта. */
@Serializable
data class Ingredient(
    val n: String,              // название
    val k: Double,              // ккал
    val p: Double,              // белки
    val f: Double,              // жиры
    val c: Double,              // углеводы
    val s: Double = 0.0,        // сахара
    val pc: Double? = null,     // вес одной штуки, г (яйцо, луковица...)
    val pcName: String = "шт",
    val cat: String = "other",  // veg, fruit, meat, fish, dairy, egg, grain, oil, spice, nut, sweet, drink, other
    val gl: Boolean = false,    // содержит глютен
    val tb: Double? = null,     // вес 1 столовой ложки, г (для перевода в ложки и стаканы)
    val cg: Double? = null,     // вес стакана 200 мл, г (для сыпучих продуктов)
    val st: Boolean = false,    // базовый продукт (соль, вода, перец), не учитывается в «холодильнике»
)

enum class Course(val id: String, val title: String, val emoji: String) {
    SOUP("soup", "Первые блюда", "🍲"),
    MAIN("main", "Вторые блюда", "🍛"),
    SIDE("side", "Гарниры", "🥔"),
    SALAD("salad", "Салаты", "🥗"),
    APPETIZER("appetizer", "Закуски", "🥟"),
    BREAKFAST("breakfast", "Завтраки", "🍳"),
    BAKING("baking", "Выпечка", "🥐"),
    DESSERT("dessert", "Десерты", "🍰"),
    SAUCE("sauce", "Соусы", "🫙"),
    DRINK("drink", "Напитки", "🍹");

    companion object {
        fun of(id: String) = entries.firstOrNull { it.id == id } ?: MAIN
    }
}

enum class Method(val id: String, val title: String, val emoji: String) {
    STOVE("stove", "На плите", "🔥"),
    PAN("pan", "На сковороде", "🍳"),
    POT("pot", "В кастрюле", "🍲"),
    KAZAN("kazan", "В казане и сотейнике", "🥘"),
    OVEN("oven", "В духовке", "♨️"),
    AIRFRYER("airfryer", "В аэрогриле", "🌀"),
    MICROWAVE("microwave", "В микроволновке", "📡"),
    MULTICOOKER("multicooker", "В мультиварке", "🍚"),
    GRILL("grill", "На гриле и мангале", "🍢"),
    STEAMER("steamer", "На пару", "💨"),
    NOCOOK("nocook", "Без готовки", "🥒");

    companion object {
        fun of(id: String) = entries.firstOrNull { it.id == id }
    }
}

enum class Era(val id: String, val title: String) {
    OLD("old", "Старинный рецепт"),
    CLASSIC("classic", "Классический"),
    MODERN("modern", "Современный");

    companion object {
        fun of(id: String) = entries.firstOrNull { it.id == id } ?: CLASSIC
    }
}

enum class Diet(val id: String, val title: String, val hint: String) {
    LOSE("lose", "Для похудения", "Мало калорий на порцию"),
    TABLE5("table5", "Стол №5 (желчный, печень)", "Щадящее: без жареного, острого, жирного и кислого"),
    DIABETIC("diabetic", "При диабете", "Мало сахара и быстрых углеводов"),
    LOW_CARB("lowcarb", "Низкоуглеводное / кето", "До 15 г углеводов на порцию"),
    PROTEIN("protein", "Высокобелковое", "Для набора мышц и сытости"),
    VEGETARIAN("vegetarian", "Вегетарианское", "Без мяса и рыбы"),
    VEGAN("vegan", "Веганское / постное", "Без продуктов животного происхождения"),
    GLUTEN_FREE("glutenfree", "Без глютена", "Без пшеницы, ржи и ячменя"),
    LACTOSE_FREE("lactosefree", "Без лактозы", "Без молочных продуктов"),
    LOW_SALT("lowsalt", "Мало соли (давление)", "Можно готовить без соли или почти без неё"),
    MEDITERRANEAN("mediterranean", "Средиземноморское", "Овощи, рыба, оливковое масло, бобовые"),
    CHILD("child", "Детское", "Подходит детям: не остро, без алкоголя");

    companion object {
        fun of(id: String) = entries.firstOrNull { it.id == id }
    }
}

@Serializable
data class Cuisine(
    val id: String,
    val name: String,
    val flag: String,
    val region: String,
    val about: String,
    val facts: List<String> = emptyList(),
)

/** Рецепт в том виде, в каком он хранится в JSON (встроенные и пользовательские). */
@Serializable
data class RecipeJson(
    val id: String,
    val title: String,
    val cuisine: String,
    val course: String,
    val methods: List<String> = listOf("stove"),
    val era: String = "classic",
    val family: String? = null,
    val servings: Int = 4,
    val time: Int = 60,
    val difficulty: Int = 2,
    val diets: List<String> = emptyList(),
    val about: String = "",
    val history: String = "",
    val facts: List<String> = emptyList(),
    /** Строки ингредиентов: ["ключ", граммы] или ["ключ", граммы, "примечание"]. */
    val ing: List<JsonArray> = emptyList(),
    val steps: List<String> = emptyList(),
    /** Свои продукты пользователя, которых нет в справочнике. */
    val custom: Map<String, Ingredient> = emptyMap(),
)

data class RecipeLine(
    val key: String,
    val grams: Double,
    val note: String?,
    val ingredient: Ingredient,
)

data class Nutrition(
    val kcal: Double = 0.0,
    val protein: Double = 0.0,
    val fat: Double = 0.0,
    val carbs: Double = 0.0,
    val sugar: Double = 0.0,
    val grams: Double = 0.0,
) {
    operator fun plus(o: Nutrition) = Nutrition(
        kcal + o.kcal, protein + o.protein, fat + o.fat, carbs + o.carbs, sugar + o.sugar, grams + o.grams,
    )

    operator fun times(k: Double) = Nutrition(kcal * k, protein * k, fat * k, carbs * k, sugar * k, grams * k)

    fun per100(): Nutrition = if (grams <= 0) this else this * (100.0 / grams)
}

data class Recipe(
    val id: String,
    val title: String,
    val cuisine: Cuisine?,
    val course: Course,
    val methods: List<Method>,
    val era: Era,
    val family: String?,
    val servings: Int,
    val time: Int,
    val difficulty: Int,
    val diets: Set<Diet>,
    val about: String,
    val history: String,
    val facts: List<String>,
    val lines: List<RecipeLine>,
    val steps: List<String>,
    val isUser: Boolean,
    val source: RecipeJson,
) {
    val total: Nutrition by lazy { lines.fold(Nutrition()) { acc, l -> acc + l.nutrition() } }
    val perServing: Nutrition get() = total * (1.0 / servings.coerceAtLeast(1))
    val ingredientKeys: Set<String> get() = lines.map { it.key }.toSet()
    /** Рецепт импортирован из открытых источников (Викиучебник, старинные книги), а не составлен вручную. */
    val isImported: Boolean get() = id.startsWith("wb_") || id.startsWith("bk_") || id.startsWith("ru_")
}

fun RecipeLine.nutrition(grams: Double = this.grams): Nutrition {
    val k = grams / 100.0
    return Nutrition(ingredient.k * k, ingredient.p * k, ingredient.f * k, ingredient.c * k, ingredient.s * k, grams)
}
