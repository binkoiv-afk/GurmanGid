package app.gurmangid.data

import android.content.Context
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive

val AppJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = false
    prettyPrint = false
}

/** Встроенная база: справочник продуктов, кухни и рецепты из assets. */
class Content(
    val ingredients: Map<String, Ingredient>,
    val cuisines: List<Cuisine>,
    val builtIn: List<RecipeJson>,
) {
    private val cuisineById = cuisines.associateBy { it.id }

    fun cuisine(id: String) = cuisineById[id]

    fun build(json: RecipeJson, isUser: Boolean): Recipe {
        val lines = json.ing.mapNotNull { arr ->
            val key = arr.getOrNull(0)?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val grams = arr.getOrNull(1)?.jsonPrimitive?.doubleOrNull ?: 0.0
            val note = arr.getOrNull(2)?.jsonPrimitive?.contentOrNull
            val ing = json.custom[key] ?: ingredients[key]
                ?: Ingredient(n = key, k = 0.0, p = 0.0, f = 0.0, c = 0.0)
            RecipeLine(key, grams, note, ing)
        }
        val course = Course.of(json.course)
        val explicit = json.diets.mapNotNull { Diet.of(it) }.toMutableSet()
        val draft = Recipe(
            id = json.id, title = json.title, cuisine = cuisine(json.cuisine), course = course,
            methods = json.methods.mapNotNull { Method.of(it) }.ifEmpty { listOf(Method.STOVE) },
            era = Era.of(json.era), family = json.family, servings = json.servings.coerceAtLeast(1),
            time = json.time, difficulty = json.difficulty, diets = emptySet(), about = json.about,
            history = json.history, facts = json.facts, lines = lines, steps = json.steps,
            isUser = isUser, source = json,
        )
        explicit += autoDiets(draft)
        return draft.copy(diets = explicit)
    }

    /** Диетические метки, которые можно определить по составу. */
    private fun autoDiets(r: Recipe): Set<Diet> {
        val out = mutableSetOf<Diet>()
        val cats = r.lines.map { it.ingredient.cat }
        val keys = r.lines.map { it.key }
        val vegetarian = cats.none { it == "meat" || it == "fish" }
        if (vegetarian) out += Diet.VEGETARIAN
        if (vegetarian && cats.none { it == "dairy" || it == "egg" } && "honey" !in keys && "gelatin" !in keys) out += Diet.VEGAN
        if (cats.none { it == "dairy" }) out += Diet.LACTOSE_FREE
        if (r.lines.none { it.ingredient.gl }) out += Diet.GLUTEN_FREE
        if (r.lines.none { it.ingredient.cat == "drink" && it.key in ALCOHOL } && r.lines.none { it.key in HOT }) out += Diet.CHILD
        if (r.lines.filter { it.key == "salt" }.sumOf { it.grams } / r.servings.coerceAtLeast(1) <= 1.0 &&
            r.lines.none { it.key in SALTY }) out += Diet.LOW_SALT
        val medCuisine = r.cuisine?.id in setOf("italian", "greek", "spanish", "lebanese", "moroccan", "turkish", "israeli")
        val heavyDairy = r.lines.any { it.key in setOf("butter", "cream33", "mascarpone", "cream_cheese") && it.grams / r.servings > 10 }
        if (medCuisine && !heavyDairy && cats.none { it == "sweet" } && r.lines.any { it.key == "olive_oil" || it.ingredient.cat == "fish" || it.ingredient.cat == "nut" }) {
            out += Diet.MEDITERRANEAN
        }
        val ps = r.perServing
        if (ps.carbs <= 15.0 && ps.kcal > 0) out += Diet.LOW_CARB
        val limit = when (r.course) {
            Course.SOUP -> 250.0
            Course.SALAD, Course.APPETIZER, Course.SIDE, Course.SAUCE -> 200.0
            Course.DESSERT, Course.BAKING, Course.DRINK -> 180.0
            else -> 420.0
        }
        if (ps.kcal in 1.0..limit) out += Diet.LOSE
        if (ps.sugar <= 8.0 && r.course != Course.DESSERT && r.course != Course.BAKING) out += Diet.DIABETIC
        if (ps.kcal > 0 && ps.protein * 4 / ps.kcal >= 0.28) out += Diet.PROTEIN
        if (isTable5(r, ps)) out += Diet.TABLE5
        return out
    }

    /** Стол №5 по Певзнеру: варёное, тушёное, на пару или запечённое без корки; без острого, кислого, копчёного и жирного. */
    private fun isTable5(r: Recipe, ps: Nutrition): Boolean {
        if (ps.kcal <= 0 || ps.fat > 18.0) return false
        if (r.methods.any { it in T5_BAD_METHODS }) return false
        if (r.lines.any { it.key in T5_BAD || (it.ingredient.cat == "drink" && it.key in ALCOHOL) }) return false
        if (r.course == Course.BAKING && r.lines.any { it.key == "yeast" || it.key == "puff_pastry" }) return false
        if (T5_BAD_TITLE.containsMatchIn(r.title.lowercase())) return false
        return r.steps.none { T5_BAD_STEP.containsMatchIn(it.lowercase()) }
    }

    companion object {
        private val ALCOHOL = setOf("wine_red", "wine_white", "brandy", "rum", "vodka", "beer", "marsala")
        private val HOT = setOf("chili", "chili_dry", "jalapeno")
        private val T5_BAD_METHODS = setOf(Method.PAN, Method.GRILL, Method.KAZAN, Method.AIRFRYER)
        private val T5_BAD = setOf(
            "chili", "chili_dry", "jalapeno", "sriracha", "gochujang", "adjika", "harissa", "curry_paste", "tom_yum_paste", "kimchi",
            "garlic", "horseradish", "mustard", "dijon", "black_pepper", "allspice", "cloves", "ginger", "curry", "garam_masala",
            "bacon", "pork_belly", "lard", "salo", "suet", "smoked_sausage", "sausage_boiled", "chorizo", "guanciale", "ham", "duck", "goose",
            "liver_beef", "chicken_liver", "kidney", "tongue", "bone_broth", "mackerel", "herring", "salmon_salted", "red_caviar", "anchovy",
            "sorrel", "spinach", "radish", "daikon", "green_onion", "forest_mushroom", "mushroom", "dried_mushroom", "shiitake",
            "vinegar", "wine_vinegar", "rice_vinegar", "balsamic", "mayonnaise", "ketchup", "worcestershire", "pickles", "sauerkraut", "capers", "olives",
            "cream33", "mascarpone", "cocoa", "dark_chocolate", "milk_chocolate", "coffee", "instant_coffee", "condensed_milk",
            "beans", "kidney_beans", "black_beans", "beans_canned", "chickpeas", "chickpeas_canned", "split_peas", "lentils", "lentils_red",
            "puff_pastry", "phyllo", "mineral_water", "kvass", "tkemali", "lemon",
        )
        private val T5_BAD_TITLE = Regex("остр|пикант|малосол|солён|солен|квашен|маринов|наливк|настойк|ликёр|ликер|вино\\b|винн|глинтвейн|пунш|копч|жарен|фри\\b|шашлык|мороженое|пломбир|сало|чесноч|хрен|горчич|кетчуп|аджик|грибн|шоколад")
        private val T5_BAD_STEP = Regex("обжар|поджар|жарьте|зажар|фритюр|до корочк|до румян|копч|во фритюр")
        private val SALTY = setOf("soy_sauce", "fish_sauce", "olives", "capers", "anchovy", "bacon", "feta", "pickles", "parmesan")

        /** Встроенная база из assets + скачанные пакеты рецептов из filesDir/packs. */
        fun load(context: Context): Content {
            val assets = context.assets
            fun read(path: String) = assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
            val ingredients = AppJson.decodeFromString<Map<String, Ingredient>>(read("ingredients.json")).toMutableMap()
            val cuisines = AppJson.decodeFromString<List<Cuisine>>(read("cuisines.json")).toMutableList()
            val recipes = (assets.list("recipes") ?: emptyArray()).sorted().flatMap { file ->
                AppJson.decodeFromString<List<RecipeJson>>(read("recipes/$file"))
            }.associateBy { it.id }.toMutableMap()

            PackStore.installed(context).forEach { pack ->
                ingredients.putAll(pack.ingredients)
                pack.cuisines.forEach { c -> if (cuisines.none { it.id == c.id }) cuisines += c }
                pack.recipes.forEach { recipes[it.id] = it }
            }
            return Content(ingredients, cuisines, recipes.values.toList())
        }
    }
}
