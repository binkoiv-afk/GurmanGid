package app.gurmangid.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.gurmangid.GurmanApp
import app.gurmangid.data.DiaryEntity
import app.gurmangid.data.FavoriteEntity
import app.gurmangid.data.FolderEntity
import app.gurmangid.data.Knowledge
import app.gurmangid.data.FolderItemEntity
import app.gurmangid.data.Nutrition
import app.gurmangid.data.Recipe
import app.gurmangid.data.RecipeJson
import app.gurmangid.data.WaterEntity
import app.gurmangid.data.WeightEntity
import app.gurmangid.domain.Profile
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(app: Application) : AndroidViewModel(app) {
    val repo = (app as GurmanApp).repository
    val content get() = repo.content
    val knowledge: Knowledge by lazy { Knowledge.load(app) }
    private val dao = repo.dao

    private fun <T> kotlinx.coroutines.flow.Flow<T>.state(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.Eagerly, initial)

    val recipes: StateFlow<List<Recipe>> = repo.recipes.state(repo.builtInRecipes)
    val favorites: StateFlow<Set<String>> = dao.favorites().map { l -> l.map { it.recipeId }.toSet() }.state(emptySet())
    val folders: StateFlow<List<FolderEntity>> = dao.folders().state(emptyList())
    val folderItems: StateFlow<List<FolderItemEntity>> = dao.folderItems().state(emptyList())
    val profile: StateFlow<Profile> = repo.profile
    val pantry: StateFlow<Set<String>> = repo.pantry
    val weights = dao.weights().state(emptyList())
    val shopping = dao.shopping().state(emptyList())

    val day = MutableStateFlow(LocalDate.now().toEpochDay())
    val diary: StateFlow<List<DiaryEntity>> = day.flatMapLatest { dao.diary(it) }.state(emptyList())
    val water: StateFlow<Int> = day.flatMapLatest { d -> dao.water(d).map { it?.ml ?: 0 } }.state(0)
    val week: StateFlow<List<DiaryEntity>> = dao.diarySince(LocalDate.now().minusDays(6).toEpochDay()).state(emptyList())

    fun recipe(id: String): Recipe? = recipes.value.firstOrNull { it.id == id }

    fun toggleFavorite(id: String) = viewModelScope.launch {
        if (id in favorites.value) dao.removeFavorite(id) else dao.addFavorite(FavoriteEntity(id))
    }

    fun createFolder(name: String, emoji: String, thenAdd: String? = null) = viewModelScope.launch {
        val id = dao.addFolder(FolderEntity(name = name.trim(), emoji = emoji))
        thenAdd?.let { dao.addToFolder(FolderItemEntity(id, it)) }
    }

    fun renameFolder(id: Long, name: String, emoji: String) = viewModelScope.launch { dao.renameFolder(id, name, emoji) }

    fun deleteFolder(id: Long) = viewModelScope.launch {
        dao.clearFolder(id); dao.deleteFolderRow(id)
    }

    fun setInFolder(folderId: Long, recipeId: String, inside: Boolean) = viewModelScope.launch {
        if (inside) dao.addToFolder(FolderItemEntity(folderId, recipeId)) else dao.removeFromFolder(folderId, recipeId)
    }

    fun saveRecipe(json: RecipeJson) = viewModelScope.launch { repo.saveUserRecipe(json) }

    fun deleteRecipe(id: String) = viewModelScope.launch {
        dao.deleteRecipe(id); dao.removeFavorite(id)
    }

    fun addToDiary(title: String, recipeId: String?, n: Nutrition, meal: String, dayValue: Long = day.value) =
        viewModelScope.launch {
            dao.addDiary(
                DiaryEntity(
                    day = dayValue, meal = meal, title = title, recipeId = recipeId, grams = n.grams,
                    kcal = n.kcal, protein = n.protein, fat = n.fat, carbs = n.carbs, sugar = n.sugar,
                ),
            )
        }

    fun deleteDiary(id: Long) = viewModelScope.launch { dao.deleteDiary(id) }

    fun addWater(ml: Int) = viewModelScope.launch {
        dao.setWater(WaterEntity(day.value, (water.value + ml).coerceAtLeast(0)))
    }

    fun logWeight(kg: Double) = viewModelScope.launch {
        dao.setWeight(WeightEntity(LocalDate.now().toEpochDay(), kg))
        repo.saveProfile(profile.value.copy(weightKg = kg))
    }

    fun deleteWeight(day: Long) = viewModelScope.launch { dao.deleteWeight(day) }

    fun saveProfile(p: Profile) = repo.saveProfile(p)

    fun setPantry(keys: Set<String>) = repo.setPantry(keys)

    fun addToShopping(r: Recipe, factor: Double) = viewModelScope.launch { repo.addToShopping(r, factor) }
    fun checkShopping(id: Long, c: Boolean) = viewModelScope.launch { dao.checkShopping(id, c) }
    fun deleteShopping(id: Long) = viewModelScope.launch { dao.deleteShopping(id) }
    fun clearCheckedShopping() = viewModelScope.launch { dao.clearCheckedShopping() }
    fun addShoppingItem(name: String, grams: Double) = viewModelScope.launch {
        dao.addShopping(listOf(app.gurmangid.data.ShoppingEntity(name = name, grams = grams)))
    }

    suspend fun exportBackup() = repo.exportBackup()
    suspend fun importBackup(text: String) = repo.importBackup(text)
}
