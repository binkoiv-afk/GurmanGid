package app.gurmangid.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.gurmangid.data.Course
import app.gurmangid.data.Diet
import app.gurmangid.data.Era
import app.gurmangid.data.Method
import app.gurmangid.ui.AppViewModel
import app.gurmangid.ui.Nav
import app.gurmangid.ui.components.TitleBar

@Composable
fun CatalogScreen(vm: AppViewModel, nav: Nav) {
    val recipes by vm.recipes.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("Страны", "Блюда", "Где готовить", "Диеты", "Эпоха")

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TitleBar("Каталог")
        ScrollableTabRow(selectedTabIndex = tab, edgePadding = 16.dp) {
            tabs.forEachIndexed { i, t -> Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t) }) }
        }
        LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
            item {
                CatalogRow("🔎", "Все рецепты: ${recipes.size}", "Сортировка и фильтры по времени, калориям, белку, продуктам, кухне, источнику…") {
                    nav.list("all", "all", "Все рецепты")
                }
            }
            when (tab) {
                0 -> {
                    vm.content.cuisines.groupBy { it.region }.forEach { (region, list) ->
                        item {
                            Text(region, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 4.dp))
                        }
                        items(list) { c ->
                            val count = recipes.count { it.cuisine?.id == c.id }
                            CatalogRow(c.flag, "${c.name} кухня", "$count рецептов · ${c.about.take(80)}…") { nav.cuisine(c.id) }
                        }
                    }
                }
                1 -> items(Course.entries) { c ->
                    CatalogRow(c.emoji, c.title, "${recipes.count { it.course == c }} рецептов") { nav.list("course", c.id, c.title) }
                }
                2 -> items(Method.entries) { m ->
                    CatalogRow(m.emoji, m.title, "${recipes.count { m in it.methods }} рецептов") { nav.list("method", m.id, m.title) }
                }
                3 -> {
                    item {
                        Text(
                            "Подборки помогают выбрать блюда, но не заменяют рекомендации врача.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    }
                    items(Diet.entries) { d ->
                        CatalogRow("🥦", d.title, "${d.hint} · ${recipes.count { d in it.diets }} рецептов") { nav.list("diet", d.id, d.title) }
                    }
                }
                else -> items(Era.entries) { e ->
                    val hint = when (e) {
                        Era.OLD -> "Как готовили в XVIII–XIX веках и раньше"
                        Era.CLASSIC -> "Канонические версии, которые знают все"
                        Era.MODERN -> "Новые прочтения, лёгкие и быстрые версии"
                    }
                    CatalogRow(if (e == Era.OLD) "📜" else if (e == Era.CLASSIC) "📖" else "✨", e.title, "$hint · ${recipes.count { it.era == e }}") {
                        nav.list("era", e.id, e.title)
                    }
                }
            }
        }
    }
}

@Composable
fun CatalogRow(emoji: String, title: String, subtitle: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, fontSize = 30.sp)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            }
        }
    }
}
