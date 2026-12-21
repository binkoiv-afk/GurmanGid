package app.gurmangid.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.gurmangid.data.Ingredient
import app.gurmangid.data.Nutrition
import app.gurmangid.domain.HealthCalc
import app.gurmangid.domain.MenuPlanner
import app.gurmangid.ui.AppViewModel
import app.gurmangid.ui.Nav
import app.gurmangid.ui.components.InfoCard
import app.gurmangid.ui.components.ProgressLine
import app.gurmangid.ui.components.SectionTitle
import app.gurmangid.ui.components.TitleBar
import app.gurmangid.ui.components.fmt1
import app.gurmangid.ui.theme.CarbColor
import app.gurmangid.ui.theme.FatColor
import app.gurmangid.ui.theme.KcalColor
import app.gurmangid.ui.theme.ProteinColor
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val dayFormat = DateTimeFormatter.ofPattern("d MMMM, EEEE", Locale("ru"))

@Composable
fun HealthScreen(vm: AppViewModel, nav: Nav) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val diary by vm.diary.collectAsStateWithLifecycle()
    val day by vm.day.collectAsStateWithLifecycle()
    val water by vm.water.collectAsStateWithLifecycle()
    val weights by vm.weights.collectAsStateWithLifecycle()
    val week by vm.week.collectAsStateWithLifecycle()
    var addFor by remember { mutableStateOf<String?>(null) }
    var weightDialog by remember { mutableStateOf(false) }

    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            TitleBar("Здоровье") { IconButton({ nav.profile() }) { Icon(Icons.Outlined.Settings, "Мои параметры") } }
        }
        if (!profile.filled) item {
            InfoCard {
                Text("Заполните свои параметры", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Рост, вес, возраст, активность и цель: похудеть, держать вес или особая диета (например, стол №5 после проблем с желчным). Я посчитаю норму калорий и БЖУ и буду подбирать меню.",
                    style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 6.dp),
                )
                Button({ nav.profile() }) { Text("Заполнить") }
            }
        }
        val t = HealthCalc.targets(profile)
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton({ vm.day.value = day - 1 }) { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, "Предыдущий день") }
                val date = LocalDate.ofEpochDay(day)
                Text(
                    if (date == LocalDate.now()) "Сегодня" else date.format(dayFormat),
                    style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                IconButton({ vm.day.value = day + 1 }, enabled = day < LocalDate.now().toEpochDay()) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, "Следующий день")
                }
            }
            val sum = diary.fold(Nutrition()) { a, e -> a + Nutrition(e.kcal, e.protein, e.fat, e.carbs, e.sugar, e.grams) }
            Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
                Column(Modifier.padding(16.dp)) {
                    val left = t.kcal - sum.kcal
                    Text(
                        if (left >= 0) "Осталось ${left.roundToInt()} ккал" else "Перебор на ${(-left).roundToInt()} ккал",
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (left >= 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                    )
                    Spacer(Modifier.height(8.dp))
                    ProgressLine("Калории", sum.kcal, t.kcal.toDouble(), KcalColor, "ккал")
                    ProgressLine("Белки", sum.protein, t.protein.toDouble(), ProteinColor)
                    ProgressLine("Жиры", sum.fat, t.fat.toDouble(), FatColor)
                    ProgressLine("Углеводы", sum.carbs, t.carbs.toDouble(), CarbColor)
                    ProgressLine("Сахар (не больше)", sum.sugar, t.sugarMax.toDouble(), Color(0xFFB0607A))
                }
            }
        }
        item {
            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button({ nav.menu() }, Modifier.weight(1f)) { Text("🗓️ Меню на день") }
                FilledTonalButton({ addFor = "snack" }, Modifier.weight(1f)) { Text("+ Продукт") }
            }
        }
        MenuPlanner.meals.forEach { (meal, title) ->
            val entries = diary.filter { it.meal == meal }
            item {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Text("${entries.sumOf { it.kcal }.roundToInt()} ккал", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton({ addFor = meal }) { Text("+") }
                }
                entries.forEach { e ->
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable(enabled = e.recipeId != null) { e.recipeId?.let(nav::recipe) }
                            .padding(start = 24.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(e.title, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "${e.grams.roundToInt()} г · Б ${fmt1(e.protein)} · Ж ${fmt1(e.fat)} · У ${fmt1(e.carbs)}",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text("${e.kcal.roundToInt()}")
                        IconButton({ vm.deleteDiary(e.id) }) { Icon(Icons.Outlined.Close, "Удалить") }
                    }
                }
            }
        }
        item {
            SectionTitle("💧 Вода")
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("$water / ${profile.waterGoalMl} мл", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                OutlinedButton({ vm.addWater(-250) }, enabled = water > 0) { Text("−") }
                Spacer(Modifier.padding(4.dp))
                Button({ vm.addWater(250) }) { Text("+ стакан") }
            }
        }
        item {
            SectionTitle("⚖️ Вес") { TextButton({ weightDialog = true }) { Text("Записать") } }
            Text(
                "Сейчас ${fmt1(profile.weightKg)} кг · цель ${fmt1(profile.targetKg)} кг · ИМТ ${String.format("%.1f", t.bmi)} (${HealthCalc.bmiText(t.bmi)})",
                style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 16.dp),
            )
            if (weights.size >= 2) WeightChart(weights.takeLast(30).map { it.kg }, profile.targetKg)
        }
        item {
            SectionTitle("📊 Калории за неделю")
            WeekChart(vm, week.groupBy { it.day }.mapValues { e -> e.value.sumOf { it.kcal } }, t.kcal)
        }
        item {
            Text(
                "Расчёт нормы по формуле Миффлина — Сан Жеора. Это ориентир, а не медицинская рекомендация: при заболеваниях согласуйте рацион с врачом.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        }
    }

    addFor?.let { meal ->
        AddFoodDialog(vm.content.ingredients, meal, onDismiss = { addFor = null }) { title, n, m ->
            vm.addToDiary(title, null, n, m); addFor = null
        }
    }
    if (weightDialog) {
        var text by remember { mutableStateOf(fmt1(profile.weightKg).replace(',', '.')) }
        AlertDialog(
            onDismissRequest = { weightDialog = false },
            title = { Text("Вес сегодня") },
            text = {
                OutlinedTextField(text, { text = it }, label = { Text("кг") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            },
            confirmButton = {
                TextButton({
                    text.replace(',', '.').toDoubleOrNull()?.let { vm.logWeight(it) }; weightDialog = false
                }) { Text("Сохранить") }
            },
            dismissButton = { TextButton({ weightDialog = false }) { Text("Отмена") } },
        )
    }
}

@Composable
private fun WeightChart(values: List<Double>, target: Double) {
    val color = MaterialTheme.colorScheme.primary
    val targetColor = MaterialTheme.colorScheme.tertiary
    val min = (values + target).min() - 1
    val max = (values + target).max() + 1
    Canvas(Modifier.fillMaxWidth().height(140.dp).padding(16.dp)) {
        fun y(v: Double) = (size.height * (1 - (v - min) / (max - min))).toFloat()
        val ty = y(target)
        drawLine(targetColor, Offset(0f, ty), Offset(size.width, ty), strokeWidth = 2f,
            pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(12f, 10f)))
        val step = size.width / (values.size - 1).coerceAtLeast(1)
        val path = androidx.compose.ui.graphics.Path()
        values.forEachIndexed { i, v -> if (i == 0) path.moveTo(0f, y(v)) else path.lineTo(i * step, y(v)) }
        drawPath(path, color, style = Stroke(width = 5f))
        values.forEachIndexed { i, v -> drawCircle(color, 6f, Offset(i * step, y(v))) }
    }
}

@Composable
private fun WeekChart(vm: AppViewModel, byDay: Map<Long, Double>, target: Int) {
    val today = LocalDate.now().toEpochDay()
    val days = (6 downTo 0).map { today - it }
    val maxV = (days.maxOf { byDay[it] ?: 0.0 }).coerceAtLeast(target * 1.2)
    val primary = MaterialTheme.colorScheme.primary
    val over = MaterialTheme.colorScheme.error
    val line = MaterialTheme.colorScheme.tertiary
    Column(Modifier.padding(horizontal = 16.dp)) {
        Canvas(Modifier.fillMaxWidth().heightIn(min = 120.dp).height(120.dp)) {
            val w = size.width / 7
            days.forEachIndexed { i, d ->
                val v = byDay[d] ?: 0.0
                val h = (v / maxV * size.height).toFloat()
                drawRoundRect(
                    if (v > target * 1.05) over else primary,
                    topLeft = Offset(i * w + w * 0.2f, size.height - h),
                    size = androidx.compose.ui.geometry.Size(w * 0.6f, h),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f),
                )
            }
            val ty = (size.height * (1 - target / maxV)).toFloat()
            drawLine(line, Offset(0f, ty), Offset(size.width, ty), strokeWidth = 2f)
        }
        Row(Modifier.fillMaxWidth()) {
            days.forEach { d ->
                Text(
                    LocalDate.ofEpochDay(d).dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, Locale("ru")),
                    style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f).clickable { vm.day.value = d },
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }
}

/** Добавить в дневник продукт из справочника (по граммам) или свою запись с КБЖУ. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddFoodDialog(catalog: Map<String, Ingredient>, meal: String, onDismiss: () -> Unit, onAdd: (String, Nutrition, String) -> Unit) {
    var mode by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf<Ingredient?>(null) }
    var grams by remember { mutableStateOf("100") }
    var mealSel by remember { mutableStateOf(meal) }
    var name by remember { mutableStateOf("") }
    var kcal by remember { mutableStateOf("") }
    var p by remember { mutableStateOf("") }
    var f by remember { mutableStateOf("") }
    var c by remember { mutableStateOf("") }
    fun d(s: String) = s.replace(',', '.').toDoubleOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Что съели?") },
        text = {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(mode == 0, { mode = 0 }, { Text("Из справочника") })
                    FilterChip(mode == 1, { mode = 1 }, { Text("Вручную") })
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    MenuPlanner.meals.forEach { (id, t) -> FilterChip(mealSel == id, { mealSel = id }, { Text(t) }) }
                }
                if (mode == 0) {
                    if (picked == null) {
                        OutlinedTextField(query, { query = it }, label = { Text("Продукт") }, singleLine = true)
                        val q = query.lowercase().replace('ё', 'е')
                        if (q.length >= 2) catalog.values.filter { !it.st && q in it.n.lowercase().replace('ё', 'е') }.take(6).forEach { ing ->
                            Text(
                                "${ing.n} · ${ing.k.roundToInt()} ккал/100 г",
                                modifier = Modifier.fillMaxWidth().clickable { picked = ing; grams = (ing.pc ?: 100.0).roundToInt().toString() }.padding(vertical = 8.dp),
                            )
                        }
                    } else {
                        val ing = picked!!
                        Text(ing.n, style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(grams, { grams = it }, label = { Text("граммы") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                        d(grams)?.let { g -> Text("${(ing.k * g / 100).roundToInt()} ккал · Б ${fmt1(ing.p * g / 100)} · Ж ${fmt1(ing.f * g / 100)} · У ${fmt1(ing.c * g / 100)}") }
                        TextButton({ picked = null }) { Text("Другой продукт") }
                    }
                } else {
                    OutlinedTextField(name, { name = it }, label = { Text("Название") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("ккал" to kcal, "Б" to p, "Ж" to f, "У" to c).forEachIndexed { i, (l, v) ->
                            OutlinedTextField(v, { nv -> when (i) { 0 -> kcal = nv; 1 -> p = nv; 2 -> f = nv; else -> c = nv } },
                                label = { Text(l) }, singleLine = true, modifier = Modifier.weight(1f),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                        }
                    }
                }
            }
        },
        confirmButton = {
            val ok = if (mode == 0) picked != null && (d(grams) ?: 0.0) > 0 else name.isNotBlank() && d(kcal) != null
            TextButton(enabled = ok, onClick = {
                if (mode == 0) {
                    val ing = picked!!; val g = d(grams)!!; val k = g / 100
                    onAdd(ing.n, Nutrition(ing.k * k, ing.p * k, ing.f * k, ing.c * k, ing.s * k, g), mealSel)
                } else {
                    onAdd(name.trim(), Nutrition(d(kcal) ?: 0.0, d(p) ?: 0.0, d(f) ?: 0.0, d(c) ?: 0.0, 0.0, 0.0), mealSel)
                }
            }) { Text("Добавить") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Отмена") } },
    )
}
