package app.gurmangid.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Пакет рецептов, который приложение может скачать из интернета без переустановки. */
@Serializable
data class RecipePack(
    val id: String,
    val version: Int,
    val title: String = "",
    val ingredients: Map<String, Ingredient> = emptyMap(),
    val cuisines: List<Cuisine> = emptyList(),
    val recipes: List<RecipeJson> = emptyList(),
)

@Serializable
data class PackInfo(
    val id: String,
    val version: Int,
    val title: String,
    val count: Int = 0,
    val file: String,
    val minApp: Int = 1,
)

@Serializable
data class PackIndex(val packs: List<PackInfo> = emptyList())

object PackStore {
    /** Адрес каталога пакетов. Пустая строка: онлайн-обновления выключены. */
    const val INDEX_URL = "https://raw.githubusercontent.com/binkoiv-afk/gurmangid/main/packs/index.json"

    private fun dir(context: Context) = File(context.filesDir, "packs").apply { mkdirs() }

    fun installed(context: Context): List<RecipePack> =
        dir(context).listFiles { f -> f.extension == "json" }.orEmpty().sortedBy { it.name }.mapNotNull { f ->
            runCatching { AppJson.decodeFromString<RecipePack>(f.readText()) }.getOrNull()
        }

    fun installedVersions(context: Context): Map<String, Int> = installed(context).associate { it.id to it.version }

    private fun fetch(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15_000
        c.readTimeout = 60_000
        try {
            if (c.responseCode !in 200..299) error("Сервер ответил ${c.responseCode}")
            return c.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    data class UpdateResult(val updated: Int, val totalRecipes: Int)

    /** Скачивает новые и обновлённые пакеты. Возвращает число обновлённых пакетов. */
    suspend fun update(context: Context, appVersion: Int): UpdateResult = withContext(Dispatchers.IO) {
        check(INDEX_URL.isNotBlank()) { "Онлайн-база ещё не подключена" }
        val index = AppJson.decodeFromString<PackIndex>(fetch(INDEX_URL))
        val have = installedVersions(context)
        val base = INDEX_URL.substringBeforeLast('/') + "/"
        var updated = 0
        index.packs.filter { it.minApp <= appVersion && (have[it.id] ?: 0) < it.version }.forEach { info ->
            val text = fetch(if (info.file.startsWith("http")) info.file else base + info.file)
            AppJson.decodeFromString<RecipePack>(text) // проверяем, что файл корректный
            File(dir(context), "${info.id}.json").writeText(text)
            updated++
        }
        UpdateResult(updated, installed(context).sumOf { it.recipes.size })
    }
}
