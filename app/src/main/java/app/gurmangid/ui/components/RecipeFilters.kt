package app.gurmangid.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.gurmangid.data.Course
import app.gurmangid.data.Cuisine
import app.gurmangid.data.Diet
import app.gurmangid.data.Era
import app.gurmangid.data.Method
import app.gurmangid.data.Recipe
import kotlin.random.Random

/** Сортировка списка рецептов. */
enum class SortBy(val title: String) {
    DEFAULT("Как есть"), NAME("По названию А–Я"), FAST("Быстрее"), SLOW("Дольше, томлёные"), LIGHT("Меньше калорий"),
    HEAVY("Сытнее"), PROTEIN("Больше белка"), LOW_CARB("Меньше углеводов"), LOW_FAT("Меньше жиров"), LOW_SUGAR("Меньше сахара"),
    FEW_ING("Меньше продуктов"), EASY("Проще"), RANDOM("Вперемешку");
}

/** Основной продукт блюда: по самому тяжёлому продукту, кроме воды, соли и специй. */
enum class MainProduct(val title: String, val cats: Set<String>) {
    MEAT("🥩 Мясо и птица", setOf("meat")), FISH("🐟 Рыба и морепродукты", setOf("fish")), DAIRY("🧀 Молочное и творог", setOf("dairy")),
    EGG("🥚 Яйца", setOf("egg")), GRAIN("🌾 Крупы, мука, макароны", setOf("grain")), VEG("🥕 Овощи и грибы", setOf("veg")),
    FRUIT("🍎 Фрукты и ягоды", setOf("fruit")), NUT("🥜 Орехи и бобовые", setOf("nut", "legume")), SWEET("🍯 Сладкое", setOf("sweet"));
}

enum class Source(val title: String) {
    CURATED("Авторские ГурманГида"), BOOKS("Из кулинарных книг"), OLD("Старинные книги"), WIKI("Викиучебник"), MINE("Мои рецепты");
}

/** Все фильтры списка. Пустое множество = без ограничения. */
data class RecipeFilter(
    val sort: SortBy = SortBy.DEFAULT,
    val cuisines: Set<String> = emptySet(),
    val courses: Set<String> = emptySet(),
    val methods: Set<String> = emptySet(),
    val eras: Set<String> = emptySet(),
    val diets: Set<String> = emptySet(),
    val products: Set<MainProduct> = emptySet(),
    val sources: Set<Source> = emptySet(),
    val maxTime: Int? = null,
    val maxKcal: Int? = null,
    val minProtein: Int? = null,
    val maxIngredients: Int? = null,
    val difficulty: Int? = null,
    val withText: String = "",
    val withoutText: String = "",
    val onlyFromPantry: Boolean = false,
    val seed: Int = 0,
) {
    val activeCount: Int
        get() = listOf(cuisines.isNotEmpty(), courses.isNotEmpty(), methods.isNotEmpty(), eras.isNotEmpty(), diets.isNotEmpty(),
            products.isNotEmpty(), sources.isNotEmpty(), maxTime != null, maxKcal != null, minProtein != null, maxIngredients != null,
            difficulty != null, withText.isNotBlank(), withoutText.isNotBlank(), onlyFromPantry).count { it }
}

private fun norm(s: String) = s.lowercase().replace('ё', 'е')
private fun words(s: String) = norm(s).split(',', ' ', ';').map { it.trim() }.filter { it.length >= 3 }.map { if (it.length > 5) it.dropLast(2) else it }

fun Recipe.source(): Source = when {
    isUser -> Source.MINE
    !isImported -> Source.CURATED
    id.startsWith("ru_b") -> Source.BOOKS
    id.startsWith("bk_") || id.startsWith("ru_mol") || era == Era.OLD -> Source.OLD
    else -> Source.WIKI
}

fun Recipe.mainProduct(): MainProduct? {
    val l = lines.filter { !it.ingredient.st && it.ingredient.cat !in setOf("spice", "oil", "drink", "other") }.maxByOrNull { it.grams } ?: return null
    return MainProduct.entries.firstOrNull { l.ingredient.cat in it.cats }
}

/** Применяет фильтры и сортировку. pantry — продукты из «холодильника». */
fun applyFilter(list: List<Recipe>, f: RecipeFilter, pantry: Set<String> = emptySet()): List<Recipe> {
    val with = words(f.withText)
    val without = words(f.withoutText)
    val res = list.filter { r ->
        (f.cuisines.isEmpty() || r.cuisine?.id in f.cuisines) &&
            (f.courses.isEmpty() || r.course.id in f.courses) &&
            (f.methods.isEmpty() || r.methods.any { it.id in f.methods }) &&
            (f.eras.isEmpty() || r.era.id in f.eras) &&
            (f.diets.isEmpty() || f.diets.all { d -> r.diets.any { it.id == d } }) &&
            (f.products.isEmpty() || r.mainProduct() in f.products) &&
            (f.sources.isEmpty() || r.source() in f.sources) &&
            (f.maxTime == null || r.time <= f.maxTime) &&
            (f.maxKcal == null || r.perServing.kcal <= f.maxKcal) &&
            (f.minProtein == null || r.perServing.protein >= f.minProtein) &&
            (f.maxIngredients == null || r.lines.count { !it.ingredient.st } <= f.maxIngredients) &&
            (f.difficulty == null || r.difficulty == f.difficulty) &&
            (with.isEmpty() || norm(r.lines.joinToString(" ") { it.ingredient.n + " " + (it.note ?: "") }).let { h -> with.all { it in h } }) &&
            (without.isEmpty() || norm(r.lines.joinToString(" ") { it.ingredient.n }).let { h -> without.none { it in h } }) &&
            (!f.onlyFromPantry || r.lines.all { it.ingredient.st || it.ingredient.cat == "spice" || it.key in pantry })
    }
    return when (f.sort) {
        SortBy.DEFAULT -> res
        SortBy.NAME -> res.sortedBy { norm(it.title) }
        SortBy.FAST -> res.sortedBy { it.time }
        SortBy.SLOW -> res.sortedByDescending { it.time }
        SortBy.LIGHT -> res.sortedBy { it.perServing.kcal }
        SortBy.HEAVY -> res.sortedByDescending { it.perServing.kcal }
        SortBy.PROTEIN -> res.sortedByDescending { it.perServing.protein }
        SortBy.LOW_CARB -> res.sortedBy { it.perServing.carbs }
        SortBy.LOW_FAT -> res.sortedBy { it.perServing.fat }
        SortBy.LOW_SUGAR -> res.sortedBy { it.perServing.sugar }
        SortBy.FEW_ING -> res.sortedBy { r -> r.lines.count { !it.ingredient.st } }
        SortBy.EASY -> res.sortedWith(compareBy({ it.difficulty }, { it.time }))
        SortBy.RANDOM -> res.shuffled(Random(f.seed))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 14.dp, bottom = 4.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { content() }
}

private fun <T> Set<T>.toggle(x: T) = if (x in this) this - x else this + x

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterSheet(
    f: RecipeFilter,
    cuisines: List<Cuisine>,
    hide: Set<String> = emptySet(),
    count: Int,
    onChange: (RecipeFilter) -> Unit,
    onClose: () -> Unit,
) {
    androidx.activity.compose.BackHandler(onBack = onClose)
    androidx.compose.material3.Surface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Group("Сортировка") {
                SortBy.entries.forEach { s -> FilterChip(f.sort == s, { onChange(f.copy(sort = s, seed = Random.nextInt())) }, { Text(s.title) }) }
            }
            Group("Время готовки") {
                listOf(15, 30, 45, 60, 120).forEach { t -> FilterChip(f.maxTime == t, { onChange(f.copy(maxTime = if (f.maxTime == t) null else t)) }, { Text(if (t < 60) "до $t мин" else "до ${t / 60} ч") }) }
            }
            Group("Калорий на порцию") {
                listOf(150, 250, 400, 600).forEach { k -> FilterChip(f.maxKcal == k, { onChange(f.copy(maxKcal = if (f.maxKcal == k) null else k)) }, { Text("до $k ккал") }) }
            }
            Group("Белка на порцию") {
                listOf(15, 25, 35).forEach { p -> FilterChip(f.minProtein == p, { onChange(f.copy(minProtein = if (f.minProtein == p) null else p)) }, { Text("от $p г") }) }
            }
            Group("Сколько продуктов") {
                listOf(3, 5, 8, 12).forEach { n -> FilterChip(f.maxIngredients == n, { onChange(f.copy(maxIngredients = if (f.maxIngredients == n) null else n)) }, { Text("до $n") }) }
            }
            Group("Сложность") {
                listOf(1 to "Легко", 2 to "Средне", 3 to "Сложно").forEach { (d, t) -> FilterChip(f.difficulty == d, { onChange(f.copy(difficulty = if (f.difficulty == d) null else d)) }, { Text(t) }) }
            }
            Group("Основной продукт") {
                MainProduct.entries.forEach { p -> FilterChip(p in f.products, { onChange(f.copy(products = f.products.toggle(p))) }, { Text(p.title) }) }
            }
            Text("Продукты", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 14.dp))
            OutlinedTextField(f.withText, { onChange(f.copy(withText = it)) }, Modifier.fillMaxWidth(), label = { Text("Есть в составе (через запятую)") }, singleLine = true)
            OutlinedTextField(f.withoutText, { onChange(f.copy(withoutText = it)) }, Modifier.fillMaxWidth(), label = { Text("Без этих продуктов (лук, грибы…)") }, singleLine = true)
            FlowRow(Modifier.padding(top = 6.dp)) {
                FilterChip(f.onlyFromPantry, { onChange(f.copy(onlyFromPantry = !f.onlyFromPantry)) }, { Text("🧊 Только из того, что есть в холодильнике") })
            }
            if ("course" !in hide) Group("Тип блюда") {
                Course.entries.forEach { c -> FilterChip(c.id in f.courses, { onChange(f.copy(courses = f.courses.toggle(c.id))) }, { Text("${c.emoji} ${c.title}") }) }
            }
            if ("method" !in hide) Group("Где готовить") {
                Method.entries.forEach { m -> FilterChip(m.id in f.methods, { onChange(f.copy(methods = f.methods.toggle(m.id))) }, { Text("${m.emoji} ${m.title}") }) }
            }
            if ("diet" !in hide) Group("Диета (все выбранные сразу)") {
                Diet.entries.forEach { d -> FilterChip(d.id in f.diets, { onChange(f.copy(diets = f.diets.toggle(d.id))) }, { Text(d.title) }) }
            }
            if ("era" !in hide) Group("Эпоха") {
                Era.entries.forEach { e -> FilterChip(e.id in f.eras, { onChange(f.copy(eras = f.eras.toggle(e.id))) }, { Text(e.title) }) }
            }
            Group("Источник") {
                Source.entries.forEach { s -> FilterChip(s in f.sources, { onChange(f.copy(sources = f.sources.toggle(s))) }, { Text(s.title) }) }
            }
            if ("cuisine" !in hide) Group("Кухня") {
                cuisines.forEach { c -> FilterChip(c.id in f.cuisines, { onChange(f.copy(cuisines = f.cuisines.toggle(c.id))) }, { Text("${c.flag} ${c.name}") }) }
            }
            androidx.compose.foundation.layout.Spacer(Modifier.padding(8.dp))
        }
            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton({ onChange(RecipeFilter()) }, Modifier.weight(1f)) { Text("Сбросить") }
                Button(onClose, Modifier.weight(1f)) { Text("Показать $count") }
            }
        }
    }
}
