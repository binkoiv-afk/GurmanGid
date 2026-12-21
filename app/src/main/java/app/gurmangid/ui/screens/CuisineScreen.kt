package app.gurmangid.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.gurmangid.ui.AppViewModel
import app.gurmangid.ui.Nav
import app.gurmangid.ui.components.BackBar
import app.gurmangid.ui.components.InfoCard
import app.gurmangid.ui.components.RecipeRow
import app.gurmangid.ui.components.SectionTitle

@Composable
fun CuisineScreen(vm: AppViewModel, nav: Nav, id: String) {
    val c = vm.content.cuisine(id) ?: return
    val recipes by vm.recipes.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val list = recipes.filter { it.cuisine?.id == id }

    Column(Modifier.fillMaxSize()) {
        BackBar("${c.name} кухня", nav::back)
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    Text(c.flag, fontSize = 56.sp)
                    Text(c.region, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text(c.about, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 8.dp))
                }
            }
            if (c.facts.isNotEmpty()) item {
                SectionTitle("Интересные факты")
                c.facts.forEach { f -> InfoCard { Text("💡 $f", style = MaterialTheme.typography.bodyMedium) } }
            }
            list.groupBy { it.course }.toSortedMap().forEach { (course, rs) ->
                item { SectionTitle("${course.emoji} ${course.title}") }
                items(rs, key = { it.id }) { r -> RecipeRow(r, r.id in favorites, { nav.recipe(r.id) }, { vm.toggleFavorite(r.id) }) }
            }
        }
    }
}
