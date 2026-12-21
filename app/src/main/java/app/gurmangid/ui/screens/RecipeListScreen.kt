package app.gurmangid.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.gurmangid.data.Course
import app.gurmangid.data.Recipe
import app.gurmangid.ui.AppViewModel
import app.gurmangid.ui.Nav
import app.gurmangid.ui.components.BackBar
import app.gurmangid.ui.components.EmptyState
import app.gurmangid.ui.components.FilterSheet
import app.gurmangid.ui.components.RecipeFilter
import app.gurmangid.ui.components.SortBy
import app.gurmangid.ui.components.applyFilter
import androidx.compose.foundation.layout.padding
import app.gurmangid.ui.components.RecipeRow

/** Поиск: название, кухня, продукты, описание. Регистронезависимо, «ё» = «е». */
fun searchRecipes(all: List<Recipe>, q: String): List<Recipe> {
    fun norm(s: String) = s.lowercase().replace('ё', 'е')
    // Короткий «корень» слова, чтобы «борща» находило «борщ», а «курицей» — «курица».
    val stems = norm(q).split(' ', ',', '.').filter { it.length >= 2 }.map { if (it.length > 5) it.dropLast(2) else it }
    if (stems.isEmpty()) return all
    return all.mapNotNull { r ->
        val title = norm(r.title)
        val hay = norm(
            listOf(r.title, r.cuisine?.name.orEmpty(), r.about, r.course.title, r.lines.joinToString(" ") { it.ingredient.n })
                .joinToString(" "),
        )
        if (!stems.all { it in hay }) return@mapNotNull null
        r to stems.count { it in title }
    }.sortedByDescending { it.second }.map { it.first }
}

@Composable
fun RecipeListScreen(vm: AppViewModel, nav: Nav, type: String, value: String, title: String) {
    val recipes by vm.recipes.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val folderItems by vm.folderItems.collectAsStateWithLifecycle()
    val pantry by vm.pantry.collectAsStateWithLifecycle()
    var f by androidx.compose.runtime.remember { mutableStateOf(RecipeFilter()) }
    var showFilters by rememberSaveable { mutableStateOf(false) }

    val base = when (type) {
        "cuisine" -> recipes.filter { it.cuisine?.id == value }
        "course" -> recipes.filter { it.course.id == value }
        "method" -> recipes.filter { r -> r.methods.any { it.id == value } }
        "diet" -> recipes.filter { r -> r.diets.any { it.id == value } }
        "era" -> recipes.filter { it.era.id == value }
        "family" -> recipes.filter { it.family == value }
        "search" -> searchRecipes(recipes, value)
        "favorites" -> recipes.filter { it.id in favorites }
        "folder" -> folderItems.filter { it.folderId.toString() == value }.mapNotNull { i -> recipes.firstOrNull { it.id == i.recipeId } }
        "user" -> recipes.filter { it.isUser }
        else -> recipes
    }
    val courses = Course.entries.filter { c -> base.any { it.course == c } }
    val filtered = androidx.compose.runtime.remember(base, f, pantry) { applyFilter(base, f, pantry) }
    if (showFilters) {
        Column(Modifier.fillMaxSize()) {
            BackBar("Фильтры и сортировка", { showFilters = false })
            FilterSheet(f, vm.content.cuisines, hide = setOf(type), count = filtered.size, onChange = { f = it }, onClose = { showFilters = false })
        }
        return
    }

    Column(Modifier.fillMaxSize()) {
        val context = androidx.compose.ui.platform.LocalContext.current
        BackBar(title.ifBlank { "Рецепты" }, nav::back) {
            if ((type == "folder" || type == "favorites") && base.isNotEmpty()) {
                androidx.compose.material3.TextButton({
                    base.forEach { vm.addToShopping(it, 1.0) }
                    android.widget.Toast.makeText(context, "Продукты для ${base.size} блюд добавлены в список покупок", android.widget.Toast.LENGTH_LONG).show()
                }) { Text("🛒 Всё в покупки") }
            }
        }
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(f.activeCount > 0 || f.sort != SortBy.DEFAULT, { showFilters = true },
                            { Text("⚙ Фильтры" + (if (f.activeCount > 0) " (${f.activeCount})" else "") + " · " + f.sort.title) })
                    }
                    item { FilterChip(f.sort == SortBy.FAST, { f = f.copy(sort = if (f.sort == SortBy.FAST) SortBy.DEFAULT else SortBy.FAST) }, { Text("⏱ Быстрее") }) }
                    item { FilterChip(f.sort == SortBy.LIGHT, { f = f.copy(sort = if (f.sort == SortBy.LIGHT) SortBy.DEFAULT else SortBy.LIGHT) }, { Text("🔥 Легче") }) }
                    if (courses.size > 1 && type != "course") items(courses) { c ->
                        FilterChip(c.id in f.courses, { f = f.copy(courses = if (c.id in f.courses) f.courses - c.id else f.courses + c.id) }, { Text("${c.emoji} ${c.title}") })
                    }
                }
            }
            item {
                Text("Найдено: ${filtered.size}", style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, top = 6.dp))
            }
            if (filtered.isEmpty()) item {
                EmptyState("🍽️", "Ничего не нашлось", "Попробуйте другой запрос или уберите фильтры.")
            }
            items(filtered, key = { it.id }) { r ->
                RecipeRow(r, r.id in favorites, { nav.recipe(r.id) }, { vm.toggleFavorite(r.id) })
            }
        }
    }
}
