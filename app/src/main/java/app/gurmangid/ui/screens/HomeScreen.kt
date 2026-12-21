package app.gurmangid.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.gurmangid.data.Course
import app.gurmangid.data.Era
import app.gurmangid.data.Method
import app.gurmangid.domain.HealthCalc
import app.gurmangid.ui.AppViewModel
import app.gurmangid.ui.Nav
import app.gurmangid.ui.components.InfoCard
import app.gurmangid.ui.components.RecipeTile
import app.gurmangid.ui.components.SectionTitle
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun HomeScreen(vm: AppViewModel, nav: Nav) {
    val recipes by vm.recipes.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val diary by vm.diary.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var factSeed by rememberSaveable { mutableIntStateOf(LocalDate.now().dayOfYear) }

    val facts = remember(recipes) {
        recipes.filter { !it.isImported }.flatMap { r -> r.facts.map { it to r.id } } +
            vm.content.cuisines.flatMap { c -> c.facts.map { it to "cuisine:${c.id}" } } +
            vm.knowledge.articles.flatMap { a -> a.facts.map { it to "article:${a.id}" } }
    }
    val dayIndex = LocalDate.now().toEpochDay().toInt()
    val dishOfDay = recipes.filter { !it.isUser }.let { if (it.isEmpty()) null else it[Math.floorMod(dayIndex * 7, it.size)] }

    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Column(Modifier.padding(16.dp)) {
                Text("ГурманГид", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                Text(
                    "${recipes.size} рецептов · ${vm.content.cuisines.size} кухонь мира",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Блюдо, продукт или страна") },
                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.extraLarge,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        if (query.isNotBlank()) nav.list("search", query.trim(), "Поиск: ${query.trim()}")
                    }),
                )
            }
        }

        if (facts.isNotEmpty()) item {
            val (fact, target) = facts[Math.floorMod(factSeed, facts.size)]
            InfoCard {
                Row {
                    Text("💡 Знаете ли вы?", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    IconButton(onClick = { factSeed += 13 }, modifier = Modifier.height(24.dp)) {
                        Icon(Icons.Outlined.Refresh, "Другой факт")
                    }
                }
                Text(fact, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 6.dp))
                val label = if (target.startsWith("cuisine:")) vm.content.cuisine(target.removePrefix("cuisine:"))?.let { "${it.flag} ${it.name} кухня" }
                else if (target.startsWith("article:")) vm.knowledge.articles.firstOrNull { it.id == target.removePrefix("article:") }?.let { "${it.emoji} ${it.title}" }
                else recipes.firstOrNull { it.id == target }?.title
                if (label != null) Text(
                    "→ $label", color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp).clickable {
                        when {
                            target.startsWith("cuisine:") -> nav.cuisine(target.removePrefix("cuisine:"))
                            target.startsWith("article:") -> nav.article(target.removePrefix("article:"))
                            else -> nav.recipe(target)
                        }
                    },
                )
            }
        }

        if (profile.filled) item {
            val t = HealthCalc.targets(profile)
            val eaten = diary.sumOf { it.kcal }
            Card(
                onClick = { nav.tab("health") },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("Сегодня", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Съедено ${eaten.roundToInt()} из ${t.kcal} ккал · осталось ${(t.kcal - eaten).roundToInt().coerceAtLeast(0)}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        item {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickAction("🗓️", "Меню на день", Modifier.weight(1f)) { nav.menu() }
                QuickAction("🧊", "Что в холодильнике", Modifier.weight(1f)) { nav.tab("fridge") }
                QuickAction("✍️", "Свой рецепт", Modifier.weight(1f)) { nav.edit() }
            }
            Row(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickAction("📜", "История кухонь", Modifier.weight(1f)) { nav.history() }
                QuickAction("🛠️", "Лайфхаки", Modifier.weight(1f)) { nav.tips() }
                QuickAction("🛒", "Покупки", Modifier.weight(1f)) { nav.shopping() }
            }
        }

        item {
            val k = vm.knowledge
            var tipSeed by rememberSaveable { mutableIntStateOf(dayIndex) }
            val tip = k.tips[Math.floorMod(tipSeed * 31, k.tips.size)]
            InfoCard(container = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Row {
                    Text("🛠️ Лайфхак дня", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    IconButton(onClick = { tipSeed += 1 }, modifier = Modifier.height(24.dp)) { Icon(Icons.Outlined.Refresh, "Другой совет") }
                }
                Text(tip.t, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
                Text(
                    "→ Все ${k.tips.size} советов", color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp).clickable { nav.tips(tip.c) },
                )
            }
        }

        if (dishOfDay != null) item {
            SectionTitle("Блюдо дня")
            Card(
                onClick = { nav.recipe(dishOfDay.id) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            ) {
                Row(Modifier.padding(16.dp)) {
                    Text(dishOfDay.cuisine?.flag ?: "🍽️", fontSize = 44.sp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(dishOfDay.title, style = MaterialTheme.typography.titleLarge)
                        Text(dishOfDay.about, style = MaterialTheme.typography.bodyMedium, maxLines = 3)
                    }
                }
            }
        }

        item {
            SectionTitle("Что приготовить")
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Course.entries.filter { c -> recipes.any { it.course == c } }) { c ->
                    AssistChip(onClick = { nav.list("course", c.id, c.title) }, label = { Text("${c.emoji} ${c.title}") })
                }
            }
        }

        item {
            SectionTitle("Где готовим")
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Method.entries.filter { m -> recipes.any { m in it.methods } }) { m ->
                    AssistChip(onClick = { nav.list("method", m.id, m.title) }, label = { Text("${m.emoji} ${m.title}") })
                }
            }
        }

        item {
            SectionTitle("Кухни мира")
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(vm.content.cuisines) { c ->
                    Column(
                        Modifier.width(76.dp).clickable { nav.cuisine(c.id) },
                        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                    ) {
                        Text(c.flag, fontSize = 38.sp)
                        Text(c.name, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
            }
        }

        val old = recipes.filter { it.era == Era.OLD }
        if (old.isNotEmpty()) item {
            SectionTitle("Старинные рецепты")
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(old) { r -> RecipeTile(r, { nav.recipe(r.id) }) }
            }
        }
        val quick = recipes.filter { it.time <= 30 }.shuffled(kotlin.random.Random(dayIndex)).take(12)
        if (quick.isNotEmpty()) item {
            SectionTitle("Быстро, до 30 минут")
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(quick) { r -> RecipeTile(r, { nav.recipe(r.id) }) }
            }
        }
        val air = recipes.filter { Method.AIRFRYER in it.methods }
        if (air.isNotEmpty()) item {
            SectionTitle("В аэрогриле")
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(air) { r -> RecipeTile(r, { nav.recipe(r.id) }) }
            }
        }
    }
}

@Composable
private fun QuickAction(emoji: String, title: String, modifier: Modifier, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(12.dp).fillMaxWidth(), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
            Text(emoji, fontSize = 26.sp)
            Text(title, style = MaterialTheme.typography.labelMedium, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}
