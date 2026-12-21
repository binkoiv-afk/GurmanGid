package app.gurmangid.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.widget.Toast
import app.gurmangid.data.Nutrition
import app.gurmangid.data.Recipe
import app.gurmangid.data.RecipeLine
import app.gurmangid.domain.MenuPlanner
import app.gurmangid.domain.formatAmount
import app.gurmangid.domain.formatMeasure
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import app.gurmangid.ui.AppViewModel
import app.gurmangid.ui.Nav
import app.gurmangid.ui.components.BackBar
import app.gurmangid.ui.components.DishCover
import app.gurmangid.ui.components.InfoCard
import app.gurmangid.ui.components.NutritionRow
import app.gurmangid.ui.components.RecipeRow
import app.gurmangid.ui.components.SectionTitle
import app.gurmangid.ui.components.formatTime
import java.time.LocalTime
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecipeScreen(vm: AppViewModel, nav: Nav, id: String) {
    val recipes by vm.recipes.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val r = recipes.firstOrNull { it.id == id } ?: run {
        BackBar("Рецепт не найден", nav::back); return
    }
    val context = LocalContext.current

    var factor by rememberSaveable(id) { mutableDoubleStateOf(1.0) }
    var anchorKey by rememberSaveable(id) { mutableStateOf<String?>(null) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var editLine by remember { mutableStateOf<RecipeLine?>(null) }
    var showFolders by remember { mutableStateOf(false) }
    var showDiary by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var nutritionMode by rememberSaveable { mutableIntStateOf(0) } // 0 порция, 1 100 г, 2 всё блюдо
    var measures by rememberSaveable { mutableStateOf(false) } // false граммы, true ложки/стаканы/штуки
    fun amount(l: RecipeLine) = if (measures) formatMeasure(l.grams * factor, l.ingredient)
        else formatAmount(l.grams * factor, l.ingredient.pc, l.ingredient.pcName)

    val servings = r.servings * factor
    val family = r.family?.let { f -> recipes.filter { it.family == f && it.id != r.id } }.orEmpty()

    Column(Modifier.fillMaxSize()) {
        BackBar(r.title, nav::back) {
            IconButton(onClick = { vm.toggleFavorite(r.id) }) {
                if (r.id in favorites) Icon(Icons.Filled.Favorite, "Убрать из избранного", tint = MaterialTheme.colorScheme.primary)
                else Icon(Icons.Outlined.FavoriteBorder, "В избранное")
            }
            IconButton(onClick = { showFolders = true }) { Icon(Icons.Outlined.CreateNewFolder, "В папку") }
            IconButton(onClick = { menuOpen = true }) { Icon(Icons.Outlined.MoreVert, "Ещё") }
            DropdownMenu(menuOpen, { menuOpen = false }) {
                if (r.isUser) {
                    DropdownMenuItem({ Text("Редактировать") }, { menuOpen = false; nav.edit(id = r.id) })
                    DropdownMenuItem({ Text("Удалить") }, { menuOpen = false; confirmDelete = true })
                } else {
                    DropdownMenuItem({ Text("Сделать свою версию") }, { menuOpen = false; nav.edit(copyFrom = r.id) })
                }
            }
        }
        LazyColumn(contentPadding = PaddingValues(bottom = 32.dp)) {
            item {
                Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    DishCover(r, Modifier.size(84.dp), size = 84)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(r.title, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "${formatTime(r.time)} · ${"●".repeat(r.difficulty)}${"○".repeat(3 - r.difficulty)} сложность",
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                FlowRow(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    r.cuisine?.let { c -> AssistChip({ nav.cuisine(c.id) }, { Text("${c.flag} ${c.name}") }) }
                    AssistChip({ nav.list("course", r.course.id, r.course.title) }, { Text("${r.course.emoji} ${r.course.title}") })
                    AssistChip({ nav.list("era", r.era.id, r.era.title) }, { Text(r.era.title) })
                    r.methods.forEach { m -> AssistChip({ nav.list("method", m.id, m.title) }, { Text("${m.emoji} ${m.title}") }) }
                    r.diets.forEach { d -> AssistChip({ nav.list("diet", d.id, d.title) }, { Text("✓ ${d.title}") }) }
                }
                if (r.about.isNotBlank()) Text(r.about, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 16.dp))
                airfryerHint(r)?.let { hint -> InfoCard { Text(hint, style = MaterialTheme.typography.bodyMedium) } }
                Spacer(Modifier.height(8.dp))
                SecondaryTabRow(selectedTabIndex = tab) {
                    listOf("Рецепт", "История", "Вариации (${family.size})").forEachIndexed { i, t ->
                        Tab(tab == i, { tab = i }, text = { Text(t, maxLines = 1) })
                    }
                }
            }

            when (tab) {
                0 -> {
                    item {
                        // Порции
                        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Порций", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            FilledTonalIconButton(onClick = {
                                val s = (servings.roundToInt() - 1).coerceAtLeast(1)
                                factor = s.toDouble() / r.servings; anchorKey = null
                            }) { Icon(Icons.Outlined.Remove, "Меньше") }
                            Text(
                                if (servings % 1.0 < 0.05) servings.roundToInt().toString() else String.format("%.1f", servings),
                                style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 16.dp),
                            )
                            FilledTonalIconButton(onClick = {
                                val s = servings.roundToInt() + 1
                                factor = s.toDouble() / r.servings; anchorKey = null
                            }) { Icon(Icons.Outlined.Add, "Больше") }
                        }
                        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                            SegmentedButton(!measures, { measures = false }, SegmentedButtonDefaults.itemShape(0, 2)) { Text("Граммы") }
                            SegmentedButton(measures, { measures = true }, SegmentedButtonDefaults.itemShape(1, 2)) { Text("Ложки, стаканы, шт") }
                        }
                        if (factor != 1.0) {
                            InfoCard {
                                val anchor = r.lines.firstOrNull { it.key == anchorKey }
                                Text(
                                    if (anchor != null) "Пересчитано под «${anchor.ingredient.n}»: ${formatAmount(anchor.grams * factor, anchor.ingredient.pc, anchor.ingredient.pcName)}. Все продукты изменены в той же пропорции (×${String.format("%.2f", factor)})."
                                    else "Рецепт пересчитан: ×${String.format("%.2f", factor)} от исходного.",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                TextButton(onClick = { factor = 1.0; anchorKey = null }) { Text("Вернуть исходные граммы") }
                            }
                        } else {
                            Text(
                                "Нажмите на продукт, чтобы указать, сколько его у вас есть: рецепт пересчитается.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }
                    items(r.lines) { line ->
                        Row(
                            Modifier.fillMaxWidth().clickable(enabled = line.grams > 0) { editLine = line }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(line.ingredient.n, style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (line.key == anchorKey) FontWeight.Bold else FontWeight.Normal)
                                if (!line.note.isNullOrBlank()) Text(line.note, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                amount(line),
                                style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold,
                                color = if (line.key == anchorKey) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.surfaceVariant)
                    }
                    item {
                        SectionTitle("Пищевая ценность")
                        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Порция", "100 г", "Всё блюдо").forEachIndexed { i, t ->
                                FilterChip(nutritionMode == i, { nutritionMode = i }, { Text(t) })
                            }
                        }
                        val total = r.total * factor
                        val n = when (nutritionMode) {
                            0 -> r.perServing
                            1 -> r.total.per100()
                            else -> total
                        }
                        Surface(
                            Modifier.fillMaxWidth().padding(16.dp),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            Column(Modifier.padding(vertical = 14.dp)) {
                                NutritionRow(n)
                                Text(
                                    when (nutritionMode) {
                                        0 -> "Порция ≈ ${r.perServing.grams.roundToInt()} г (сырые продукты)"
                                        1 -> "На 100 г сырых продуктов"
                                        else -> "Всего ≈ ${total.grams.roundToInt()} г продуктов"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 8.dp).align(Alignment.CenterHorizontally),
                                )
                            }
                        }
                        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button({ nav.cook(r.id, factor) }, Modifier.weight(1f)) { Text("👨‍🍳 Готовить") }
                            FilledTonalButton({ showDiary = true }, Modifier.weight(1f)) { Text("📒 Я это съел") }
                        }
                        OutlinedButton(
                            {
                                vm.addToShopping(r, factor)
                                Toast.makeText(context, "Продукты добавлены в список покупок", Toast.LENGTH_SHORT).show()
                            },
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        ) { Text("🛒 В список покупок") }
                        SectionTitle("Приготовление")
                    }
                    items(r.steps.size) { i ->
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp)) {
                                Text("${i + 1}", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 3.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(r.steps[i], style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
                1 -> item {
                    if (r.history.isNotBlank()) {
                        SectionTitle("📜 История блюда")
                        Text(r.history, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 16.dp))
                    }
                    if (r.facts.isNotEmpty()) {
                        SectionTitle("💡 Знаете ли вы?")
                        r.facts.forEach { f -> InfoCard { Text(f, style = MaterialTheme.typography.bodyMedium) } }
                    }
                    r.cuisine?.let { c ->
                        SectionTitle("${c.flag} О кухне: ${c.name}")
                        Text(c.about, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 16.dp))
                        TextButton({ nav.cuisine(c.id) }, Modifier.padding(horizontal = 8.dp)) { Text("Все блюда этой кухни →") }
                    }
                    if (r.history.isBlank() && r.facts.isEmpty() && r.cuisine == null) {
                        Text("Здесь пока пусто.", modifier = Modifier.padding(16.dp))
                    }
                }
                else -> {
                    if (family.isEmpty()) item {
                        Text("Других вариантов этого блюда в базе пока нет.", modifier = Modifier.padding(16.dp))
                    } else item {
                        Text(
                            "Это блюдо готовят по-разному: в разные эпохи, в разных регионах и странах.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                    items(family, key = { it.id }) { f ->
                        RecipeRow(f, f.id in favorites, { nav.recipe(f.id) }, { vm.toggleFavorite(f.id) }, extra = f.era.title)
                    }
                }
            }
        }
    }

    editLine?.let { line ->
        ScaleDialog(line, factor, onDismiss = { editLine = null }) { newGrams ->
            factor = newGrams / line.grams
            anchorKey = line.key
            editLine = null
        }
    }
    if (showFolders) FolderPicker(vm, r.id) { showFolders = false }
    if (showDiary) AddToDiaryDialog(r, onDismiss = { showDiary = false }) { portions, meal ->
        val n = r.perServing * portions
        vm.addToDiary(r.title, r.id, n, meal)
        Toast.makeText(context, "Добавлено в дневник: ${n.kcal.roundToInt()} ккал", Toast.LENGTH_SHORT).show()
        showDiary = false
    }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Удалить рецепт?") },
        text = { Text("«${r.title}» будет удалён без возможности восстановления.") },
        confirmButton = { TextButton({ vm.deleteRecipe(r.id); confirmDelete = false; nav.back() }) { Text("Удалить") } },
        dismissButton = { TextButton({ confirmDelete = false }) { Text("Отмена") } },
    )
}

@Composable
private fun ScaleDialog(line: RecipeLine, factor: Double, onDismiss: () -> Unit, onApply: (Double) -> Unit) {
    val pc = line.ingredient.pc
    var usePieces by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf((line.grams * factor).roundToInt().toString()) }
    val value = text.replace(',', '.').toDoubleOrNull()
    val grams = value?.let { if (usePieces && pc != null) it * pc else it }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Сколько у вас: ${line.ingredient.n.lowercase()}?") },
        text = {
            Column {
                Text("В рецепте: ${formatAmount(line.grams, pc, line.ingredient.pcName)}. Остальные продукты пересчитаются в той же пропорции.")
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = text, onValueChange = { text = it },
                    label = { Text(if (usePieces) line.ingredient.pcName else "граммы") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
                if (pc != null) Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(usePieces, {
                        usePieces = it
                        val v = text.replace(',', '.').toDoubleOrNull()
                        if (v != null) text = if (it) String.format("%.1f", v / pc).removeSuffix(",0").removeSuffix(".0") else (v * pc).roundToInt().toString()
                    })
                    Text("Указать в штуках (${line.ingredient.pcName})")
                }
                if (grams != null && grams > 0) Text(
                    "Пропорция: ×${String.format("%.2f", grams / line.grams)}",
                    color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 6.dp),
                )
            }
        },
        confirmButton = { TextButton(enabled = grams != null && grams > 0, onClick = { onApply(grams!!) }) { Text("Пересчитать") } },
        dismissButton = { TextButton(onDismiss) { Text("Отмена") } },
    )
}

fun defaultMeal(): String {
    val h = LocalTime.now().hour
    return when {
        h < 11 -> "breakfast"
        h < 16 -> "lunch"
        h < 18 -> "snack"
        else -> "dinner"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddToDiaryDialog(r: Recipe, onDismiss: () -> Unit, onAdd: (Double, String) -> Unit) {
    var portions by remember { mutableDoubleStateOf(1.0) }
    var meal by remember { mutableStateOf(defaultMeal()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Добавить в дневник") },
        text = {
            Column {
                Text(r.title, style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                    Text("Порций:", modifier = Modifier.weight(1f))
                    IconButton({ portions = (portions - 0.25).coerceAtLeast(0.25) }) { Icon(Icons.Outlined.Remove, "Меньше") }
                    Text(String.format("%.2f", portions).trimEnd('0').trimEnd(',', '.'), fontSize = 18.sp)
                    IconButton({ portions += 0.25 }) { Icon(Icons.Outlined.Add, "Больше") }
                }
                Text("≈ ${(r.perServing.grams * portions).roundToInt()} г · ${(r.perServing.kcal * portions).roundToInt()} ккал")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 8.dp)) {
                    MenuPlanner.meals.forEach { (id, title) -> FilterChip(meal == id, { meal = id }, { Text(title) }) }
                }
            }
        },
        confirmButton = { TextButton({ onAdd(portions, meal) }) { Text("Добавить") } },
        dismissButton = { TextButton(onDismiss) { Text("Отмена") } },
    )
}

@Composable
fun FolderPicker(vm: AppViewModel, recipeId: String, onDismiss: () -> Unit) {
    val folders by vm.folders.collectAsStateWithLifecycle()
    val items by vm.folderItems.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    var newName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Сохранить в папки") },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(recipeId in favorites, { vm.toggleFavorite(recipeId) })
                    Text("❤️ Избранное")
                }
                folders.forEach { f ->
                    val inside = items.any { it.folderId == f.id && it.recipeId == recipeId }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(inside, { vm.setInFolder(f.id, recipeId, it) })
                        Text("${f.emoji} ${f.name}")
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    newName, { newName = it }, singleLine = true,
                    label = { Text("Новая папка") },
                    placeholder = { Text("Например: Праздничный стол") },
                    trailingIcon = {
                        IconButton(enabled = newName.isNotBlank(), onClick = {
                            vm.createFolder(newName, "📁", thenAdd = recipeId); newName = ""
                        }) { Icon(Icons.Outlined.Add, "Создать") }
                    },
                )
            }
        },
        confirmButton = { TextButton(onDismiss) { Text("Готово") } },
    )
}


/** Подсказка, как приготовить духовочное или жареное блюдо в аэрогриле. */
fun airfryerHint(r: Recipe): String? {
    if (app.gurmangid.data.Method.AIRFRYER in r.methods) return null
    return when {
        app.gurmangid.data.Method.OVEN in r.methods ->
            "🌀 В аэрогриле: температура на 20 °C ниже, чем в духовке, время на 20–25 % меньше. Выпечку ставьте в форме, которая помещается в чашу, и проверяйте шпажкой на 5 минут раньше."
        app.gurmangid.data.Method.PAN in r.methods && r.course in setOf(app.gurmangid.data.Course.MAIN, app.gurmangid.data.Course.SIDE, app.gurmangid.data.Course.APPETIZER) ->
            "🌀 Можно без сковороды: сбрызните маслом и готовьте в аэрогриле в один слой при 180–200 °C, переворачивая на середине. Масла уйдёт в 3–4 раза меньше."
        else -> null
    }
}
