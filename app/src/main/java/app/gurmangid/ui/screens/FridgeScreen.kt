package app.gurmangid.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.gurmangid.domain.Fridge
import app.gurmangid.ui.AppViewModel
import app.gurmangid.ui.Nav
import app.gurmangid.ui.components.EmptyState
import app.gurmangid.ui.components.RecipeRow
import app.gurmangid.ui.components.SectionTitle
import app.gurmangid.ui.components.TitleBar

val categoryTitles = linkedMapOf(
    "veg" to "🥕 Овощи и зелень",
    "meat" to "🥩 Мясо и птица",
    "fish" to "🐟 Рыба и морепродукты",
    "dairy" to "🧀 Молочное",
    "egg" to "🥚 Яйца",
    "grain" to "🌾 Крупы, мука, макароны",
    "fruit" to "🍎 Фрукты и ягоды",
    "nut" to "🥜 Орехи, бобовые, семена",
    "oil" to "🫒 Масла и жиры",
    "sweet" to "🍯 Сладкое",
    "spice" to "🌶️ Специи и соусы",
    "drink" to "🍷 Напитки",
    "other" to "🧂 Прочее",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FridgeScreen(vm: AppViewModel, nav: Nav) {
    val recipes by vm.recipes.collectAsStateWithLifecycle()
    val pantry by vm.pantry.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var maxMissing by rememberSaveable { mutableIntStateOf(1) }
    var showPicker by rememberSaveable { mutableStateOf(true) }

    // В «холодильнике» показываем только продукты, которые встречаются в рецептах.
    val used = remember(recipes) { recipes.flatMap { r -> r.lines.filter { !it.ingredient.st }.map { it.key to it.ingredient } }.toMap() }
    val matches = remember(recipes, pantry, maxMissing) { Fridge.find(recipes, pantry, maxMissing) }
    val q = query.trim().lowercase().replace('ё', 'е')

    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            TitleBar("Что в холодильнике?") {
                if (pantry.isNotEmpty()) TextButton({ vm.setPantry(emptySet()) }) { Text("Очистить") }
            }
            Text(
                "Отметьте продукты, которые есть дома, и я подберу блюда. Соль, перец, вода и сахар считаются всегда в наличии.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            if (pantry.isNotEmpty()) FlowRow(
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                pantry.mapNotNull { k -> used[k]?.let { k to it } }.sortedBy { it.second.n }.forEach { (k, ing) ->
                    InputChip(
                        selected = true, onClick = { vm.setPantry(pantry - k) },
                        label = { Text(ing.n) },
                        trailingIcon = { Icon(Icons.Outlined.Close, "Убрать") },
                    )
                }
            }
            OutlinedTextField(
                query, { query = it; showPicker = true },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Найти продукт: курица, рис…") },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                singleLine = true,
            )
            TextButton({ showPicker = !showPicker }, Modifier.padding(horizontal = 8.dp)) {
                Text(if (showPicker) "Скрыть список продуктов ▲" else "Показать список продуктов ▼")
            }
        }
        if (showPicker) {
            val grouped = used.entries
                .filter { q.isBlank() || q in it.value.n.lowercase().replace('ё', 'е') }
                .groupBy { it.value.cat }
            categoryTitles.forEach { (cat, title) ->
                val list = grouped[cat].orEmpty().sortedBy { it.value.n }
                if (list.isNotEmpty()) item {
                    Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 16.dp, top = 10.dp))
                    FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        list.forEach { (k, ing) ->
                            FilterChip(k in pantry, { vm.setPantry(if (k in pantry) pantry - k else pantry + k) }, { Text(ing.n) })
                        }
                    }
                }
            }
        }
        item {
            SectionTitle("Можно приготовить")
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Докупить не больше:", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(end = 8.dp))
            }
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                listOf(0 to "ничего", 1 to "1", 2 to "2", 3 to "3").forEachIndexed { i, (v, t) ->
                    SegmentedButton(maxMissing == v, { maxMissing = v }, SegmentedButtonDefaults.itemShape(i, 4)) { Text(t) }
                }
            }
        }
        if (pantry.isEmpty()) item {
            EmptyState("🧊", "Холодильник пуст", "Отметьте хотя бы пару продуктов выше.")
        } else if (matches.isEmpty()) item {
            EmptyState("🤔", "Пока ничего не подходит", "Добавьте продуктов или разрешите докупить 2–3 ингредиента.")
        }
        items(matches.take(60), key = { it.recipe.id }) { m ->
            RecipeRow(
                m.recipe, m.recipe.id in favorites, { nav.recipe(m.recipe.id) }, { vm.toggleFavorite(m.recipe.id) },
                extra = if (m.missing.isEmpty()) "✓ Всё есть!" else "Не хватает: ${m.missing.joinToString(", ").lowercase()}",
            )
        }
    }
}
