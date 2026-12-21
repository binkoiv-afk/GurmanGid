package app.gurmangid

import app.gurmangid.data.AppJson
import app.gurmangid.data.Content
import app.gurmangid.data.Cuisine
import app.gurmangid.data.Diet
import app.gurmangid.data.Ingredient
import app.gurmangid.data.RecipeJson
import app.gurmangid.domain.Fridge
import app.gurmangid.domain.HealthCalc
import app.gurmangid.domain.MenuPlanner
import app.gurmangid.domain.Profile
import app.gurmangid.domain.formatMeasure
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ContentTest {
    private val assets = File("src/main/assets")

    private fun content(): Content {
        val ing = AppJson.decodeFromString<Map<String, Ingredient>>(File(assets, "ingredients.json").readText())
        val cui = AppJson.decodeFromString<List<Cuisine>>(File(assets, "cuisines.json").readText())
        val rec = File(assets, "recipes").listFiles()!!.sorted().flatMap { AppJson.decodeFromString<List<RecipeJson>>(it.readText()) }
        return Content(ing, cui, rec)
    }

    @Test
    fun allRecipesParseAndHaveNutrition() {
        val c = content()
        val recipes = c.builtIn.map { c.build(it, false) }
        assertTrue(recipes.size > 100)
        recipes.forEach { r ->
            assertTrue("${r.id} без кухни", r.cuisine != null)
            assertTrue("${r.id} калорийность", r.perServing.kcal > 20)
        }
        val table5 = recipes.count { Diet.TABLE5 in it.diets }
        println("Рецептов: ${recipes.size}, стол №5: $table5, вег: ${recipes.count { Diet.VEGETARIAN in it.diets }}")
        Diet.entries.forEach { d -> println("${d.title}: ${recipes.count { d in it.diets }}") }
    }

    @Test
    fun menuAndFridgeWork() {
        val c = content()
        val recipes = c.builtIn.map { c.build(it, false) }
        val t = HealthCalc.targets(Profile(filled = true))
        val plan = MenuPlanner.plan(recipes, t.kcal, setOf(Diet.TABLE5), 42)
        println("Норма ${t.kcal}; меню стол5: " + plan.joinToString { "${it.title}: ${it.recipe.title} ×${it.portion} = ${it.kcal.toInt()}" })
        assertTrue(plan.isNotEmpty())
        val found = Fridge.find(recipes, setOf("potato", "onion", "egg", "oil", "flour", "milk"), 1)
        println("Холодильник: " + found.take(5).joinToString { it.recipe.title + " (" + it.missing + ")" })
        assertTrue(found.isNotEmpty())
        println(formatMeasure(45.0, c.ingredients["flour"]!!) + " | " + formatMeasure(220.0, c.ingredients["milk"]!!) + " | " + formatMeasure(5.0, c.ingredients["sugar"]!!))
    }
}
