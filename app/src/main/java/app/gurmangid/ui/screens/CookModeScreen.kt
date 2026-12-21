package app.gurmangid.ui.screens

import android.app.Activity
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.WindowManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.gurmangid.domain.formatAmount
import app.gurmangid.ui.AppViewModel
import app.gurmangid.ui.Nav
import app.gurmangid.ui.components.BackBar
import kotlinx.coroutines.delay

/** Находит в тексте шага время: «15 минут», «1,5 часа», «2–3 мин» (берём большее). */
fun detectMinutes(step: String): Int? {
    val m = Regex("""(\d+(?:[.,]\d+)?)(?:\s*[–-]\s*(\d+(?:[.,]\d+)?))?\s*(мин|час|ч\b)""").find(step.lowercase()) ?: return null
    val v = (m.groupValues[2].ifBlank { m.groupValues[1] }).replace(',', '.').toDoubleOrNull() ?: return null
    return if (m.groupValues[3].startsWith("мин")) v.toInt() else (v * 60).toInt()
}

@Composable
fun CookModeScreen(vm: AppViewModel, nav: Nav, id: String, factor: Double) {
    val r = vm.recipe(id) ?: return
    val context = LocalContext.current
    var step by rememberSaveable { mutableIntStateOf(-1) } // -1 = подготовка продуктов
    var timerLeft by remember { mutableIntStateOf(0) }
    var timerRunning by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
    LaunchedEffect(timerRunning) {
        while (timerRunning && timerLeft > 0) {
            delay(1000); timerLeft -= 1
        }
        if (timerRunning && timerLeft == 0) {
            timerRunning = false
            runCatching { ToneGenerator(AudioManager.STREAM_ALARM, 100).startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 2500) }
        }
    }

    Column(Modifier.fillMaxSize()) {
        BackBar("Готовим: ${r.title}", nav::back)
        LinearProgressIndicator(
            progress = { (step + 1f) / (r.steps.size).coerceAtLeast(1) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        )
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp)) {
            if (step < 0) {
                Text("Подготовьте продукты", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(12.dp))
                r.lines.forEach { l ->
                    Row(Modifier.padding(vertical = 6.dp)) {
                        Text("• ${l.ingredient.n}", fontSize = 20.sp, modifier = Modifier.weight(1f))
                        Text(formatAmount(l.grams * factor, l.ingredient.pc, l.ingredient.pcName), fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                Text("Шаг ${step + 1} из ${r.steps.size}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(12.dp))
                Text(r.steps[step], fontSize = 24.sp, lineHeight = 34.sp)
                val minutes = detectMinutes(r.steps[step])
                if (minutes != null && minutes in 1..600) {
                    Spacer(Modifier.height(24.dp))
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.large) {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            if (timerRunning || timerLeft > 0) {
                                Text(
                                    String.format("%02d:%02d", timerLeft / 60, timerLeft % 60),
                                    fontSize = 48.sp, fontWeight = FontWeight.Bold,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilledTonalButton({ timerRunning = !timerRunning }) { Text(if (timerRunning) "Пауза" else "Продолжить") }
                                    OutlinedButton({ timerRunning = false; timerLeft = 0 }) { Text("Сброс") }
                                }
                            } else {
                                Button({ timerLeft = minutes * 60; timerRunning = true }) { Text("⏲ Таймер на $minutes мин") }
                            }
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton({ if (step >= 0) step -= 1 }, Modifier.weight(1f), enabled = step >= 0) { Text("← Назад") }
            if (step < r.steps.size - 1) Button({ step += 1 }, Modifier.weight(1f)) { Text(if (step < 0) "Начать →" else "Дальше →") }
            else Button({ nav.back() }, Modifier.weight(1f)) { Text("Готово! 🎉") }
        }
    }
}
