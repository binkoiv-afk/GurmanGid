package app.gurmangid.data

import android.content.Context
import kotlinx.serialization.Serializable

@Serializable
data class TipCategory(val id: Int, val name: String, val emoji: String)

@Serializable
data class Tip(val c: Int, val t: String)

@Serializable
data class TipsFile(val categories: List<TipCategory>, val tips: List<Tip>)

@Serializable
data class Article(
    val id: String,
    val title: String,
    val emoji: String,
    val group: String,
    val text: List<String>,
    val facts: List<String> = emptyList(),
)

/** Лайфхаки и статьи «История кухонь мира» из assets. */
class Knowledge(val categories: List<TipCategory>, val tips: List<Tip>, val articles: List<Article>) {
    fun category(id: Int) = categories.firstOrNull { it.id == id }
    fun article(id: String) = articles.firstOrNull { it.id == id }

    companion object {
        fun load(context: Context): Knowledge {
            fun read(path: String) = context.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
            val t = AppJson.decodeFromString<TipsFile>(read("tips.json"))
            val a = AppJson.decodeFromString<List<Article>>(read("history.json"))
            return Knowledge(t.categories, t.tips, a)
        }
    }
}
