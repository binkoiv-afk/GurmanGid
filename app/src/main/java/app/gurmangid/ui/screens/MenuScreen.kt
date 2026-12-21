package app.gurmangid.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.gurmangid.data.Diet
import app.gurmangid.domain.Goal
import app.gurmangid.domain.HealthCalc
import app.gurmangid.domain.MenuPlanner
import app.gurmangid.ui.AppViewModel
import app.gurmangid.ui.Nav
import app.gurmangid.ui.components.BackBar
import app.gurmangid.ui.components.EmptyState
import app.gurmangid.ui.components.InfoCard
import app.gurmangid.ui.components.NutritionRow
import app.gurmangid.ui.components.RecipeRow
import app.gurmangid.ui.components.SectionTitle
import kotlin.math.roundToInt

@Composable
fun MenuScreen(vm: AppViewModel, nav: Nav) {
    val recipes by vm.recipes.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val t = HealthCalc.targets(profile)
    var seed by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    var diets by remember {
        mutableStateOf(
            profile.diets.mapNotNull { Diet.of(it) }.toSet() + (if (profile.goal == Goal.LOSE) setOf(Diet.LOSE) else emptySet()),
        )
    }
    val plan = remember(recipes, seed, diets, t.kcal) { MenuPlanner.plan(recipes, t.kcal, diets, seed) }
    val sum = plan.fold(app.gurmangid.data.Nutrition()) { a, s -> a + s.recipe.perServing * s.portion }

    Column(Modifier.fillMaxSize()) {
        BackBar("Меню на день", nav::back)
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Text(
                    "Цель: ${t.kcal} ккал${if (!profile.filled) " (заполните параметры в разделе «Здоровье» для точного расчёта)" else ""}",
                    style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 16.dp),
                )
                LazyRow(contentPadding = PaddingValues(16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(Diet.entries) { d -> FilterChip(d in diets, { diets = if (d in diets) diets - d else diets + d }, { Text(d.title) }) }
                }
            }
            if (plan.isEmpty()) item {
                EmptyState("🤷", "Не из чего составить меню", "С такими ограничениями в базе мало блюд. Снимите часть фильтров.")
            } else {
                item {
                    InfoCard(container = MaterialTheme.colorScheme.tertiaryContainer) {
                        Text("Итого за день", style = MaterialTheme.typography.titleMedium)
                        NutritionRow(sum, Modifier.padding(top = 8.dp))
                    }
                }
                MenuPlanner.meals.forEach { (meal, title) ->
                    val slots = plan.filter { it.meal == meal }
                    if (slots.isNotEmpty()) {
                        item { SectionTitle("$title · ${slots.sumOf { it.kcal }.roundToInt()} ккал") }
                        items(slots) { s ->
                            RecipeRow(
                                s.recipe, s.recipe.id in favorites, { nav.recipe(s.recipe.id) }, { vm.toggleFavorite(s.recipe.id) },
                                extra = "Порция ×${s.portion} ≈ ${(s.recipe.perServing.grams * s.portion).roundToInt()} г, ${s.kcal.roundToInt()} ккал",
                            )
                        }
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton({ seed = System.currentTimeMillis() }, Modifier.weight(1f)) { Text("🔄 Другое меню") }
                        Button({
                            plan.forEach { s -> vm.addToDiary(s.recipe.title, s.recipe.id, s.recipe.perServing * s.portion, s.meal) }
                            Toast.makeText(context, "Меню добавлено в дневник", Toast.LENGTH_SHORT).show()
                        }, Modifier.weight(1f)) { Text("📒 В дневник") }
                    }
                    FilledTonalButton({
                        plan.forEach { s -> vm.addToShopping(s.recipe, s.portion / s.recipe.servings) }
                        Toast.makeText(context, "Продукты добавлены в список покупок", Toast.LENGTH_SHORT).show()
                    }, Modifier.fillMaxWidth().padding(horizontal = 16.dp)) { Text("🛒 Продукты в список покупок") }
                }
            }
        }
    }
}
