package app.gurmangid.ui.screens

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
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.gurmangid.data.Diet
import app.gurmangid.domain.Activity
import app.gurmangid.domain.Goal
import app.gurmangid.domain.HealthCalc
import app.gurmangid.domain.Sex
import app.gurmangid.ui.AppViewModel
import app.gurmangid.ui.Nav
import app.gurmangid.ui.components.BackBar
import app.gurmangid.ui.components.InfoCard
import app.gurmangid.ui.components.SectionTitle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(vm: AppViewModel, nav: Nav, onboarding: Boolean = false) {
    val p0 = vm.profile.value
    var sex by remember { mutableStateOf(p0.sex) }
    var age by remember { mutableStateOf(p0.age.toString()) }
    var height by remember { mutableStateOf(p0.heightCm.toString()) }
    var weight by remember { mutableStateOf(p0.weightKg.toString()) }
    var target by remember { mutableStateOf(p0.targetKg.toString()) }
    var activity by remember { mutableStateOf(p0.activity) }
    var goal by remember { mutableStateOf(p0.goal) }
    var diets by remember { mutableStateOf(p0.diets) }
    var water by remember { mutableStateOf(p0.waterGoalMl.toString()) }

    fun d(s: String) = s.replace(',', '.').toDoubleOrNull()
    val draft = p0.copy(
        sex = sex, age = age.toIntOrNull() ?: p0.age, heightCm = height.toIntOrNull() ?: p0.heightCm,
        weightKg = d(weight) ?: p0.weightKg, targetKg = d(target) ?: p0.targetKg, activity = activity, goal = goal,
        diets = diets, waterGoalMl = water.toIntOrNull() ?: p0.waterGoalMl, filled = true,
    )
    val t = HealthCalc.targets(draft)
    val num = KeyboardOptions(keyboardType = KeyboardType.Decimal)

    Column(Modifier.fillMaxSize()) {
        if (onboarding) {
            BackBar("Шаг 2 из 2: ваши параметры", nav::back) {
                TextButton({ vm.repo.setOnboarded(); nav.finishOnboarding() }) { Text("Пропустить") }
            }
            Text(
                "Эти данные нужны для расчёта нормы калорий и БЖУ, дневника и подбора меню. Их можно изменить в любой момент в разделе «Здоровье».",
                style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        } else BackBar("Мои параметры", nav::back)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Sex.entries.forEach { s -> FilterChip(sex == s, { sex = s }, { Text(s.title) }) }
            }
            Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(age, { age = it }, label = { Text("Возраст") }, keyboardOptions = num, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(height, { height = it }, label = { Text("Рост, см") }, keyboardOptions = num, singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(weight, { weight = it }, label = { Text("Вес, кг") }, keyboardOptions = num, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(target, { target = it }, label = { Text("Цель, кг") }, keyboardOptions = num, singleLine = true, modifier = Modifier.weight(1f))
            }
            SectionTitle("Цель")
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Goal.entries.forEach { g -> FilterChip(goal == g, { goal = g }, { Text(g.title) }) }
            }
            SectionTitle("Активность")
            Activity.entries.forEach { a ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(activity == a, { activity = a }); Text(a.title)
                }
            }
            SectionTitle("Диета и ограничения")
            Text(
                "Отмеченное учитывается при подборе меню.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Diet.entries.filter { it != Diet.LOSE }.forEach { dt ->
                    FilterChip(dt.id in diets, { diets = if (dt.id in diets) diets - dt.id else diets + dt.id }, { Text(dt.title) })
                }
            }
            if (Diet.TABLE5.id in diets) InfoCard {
                Text("Стол №5", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Дробное питание 5–6 раз в день, варка, тушение, запекание и пар. Исключаются жареное, копчёное, острое, жирное мясо, наваристые бульоны, кислое. Жиры в норме снижены. Рекомендации согласуйте с лечащим врачом.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            OutlinedTextField(
                water, { water = it }, label = { Text("Норма воды, мл") }, keyboardOptions = num, singleLine = true,
                modifier = Modifier.padding(16.dp),
            )
            InfoCard(container = MaterialTheme.colorScheme.tertiaryContainer) {
                Text("Ваша норма: ${t.kcal} ккал в день", style = MaterialTheme.typography.titleMedium)
                Text("Белки ${t.protein} г · Жиры ${t.fat} г · Углеводы ${t.carbs} г · Сахар до ${t.sugarMax} г")
                Text(
                    "Базовый обмен ${t.bmr} ккал, с учётом активности ${t.tdee} ккал. ИМТ ${String.format("%.1f", t.bmi)}: ${HealthCalc.bmiText(t.bmi)}.",
                    style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        Button({
            vm.saveProfile(draft)
            if (!vm.weights.value.any()) vm.logWeight(draft.weightKg)
            if (onboarding) { vm.repo.setOnboarded(); nav.finishOnboarding() } else nav.back()
        }, Modifier.fillMaxWidth().padding(16.dp)) { Text("Сохранить") }
    }
}
