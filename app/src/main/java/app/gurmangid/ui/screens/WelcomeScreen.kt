package app.gurmangid.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.gurmangid.ui.AppViewModel
import app.gurmangid.ui.Nav

@Composable
fun WelcomeScreen(vm: AppViewModel, nav: Nav) {
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        Text("👨‍🍳", fontSize = 64.sp)
        Text("ГурманГид", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        Text("Кухни всего мира в одном кармане", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        listOf(
            "🌍" to "Рецепты ${vm.content.cuisines.size} кухонь мира: старинные, классические и современные, с историей и фактами",
            "⚖️" to "Точные граммовки: укажите, сколько продукта у вас есть, и рецепт пересчитается",
            "🔥" to "Калории, БЖУ и сахар, дневник питания, вес и вода",
            "🗓️" to "Меню на день под вашу цель и диету, включая стол №5",
            "🧊" to "Что приготовить из того, что есть в холодильнике",
            "🛒" to "Список покупок для одного блюда или целого праздничного стола",
        ).forEach { (e, t) -> Text("$e  $t", style = MaterialTheme.typography.bodyLarge) }
        Spacer(Modifier.height(16.dp))
        Text(
            "Шаг 1 из 2. Дальше заполним ваши параметры, чтобы считать норму калорий и подбирать меню.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button({ nav.startOnboardingProfile() }, Modifier.fillMaxWidth()) { Text("Заполнить профиль") }
        TextButton({ vm.repo.setOnboarded(); nav.finishOnboarding() }, Modifier.fillMaxWidth()) { Text("Позже") }
    }
}
