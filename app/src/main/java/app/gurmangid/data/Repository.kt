package app.gurmangid.data

import android.content.Context
import app.gurmangid.domain.Profile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString

class Repository(private val context: Context) {
    private val _content = MutableStateFlow(Content.load(context))
    val content: Content get() = _content.value
    private val db = AppDb.create(context)
    val dao = db.dao()
    private val prefs = context.getSharedPreferences("gurmangid", Context.MODE_PRIVATE)

    private val initialContent = _content.value

    /** Встроенные рецепты собираются один раз (их тысячи); пересборка только после обновления пакетов. */
    val builtInRecipes: List<Recipe> by lazy { initialContent.builtIn.map { initialContent.build(it, isUser = false) } }

    private val builtFlow = _content.map { c -> c to (if (c === initialContent) builtInRecipes else c.builtIn.map { c.build(it, isUser = false) }) }

    /** Все рецепты: свои + встроенные + скачанные. */
    val recipes: Flow<List<Recipe>> = combine(builtFlow, dao.userRecipes()) { (c, built), list ->
        val user = list.mapNotNull { e ->
            runCatching { c.build(AppJson.decodeFromString<RecipeJson>(e.json), isUser = true) }.getOrNull()
        }
        user + built
    }

    /** Скачивает новые пакеты рецептов и перезагружает базу. */
    suspend fun updatePacks(): PackStore.UpdateResult {
        val res = PackStore.update(context, appVersion = 1)
        if (res.updated > 0) _content.value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { Content.load(context) }
        return res
    }

    private val _profile = MutableStateFlow(loadProfile())
    val profile: StateFlow<Profile> = _profile

    private fun loadProfile(): Profile =
        prefs.getString("profile", null)?.let { runCatching { AppJson.decodeFromString<Profile>(it) }.getOrNull() }
            ?: Profile()

    fun saveProfile(p: Profile) {
        prefs.edit().putString("profile", AppJson.encodeToString(p)).apply()
        _profile.value = p
    }

    private val _pantry = MutableStateFlow(prefs.getStringSet("pantry", emptySet())!!.toSet())
    val pantry: StateFlow<Set<String>> = _pantry

    fun setPantry(keys: Set<String>) {
        prefs.edit().putStringSet("pantry", keys).apply()
        _pantry.value = keys
    }

    suspend fun saveUserRecipe(json: RecipeJson) {
        dao.saveRecipe(UserRecipeEntity(json.id, AppJson.encodeToString(json)))
    }

    fun isOnboarded() = prefs.getBoolean("onboarded", false)
    fun setOnboarded() = prefs.edit().putBoolean("onboarded", true).apply()

    fun newUserRecipeId() = "u" + System.currentTimeMillis()

    suspend fun addToShopping(recipe: Recipe, factor: Double) {
        val existing = dao.shoppingNow()
        val toAdd = mutableListOf<ShoppingEntity>()
        recipe.lines.filter { !it.ingredient.st && it.grams > 0 }.forEach { line ->
            val name = line.ingredient.n
            val same = existing.firstOrNull { it.name == name && !it.checked }
            if (same != null) dao.setShoppingGrams(same.id, same.grams + line.grams * factor)
            else toAdd += ShoppingEntity(name = name, grams = line.grams * factor, fromRecipe = recipe.title, category = line.ingredient.cat)
        }
        if (toAdd.isNotEmpty()) dao.addShopping(toAdd)
    }

    // ---- Резервная копия ----

    suspend fun exportBackup(): String {
        val folders = dao.folders().first()
        val items = dao.folderItems().first()
        val backup = Backup(
            profile = profile.value,
            pantry = pantry.value,
            favorites = dao.favorites().first().map { FavoriteEntityDto(it.recipeId) },
            folders = folders.map { f -> FolderDto(f.name, f.emoji, items.filter { it.folderId == f.id }.map { it.recipeId }) },
            recipes = dao.userRecipes().first().map { it.json },
            weights = dao.weights().first().map { WeightDto(it.day, it.kg) },
            diary = dao.diarySince(0).first().map {
                DiaryDto(it.day, it.meal, it.title, it.recipeId, it.grams, it.kcal, it.protein, it.fat, it.carbs, it.sugar)
            },
        )
        return AppJson.encodeToString(backup)
    }

    /** Добавляет данные из копии к текущим (ничего не удаляет). */
    suspend fun importBackup(text: String) {
        val b = AppJson.decodeFromString<Backup>(text)
        saveProfile(b.profile)
        setPantry(pantry.value + b.pantry)
        b.favorites.forEach { dao.addFavorite(FavoriteEntity(it.id)) }
        val existing = dao.folders().first()
        b.folders.forEach { f ->
            val id = existing.firstOrNull { it.name == f.name }?.id ?: dao.addFolder(FolderEntity(name = f.name, emoji = f.emoji))
            f.items.forEach { dao.addToFolder(FolderItemEntity(id, it)) }
        }
        b.recipes.forEach { json ->
            val r = AppJson.decodeFromString<RecipeJson>(json)
            dao.saveRecipe(UserRecipeEntity(r.id, json))
        }
        b.weights.forEach { dao.setWeight(WeightEntity(it.day, it.kg)) }
        val days = dao.diarySince(0).first().map { it.day }.toSet()
        b.diary.filter { it.day !in days }.forEach {
            dao.addDiary(DiaryEntity(0, it.day, it.meal, it.title, it.recipeId, it.grams, it.kcal, it.protein, it.fat, it.carbs, it.sugar))
        }
    }

    @kotlinx.serialization.Serializable
    data class Backup(
        val profile: Profile,
        val pantry: Set<String>,
        val favorites: List<FavoriteEntityDto>,
        val folders: List<FolderDto>,
        val recipes: List<String>,
        val weights: List<WeightDto>,
        val diary: List<DiaryDto>,
    )

    @kotlinx.serialization.Serializable
    data class FavoriteEntityDto(val id: String)

    @kotlinx.serialization.Serializable
    data class FolderDto(val name: String, val emoji: String, val items: List<String>)

    @kotlinx.serialization.Serializable
    data class WeightDto(val day: Long, val kg: Double)

    @kotlinx.serialization.Serializable
    data class DiaryDto(
        val day: Long, val meal: String, val title: String, val recipeId: String?, val grams: Double,
        val kcal: Double, val protein: Double, val fat: Double, val carbs: Double, val sugar: Double,
    )
}
