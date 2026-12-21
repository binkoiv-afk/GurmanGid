package app.gurmangid.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.gurmangid.data.Course
import app.gurmangid.data.Era
import app.gurmangid.data.Nutrition
import app.gurmangid.data.Recipe
import app.gurmangid.ui.theme.CarbColor
import app.gurmangid.ui.theme.FatColor
import app.gurmangid.ui.theme.KcalColor
import app.gurmangid.ui.theme.ProteinColor
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackBar(title: String, onBack: () -> Unit, actions: @Composable () -> Unit = {}) {
    TopAppBar(
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") }
        },
        actions = { actions() },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TitleBar(title: String, actions: @Composable () -> Unit = {}) {
    TopAppBar(title = { Text(title, style = MaterialTheme.typography.headlineSmall) }, actions = { actions() })
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        action?.invoke()
    }
}

/** Цвет «обложки» блюда по типу — фотографий в офлайн-базе нет, поэтому эмодзи на цветном фоне. */
fun courseColor(c: Course): Color = when (c) {
    Course.SOUP -> Color(0xFFE9A07E)
    Course.MAIN -> Color(0xFFD98B65)
    Course.SIDE -> Color(0xFFE6C17A)
    Course.SALAD -> Color(0xFFA9CB8E)
    Course.APPETIZER -> Color(0xFFE5B98F)
    Course.BREAKFAST -> Color(0xFFF2D06B)
    Course.BAKING -> Color(0xFFE0B27A)
    Course.DESSERT -> Color(0xFFEBA6B5)
    Course.SAUCE -> Color(0xFFD7A36E)
    Course.DRINK -> Color(0xFF9CC7D8)
}

@Composable
fun DishCover(recipe: Recipe, modifier: Modifier = Modifier, size: Int = 64) {
    Box(
        modifier.clip(RoundedCornerShape(16.dp)).background(courseColor(recipe.course)),
        contentAlignment = Alignment.Center,
    ) {
        Text(recipe.cuisine?.flag ?: recipe.course.emoji, fontSize = (size * 0.45).sp)
    }
}

@Composable
fun RecipeRow(recipe: Recipe, isFavorite: Boolean, onClick: () -> Unit, onFavorite: () -> Unit, extra: String? = null) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            DishCover(recipe, Modifier.size(64.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(recipe.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(recipe.cuisine?.name, recipe.course.title.lowercase(), recipe.era.takeIf { it != Era.CLASSIC }?.title?.lowercase())
                        .joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Schedule, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        " ${formatTime(recipe.time)} · ${recipe.perServing.kcal.roundToInt()} ккал/порц.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (extra != null) {
                    Text(extra, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, maxLines = 2)
                }
            }
            IconButton(onClick = onFavorite) {
                if (isFavorite) Icon(Icons.Filled.Favorite, "Убрать из избранного", tint = MaterialTheme.colorScheme.primary)
                else Icon(Icons.Outlined.FavoriteBorder, "В избранное")
            }
        }
    }
}

@Composable
fun RecipeTile(recipe: Recipe, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.width(150.dp).clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick)) {
        DishCover(recipe, Modifier.fillMaxWidth().height(100.dp), size = 100)
        Text(
            recipe.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp),
        )
        Text(
            "${recipe.cuisine?.name ?: ""} · ${formatTime(recipe.time)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
    }
}

fun formatTime(min: Int): String = when {
    min < 60 -> "$min мин"
    min % 60 == 0 -> "${min / 60} ч"
    else -> "${min / 60} ч ${min % 60} мин"
}

@Composable
fun MacroBadge(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, color = color, fontSize = 18.sp)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun NutritionRow(n: Nutrition, modifier: Modifier = Modifier, showSugar: Boolean = true) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        MacroBadge("${n.kcal.roundToInt()}", "ккал", KcalColor)
        MacroBadge(fmt1(n.protein), "белки, г", ProteinColor)
        MacroBadge(fmt1(n.fat), "жиры, г", FatColor)
        MacroBadge(fmt1(n.carbs), "углев., г", CarbColor)
        if (showSugar) MacroBadge(fmt1(n.sugar), "сахар, г", Color(0xFFB0607A))
    }
}

fun fmt1(v: Double): String = if (v >= 10) v.roundToInt().toString() else String.format("%.1f", v)

@Composable
fun ProgressLine(label: String, value: Double, target: Double, color: Color, unit: String = "г") {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row {
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(
                "${value.roundToInt()} / ${target.roundToInt()} $unit",
                style = MaterialTheme.typography.bodyMedium,
                color = if (value > target * 1.05) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
        }
        LinearProgressIndicator(
            progress = { (value / target.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(8.dp).padding(top = 3.dp).clip(CircleShape),
            color = color,
            trackColor = color.copy(alpha = 0.18f),
            strokeCap = StrokeCap.Round,
        )
    }
}

@Composable
fun InfoCard(modifier: Modifier = Modifier, container: Color = MaterialTheme.colorScheme.secondaryContainer, content: @Composable () -> Unit) {
    Card(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = container),
    ) { Column(Modifier.padding(16.dp)) { content() } }
}

@Composable
fun EmptyState(emoji: String, title: String, text: String) {
    Column(
        Modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(emoji, fontSize = 48.sp)
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}
