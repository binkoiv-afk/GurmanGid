package app.gurmangid.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.gurmangid.ui.AppViewModel
import app.gurmangid.ui.Nav
import app.gurmangid.ui.components.BackBar
import app.gurmangid.ui.components.InfoCard
import app.gurmangid.ui.components.SectionTitle

/** Кухонные лайфхаки: разделы, поиск. */
@Composable
fun TipsScreen(vm: AppViewModel, nav: Nav, initialCategory: Int) {
    val k = vm.knowledge
    var cat by rememberSaveable { mutableIntStateOf(initialCategory) }
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(cat, query) {
        val words = query.trim().lowercase().split(" ").filter { it.length > 1 }.map { it.take(5) }
        k.tips.filter { t -> (cat < 0 || t.c == cat) && words.all { w -> t.t.lowercase().contains(w) } }
    }
    Scaffold(topBar = { BackBar("Кухонные лайфхаки", nav::back) }) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                OutlinedTextField(
                    query, { query = it }, Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    placeholder = { Text("Поиск: рис, тесто, аэрогриль…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, null) }, singleLine = true,
                    shape = MaterialTheme.shapes.extraLarge,
                )
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    item { FilterChip(cat < 0, { cat = -1 }, { Text("Все ${k.tips.size}") }) }
                    items(k.categories) { c -> FilterChip(cat == c.id, { cat = if (cat == c.id) -1 else c.id }, { Text("${c.emoji} ${c.name}") }) }
                }
            }
            if (shown.isEmpty()) item {
                Text("Ничего не нашлось", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(shown) { t ->
                InfoCard(container = MaterialTheme.colorScheme.surfaceContainer) {
                    if (cat < 0) k.category(t.c)?.let { c ->
                        Text("${c.emoji} ${c.name}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Text(t.t, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

/** Список статей «История кухонь мира», сгруппированный по разделам. */
@Composable
fun HistoryScreen(vm: AppViewModel, nav: Nav) {
    val groups = vm.knowledge.articles.groupBy { it.group }
    Scaffold(topBar = { BackBar("История кухонь мира", nav::back) }) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Text(
                    "Как появились блюда, откуда пришли продукты и как кухни разных народов переплелись между собой.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            groups.forEach { (group, list) ->
                item { SectionTitle(group) }
                items(list) { a ->
                    Card(onClick = { nav.article(a.id) }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                        Row(Modifier.padding(14.dp)) {
                            Text(a.emoji, fontSize = 30.sp)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(a.title, style = MaterialTheme.typography.titleMedium)
                                Text(a.text.first(), style = MaterialTheme.typography.bodySmall, maxLines = 2,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ArticleScreen(vm: AppViewModel, nav: Nav, id: String) {
    val k = vm.knowledge
    val a = k.article(id) ?: return
    val idx = k.articles.indexOf(a)
    Scaffold(topBar = { BackBar(a.title, nav::back) }) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(bottom = 24.dp)) {
            item { Text("${a.emoji}  ${a.title}", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(16.dp)) }
            items(a.text) { p ->
                Text(p, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
            }
            if (a.facts.isNotEmpty()) item { SectionTitle("Знаете ли вы?") }
            items(a.facts) { f -> InfoCard { Text("💡 $f", style = MaterialTheme.typography.bodyMedium) } }
            k.articles.getOrNull(idx + 1)?.let { next ->
                item {
                    SectionTitle("Читать дальше")
                    Card(onClick = { nav.article(next.id) }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        Text("${next.emoji}  ${next.title}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(14.dp))
                    }
                }
            }
        }
    }
}
