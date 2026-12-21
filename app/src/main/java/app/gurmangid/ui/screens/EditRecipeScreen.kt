package app.gurmangid.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.gurmangid.data.Course
import app.gurmangid.data.Era
import app.gurmangid.data.Ingredient
import app.gurmangid.data.Method
import app.gurmangid.data.RecipeJson
import app.gurmangid.domain.formatAmount
import app.gurmangid.ui.AppViewModel
import app.gurmangid.ui.Nav
import app.gurmangid.ui.components.BackBar
import app.gurmangid.ui.components.NutritionRow
import app.gurmangid.ui.components.SectionTitle
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlin.math.roundToInt

private data class EditLine(val key: String, val grams: Double, val note: String)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditRecipeScreen(vm: AppViewModel, nav: Nav, id: String?, copyFrom: String?) {
    val source = (id ?: copyFrom)?.let { vm.recipe(it) }
    val catalog = vm.content.ingredients
    val src = source?.source

    var title by remember { mutableStateOf(src?.title?.let { if (copyFrom != null) "$it (моя версия)" else it }.orEmpty()) }
    var cuisine by remember { mutableStateOf(src?.cuisine ?: "home") }
    var course by remember { mutableStateOf(Course.of(src?.course ?: "main")) }
    var methods by remember { mutableStateOf(src?.methods?.mapNotNull { Method.of(it) }?.toSet() ?: setOf(Method.STOVE)) }
    var era by remember { mutableStateOf(Era.of(src?.era ?: "modern")) }
    var servings by remember { mutableStateOf((src?.servings ?: 4).toString()) }
    var time by remember { mutableStateOf((src?.time ?: 45).toString()) }
    var about by remember { mutableStateOf(src?.about.orEmpty()) }
    var history by remember { mutableStateOf(src?.history.orEmpty()) }
    var facts by remember { mutableStateOf(src?.facts?.joinToString("\n").orEmpty()) }
    var steps by remember { mutableStateOf(src?.steps?.joinToString("\n").orEmpty()) }
    val custom = remember { androidx.compose.runtime.mutableStateMapOf<String, Ingredient>().apply { src?.custom?.let { putAll(it) } } }
    val lines = remember {
        mutableStateListOf<EditLine>().apply {
            source?.lines?.forEach { add(EditLine(it.key, it.grams, it.note.orEmpty())) }
        }
    }
    var adding by remember { mutableStateOf(false) }
    var showCustom by remember { mutableStateOf(false) }

    fun ing(key: String) = custom[key] ?: catalog[key]
    val servingsN = servings.toIntOrNull()?.coerceAtLeast(1) ?: 1
    val total = lines.fold(app.gurmangid.data.Nutrition()) { acc, l ->
        val i = ing(l.key) ?: return@fold acc
        val k = l.grams / 100
        acc + app.gurmangid.data.Nutrition(i.k * k, i.p * k, i.f * k, i.c * k, i.s * k, l.grams)
    }

    fun build(): RecipeJson = RecipeJson(
        id = id ?: vm.repo.newUserRecipeId(),
        title = title.trim(), cuisine = cuisine, course = course.id, methods = methods.map { it.id },
        era = era.id, family = src?.family, servings = servingsN, time = time.toIntOrNull() ?: 30,
        difficulty = src?.difficulty ?: 2, diets = src?.diets.orEmpty(),
        about = about.trim(), history = history.trim(),
        facts = facts.lines().map { it.trim() }.filter { it.isNotEmpty() },
        ing = lines.map { l ->
            JsonArray(listOfNotNull(JsonPrimitive(l.key), JsonPrimitive(l.grams), l.note.takeIf { it.isNotBlank() }?.let { JsonPrimitive(it) }))
        },
        steps = steps.lines().map { it.trim().replace(Regex("""^\d+[.)]\s*"""), "") }.filter { it.isNotEmpty() },
        custom = custom.filterKeys { k -> lines.any { it.key == k } },
    )

    Column(Modifier.fillMaxSize()) {
        BackBar(if (id != null) "Редактировать рецепт" else "Новый рецепт", nav::back)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            OutlinedTextField(title, { title = it }, label = { Text("Название блюда") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(about, { about = it }, label = { Text("Короткое описание") }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                OutlinedTextField(servings, { servings = it }, label = { Text("Порций") }, singleLine = true, modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(time, { time = it }, label = { Text("Время, мин") }, singleLine = true, modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
            Text("Тип блюда", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 12.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Course.entries.forEach { c -> FilterChip(course == c, { course = c }, { Text("${c.emoji} ${c.title}") }) }
            }
            Text("Где готовить", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 12.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Method.entries.forEach { m -> FilterChip(m in methods, { methods = if (m in methods) methods - m else methods + m }, { Text("${m.emoji} ${m.title}") }) }
            }
            Text("Кухня", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 12.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(cuisine == "home", { cuisine = "home" }, { Text("🏠 Домашняя") })
                vm.content.cuisines.forEach { c -> FilterChip(cuisine == c.id, { cuisine = c.id }, { Text("${c.flag} ${c.name}") }) }
            }
            Text("Эпоха", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Era.entries.forEach { e -> FilterChip(era == e, { era = e }, { Text(e.title) }) }
            }

            SectionTitle("Продукты", Modifier.padding(start = 0.dp))
            lines.forEachIndexed { index, l ->
                val i = ing(l.key)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(i?.n ?: l.key, style = MaterialTheme.typography.bodyLarge)
                        Text(formatAmount(l.grams, i?.pc, i?.pcName ?: "шт"), style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedTextField(
                        if (l.grams == 0.0) "" else l.grams.roundToInt().toString(),
                        { v -> lines[index] = l.copy(grams = v.replace(',', '.').toDoubleOrNull() ?: 0.0) },
                        label = { Text("г") }, singleLine = true, modifier = Modifier.padding(horizontal = 6.dp).fillMaxWidth(0.35f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                    IconButton({ lines.removeAt(index) }) { Icon(Icons.Outlined.Close, "Убрать") }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                OutlinedButton({ adding = true }) { Text("+ Из справочника") }
                OutlinedButton({ showCustom = true }) { Text("+ Свой продукт") }
            }
            if (lines.isNotEmpty()) {
                Text("На порцию:", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
                NutritionRow(total * (1.0 / servingsN), Modifier.padding(vertical = 8.dp))
            }

            OutlinedTextField(steps, { steps = it }, label = { Text("Шаги приготовления: каждый с новой строки") },
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp), minLines = 5)
            OutlinedTextField(history, { history = it }, label = { Text("История блюда (необязательно)") },
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp), minLines = 2)
            OutlinedTextField(facts, { facts = it }, label = { Text("Интересные факты: каждый с новой строки") },
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 12.dp), minLines = 2)
        }
        Button(
            onClick = { val r = build(); vm.saveRecipe(r); nav.back() },
            enabled = title.isNotBlank() && lines.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().padding(16.dp),
        ) { Text("Сохранить рецепт") }
    }

    if (adding) {
        var q by remember { mutableStateOf("") }
        var picked by remember { mutableStateOf<Pair<String, Ingredient>?>(null) }
        var grams by remember { mutableStateOf("100") }
        AlertDialog(
            onDismissRequest = { adding = false },
            title = { Text("Добавить продукт") },
            text = {
                Column {
                    if (picked == null) {
                        OutlinedTextField(q, { q = it }, label = { Text("Поиск") }, singleLine = true)
                        val qq = q.lowercase().replace('ё', 'е')
                        if (qq.length >= 2) catalog.entries.filter { qq in it.value.n.lowercase().replace('ё', 'е') }.take(8).forEach { e ->
                            Text(e.value.n, Modifier.fillMaxWidth().clickable {
                                picked = e.key to e.value; grams = (e.value.pc ?: 100.0).roundToInt().toString()
                            }.padding(vertical = 8.dp))
                        }
                    } else {
                        Text(picked!!.second.n, style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(grams, { grams = it }, label = { Text("граммы (0 = по вкусу)") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = picked != null, onClick = {
                    lines.add(EditLine(picked!!.first, grams.replace(',', '.').toDoubleOrNull() ?: 0.0, "")); adding = false
                }) { Text("Добавить") }
            },
            dismissButton = { TextButton({ adding = false }) { Text("Отмена") } },
        )
    }
    if (showCustom) {
        var name by remember { mutableStateOf("") }
        var grams by remember { mutableStateOf("100") }
        val v = remember { mutableStateListOf("", "", "", "") }
        AlertDialog(
            onDismissRequest = { showCustom = false },
            title = { Text("Свой продукт") },
            text = {
                Column {
                    OutlinedTextField(name, { name = it }, label = { Text("Название") }, singleLine = true)
                    OutlinedTextField(grams, { grams = it }, label = { Text("Сколько в рецепте, г") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    Text("Пищевая ценность на 100 г (с упаковки):", modifier = Modifier.padding(top = 8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("ккал", "Б", "Ж", "У").forEachIndexed { i, l ->
                            OutlinedTextField(v[i], { v[i] = it }, label = { Text(l) }, singleLine = true, modifier = Modifier.weight(1f),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = name.isNotBlank(), onClick = {
                    fun d(s: String) = s.replace(',', '.').toDoubleOrNull() ?: 0.0
                    val key = "c_" + System.currentTimeMillis()
                    custom[key] = Ingredient(n = name.trim(), k = d(v[0]), p = d(v[1]), f = d(v[2]), c = d(v[3]))
                    lines.add(EditLine(key, d(grams), "")); showCustom = false
                }) { Text("Добавить") }
            },
            dismissButton = { TextButton({ showCustom = false }) { Text("Отмена") } },
        )
    }
}
