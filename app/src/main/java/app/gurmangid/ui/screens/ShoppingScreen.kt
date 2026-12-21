package app.gurmangid.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.gurmangid.domain.formatGrams
import app.gurmangid.ui.AppViewModel
import app.gurmangid.ui.Nav
import app.gurmangid.ui.components.BackBar
import app.gurmangid.ui.components.EmptyState

@Composable
fun ShoppingScreen(vm: AppViewModel, nav: Nav) {
    val list by vm.shopping.collectAsStateWithLifecycle()
    var newItem by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        BackBar("Список покупок", nav::back) {
            if (list.any { it.checked }) TextButton({ vm.clearCheckedShopping() }) { Text("Убрать купленное") }
        }
        OutlinedTextField(
            newItem, { newItem = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            placeholder = { Text("Добавить: хлеб, молоко…") },
            singleLine = true,
            trailingIcon = {
                IconButton(enabled = newItem.isNotBlank(), onClick = { vm.addShoppingItem(newItem.trim(), 0.0); newItem = "" }) {
                    Icon(Icons.Outlined.Add, "Добавить")
                }
            },
        )
        LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
            if (list.isEmpty()) item {
                EmptyState("🛒", "Список пуст", "Добавляйте продукты из рецептов кнопкой «В список покупок».")
            }
            val groups = list.filter { !it.checked }.groupBy { it.category }
            categoryTitles.forEach { (cat, title) ->
                val g = groups[cat].orEmpty()
                if (g.isNotEmpty()) {
                    item { Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 16.dp, top = 12.dp)) }
                    items(g, key = { it.id }) { s -> ShoppingRow(vm, s) }
                }
            }
            val other = list.filter { !it.checked && it.category !in categoryTitles.keys }
            items(other, key = { it.id }) { s -> ShoppingRow(vm, s) }
            val done = list.filter { it.checked }
            if (done.isNotEmpty()) item {
                Text("✓ Куплено (${done.size})", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 16.dp, top = 16.dp))
            }
            items(done, key = { it.id }) { s -> ShoppingRow(vm, s) }
        }
    }
}

@Composable
private fun ShoppingRow(vm: AppViewModel, s: app.gurmangid.data.ShoppingEntity) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(s.checked, { vm.checkShopping(s.id, it) })
        Column(Modifier.weight(1f)) {
            Text(
                s.name, style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (s.checked) TextDecoration.LineThrough else null,
            )
            if (s.fromRecipe != null) Text(s.fromRecipe, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (s.grams > 0) Text(formatGrams(s.grams), style = MaterialTheme.typography.bodyLarge)
        IconButton({ vm.deleteShopping(s.id) }) { Icon(Icons.Outlined.Close, "Удалить") }
    }
}
