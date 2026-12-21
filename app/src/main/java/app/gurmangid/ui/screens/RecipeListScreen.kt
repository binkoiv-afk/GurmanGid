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
    var courseFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var sort by rememberSaveable { mutableStateOf("default") }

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
    val filtered = base.filter { courseFilter == null || it.course.id == courseFilter }.let { l ->
        when (sort) {
            "time" -> l.sortedBy { it.time }
            "kcal" -> l.sortedBy { it.perServing.kcal }
            else -> l
        }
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
                    item { FilterChip(sort == "time", { sort = if (sort == "time") "default" else "time" }, { Text("⏱ Быстрее") }) }
                    item { FilterChip(sort == "kcal", { sort = if (sort == "kcal") "default" else "kcal" }, { Text("🔥 Легче") }) }
                    if (courses.size > 1 && type != "course") items(courses) { c ->
                        FilterChip(courseFilter == c.id, { courseFilter = if (courseFilter == c.id) null else c.id }, { Text("${c.emoji} ${c.title}") })
                    }
                }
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
