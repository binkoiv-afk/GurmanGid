package app.gurmangid.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.gurmangid.data.FolderEntity
import app.gurmangid.ui.AppViewModel
import app.gurmangid.ui.Nav
import app.gurmangid.ui.components.RecipeRow
import app.gurmangid.ui.components.SectionTitle
import app.gurmangid.ui.components.TitleBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

private val folderEmojis = listOf("📁", "🎉", "🎄", "🥗", "🍰", "🍖", "👶", "💪", "🌿", "⏱️", "🏕️", "❤️")

@Composable
fun MyScreen(vm: AppViewModel, nav: Nav) {
    val recipes by vm.recipes.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val folders by vm.folders.collectAsStateWithLifecycle()
    val items by vm.folderItems.collectAsStateWithLifecycle()
    val shopping by vm.shopping.collectAsStateWithLifecycle()
    var editFolder by remember { mutableStateOf<FolderEntity?>(null) }
    var newFolder by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                val text = vm.exportBackup()
                withContext(Dispatchers.IO) { context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) } }
            }.onSuccess { Toast.makeText(context, "Копия сохранена", Toast.LENGTH_SHORT).show() }
                .onFailure { Toast.makeText(context, "Не удалось сохранить: ${it.message}", Toast.LENGTH_LONG).show() }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                val text = withContext(Dispatchers.IO) { context.contentResolver.openInputStream(uri)!!.bufferedReader().readText() }
                vm.importBackup(text)
            }.onSuccess { Toast.makeText(context, "Данные восстановлены", Toast.LENGTH_SHORT).show() }
                .onFailure { Toast.makeText(context, "Файл не подошёл: ${it.message}", Toast.LENGTH_LONG).show() }
        }
    }

    val mine = recipes.filter { it.isUser }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { TitleBar("Моё") }
        item {
            CatalogRow("❤️", "Избранное", "${favorites.size} рецептов") { nav.list("favorites", "all", "Избранное") }
            CatalogRow("🛒", "Список покупок", "${shopping.count { !it.checked }} позиций") { nav.shopping() }
        }
        item {
            SectionTitle("Мои папки") {
                IconButton({ newFolder = true }) { Icon(Icons.Outlined.Add, "Новая папка") }
            }
            if (folders.isEmpty()) Text(
                "Создавайте папки вроде «Новый год», «Для детей», «На диете», чтобы раскладывать рецепты.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        items(folders, key = { it.id }) { f ->
            Row {
                Column(Modifier.weight(1f)) {
                    CatalogRow(f.emoji, f.name, "${items.count { it.folderId == f.id }} рецептов") {
                        nav.list("folder", f.id.toString(), f.name)
                    }
                }
                IconButton({ editFolder = f }, Modifier.padding(top = 12.dp)) { Icon(Icons.Outlined.Edit, "Изменить папку") }
            }
        }
        item {
            SectionTitle("Мои рецепты") {
                IconButton({ nav.edit() }) { Icon(Icons.Outlined.Add, "Добавить рецепт") }
            }
            if (mine.isEmpty()) Text(
                "Добавьте свой рецепт: калории и БЖУ посчитаются автоматически.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        items(mine, key = { it.id }) { r -> RecipeRow(r, r.id in favorites, { nav.recipe(r.id) }, { vm.toggleFavorite(r.id) }) }
        item {
            var updating by remember { mutableStateOf(false) }
            SectionTitle("База рецептов")
            Text(
                "Сейчас в базе ${recipes.size} рецептов. Новые рецепты можно скачать без переустановки приложения.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            OutlinedButton(
                enabled = !updating,
                onClick = {
                    updating = true
                    scope.launch {
                        runCatching { vm.repo.updatePacks() }
                            .onSuccess {
                                Toast.makeText(context, if (it.updated == 0) "У вас самая свежая база" else "Скачано пакетов: ${it.updated}", Toast.LENGTH_LONG).show()
                            }
                            .onFailure { Toast.makeText(context, "Не удалось обновить: ${it.message}", Toast.LENGTH_LONG).show() }
                        updating = false
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            ) { Text(if (updating) "Скачиваю…" else "⬇️ Обновить базу рецептов") }
        }
        item {
            SectionTitle("Резервная копия")
            Text(
                "Всё хранится только на этом телефоне. Сохраните копию в файл, чтобы перенести данные на другое устройство.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton({ exportLauncher.launch("gurmangid-${LocalDate.now()}.json") }, Modifier.weight(1f)) { Text("Сохранить") }
                OutlinedButton({ importLauncher.launch(arrayOf("application/json", "*/*")) }, Modifier.weight(1f)) { Text("Восстановить") }
            }
        }
        item {
            SectionTitle("Об источниках")
            Text(
                "ГурманГид, версия ${app.gurmangid.BuildConfig.VERSION_NAME}. Авторские рецепты составлены для приложения. " +
                    "Часть рецептов взята из открытых кулинарных книг Викиучебника (ru.wikibooks.org и en.wikibooks.org/wiki/Cookbook, лицензия CC BY-SA 4.0) " +
                    "и из старинных книг в общественном достоянии: Е. Молоховец «Подарок молодым хозяйкам» (1861 и 1901), а также Project Gutenberg: И. Битон (1861), П. Артузи (1891), Л. Хирн (1885), " +
                    "«Международная еврейская поваренная книга» (1919) и другие. Иностранные рецепты переведены машинным способом и адаптированы: " +
                    "старинные меры переведены в граммы, КБЖУ рассчитаны по справочнику приложения и могут отличаться от фактических. " +
                    "У каждого такого рецепта источник указан на вкладке «История». Пищевая ценность продуктов взята из открытых таблиц состава продуктов. " +
                    "Сведения о диетах носят справочный характер и не заменяют консультацию врача.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            )
        }
    }

    if (newFolder) FolderDialog(null, { newFolder = false }, onDelete = null) { name, emoji -> vm.createFolder(name, emoji); newFolder = false }
    editFolder?.let { f ->
        FolderDialog(f, { editFolder = null }, onDelete = { vm.deleteFolder(f.id); editFolder = null }) { name, emoji ->
            vm.renameFolder(f.id, name, emoji); editFolder = null
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FolderDialog(folder: FolderEntity?, onDismiss: () -> Unit, onDelete: (() -> Unit)?, onSave: (String, String) -> Unit) {
    var name by remember { mutableStateOf(folder?.name.orEmpty()) }
    var emoji by remember { mutableStateOf(folder?.emoji ?: "📁") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (folder == null) "Новая папка" else "Папка") },
        text = {
            Column {
                OutlinedTextField(name, { name = it }, label = { Text("Название") }, singleLine = true)
                FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    folderEmojis.forEach { e -> FilterChip(emoji == e, { emoji = e }, { Text(e) }) }
                }
                if (onDelete != null) TextButton(onDelete) {
                    Icon(Icons.Outlined.Delete, null); Text(" Удалить папку (рецепты останутся)")
                }
            }
        },
        confirmButton = { TextButton({ onSave(name.trim(), emoji) }, enabled = name.isNotBlank()) { Text("Сохранить") } },
        dismissButton = { TextButton(onDismiss) { Text("Отмена") } },
    )
}
