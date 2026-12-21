package app.gurmangid.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val emoji: String = "📁",
    val created: Long = System.currentTimeMillis(),
)

@Entity(tableName = "folder_items", primaryKeys = ["folderId", "recipeId"])
data class FolderItemEntity(
    val folderId: Long,
    val recipeId: String,
    val added: Long = System.currentTimeMillis(),
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val recipeId: String,
    val added: Long = System.currentTimeMillis(),
)

@Entity(tableName = "user_recipes")
data class UserRecipeEntity(
    @PrimaryKey val id: String,
    val json: String,
    val updated: Long = System.currentTimeMillis(),
)

@Entity(tableName = "diary")
data class DiaryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: Long,          // LocalDate.toEpochDay()
    val meal: String,       // breakfast, lunch, dinner, snack
    val title: String,
    val recipeId: String?,
    val grams: Double,
    val kcal: Double,
    val protein: Double,
    val fat: Double,
    val carbs: Double,
    val sugar: Double,
)

@Entity(tableName = "weight")
data class WeightEntity(
    @PrimaryKey val day: Long,
    val kg: Double,
)

@Entity(tableName = "water")
data class WaterEntity(
    @PrimaryKey val day: Long,
    val ml: Int,
)

@Entity(tableName = "shopping")
data class ShoppingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val grams: Double,
    val unit: String = "г",
    val fromRecipe: String? = null,
    val category: String = "other",
    val checked: Boolean = false,
)

@Dao
interface UserDao {
    // Избранное
    @Query("SELECT * FROM favorites ORDER BY added DESC")
    fun favorites(): Flow<List<FavoriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(f: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE recipeId = :id")
    suspend fun removeFavorite(id: String)

    // Папки
    @Query("SELECT * FROM folders ORDER BY created")
    fun folders(): Flow<List<FolderEntity>>

    @Insert
    suspend fun addFolder(f: FolderEntity): Long

    @Query("UPDATE folders SET name = :name, emoji = :emoji WHERE id = :id")
    suspend fun renameFolder(id: Long, name: String, emoji: String)

    @Query("DELETE FROM folders WHERE id = :id")
    suspend fun deleteFolderRow(id: Long)

    @Query("DELETE FROM folder_items WHERE folderId = :id")
    suspend fun clearFolder(id: Long)

    @Query("SELECT * FROM folder_items")
    fun folderItems(): Flow<List<FolderItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addToFolder(i: FolderItemEntity)

    @Query("DELETE FROM folder_items WHERE folderId = :folderId AND recipeId = :recipeId")
    suspend fun removeFromFolder(folderId: Long, recipeId: String)

    // Свои рецепты
    @Query("SELECT * FROM user_recipes ORDER BY updated DESC")
    fun userRecipes(): Flow<List<UserRecipeEntity>>

    @Upsert
    suspend fun saveRecipe(r: UserRecipeEntity)

    @Query("DELETE FROM user_recipes WHERE id = :id")
    suspend fun deleteRecipe(id: String)

    // Дневник
    @Query("SELECT * FROM diary WHERE day = :day ORDER BY id")
    fun diary(day: Long): Flow<List<DiaryEntity>>

    @Query("SELECT * FROM diary WHERE day >= :from ORDER BY day")
    fun diarySince(from: Long): Flow<List<DiaryEntity>>

    @Insert
    suspend fun addDiary(e: DiaryEntity)

    @Query("DELETE FROM diary WHERE id = :id")
    suspend fun deleteDiary(id: Long)

    // Вес и вода
    @Query("SELECT * FROM weight ORDER BY day")
    fun weights(): Flow<List<WeightEntity>>

    @Upsert
    suspend fun setWeight(w: WeightEntity)

    @Query("DELETE FROM weight WHERE day = :day")
    suspend fun deleteWeight(day: Long)

    @Query("SELECT * FROM water WHERE day = :day")
    fun water(day: Long): Flow<WaterEntity?>

    @Upsert
    suspend fun setWater(w: WaterEntity)

    // Покупки
    @Query("SELECT * FROM shopping ORDER BY checked, id")
    fun shopping(): Flow<List<ShoppingEntity>>

    @Insert
    suspend fun addShopping(items: List<ShoppingEntity>)

    @Query("UPDATE shopping SET checked = :checked WHERE id = :id")
    suspend fun checkShopping(id: Long, checked: Boolean)

    @Query("DELETE FROM shopping WHERE id = :id")
    suspend fun deleteShopping(id: Long)

    @Query("DELETE FROM shopping WHERE checked = 1")
    suspend fun clearCheckedShopping()

    @Query("SELECT * FROM shopping")
    suspend fun shoppingNow(): List<ShoppingEntity>

    @Query("UPDATE shopping SET grams = :grams WHERE id = :id")
    suspend fun setShoppingGrams(id: Long, grams: Double)
}

@Database(
    entities = [
        FolderEntity::class, FolderItemEntity::class, FavoriteEntity::class, UserRecipeEntity::class,
        DiaryEntity::class, WeightEntity::class, WaterEntity::class, ShoppingEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AppDb : RoomDatabase() {
    abstract fun dao(): UserDao

    companion object {
        fun create(context: Context) =
            Room.databaseBuilder(context, AppDb::class.java, "gurmangid.db").build()
    }
}
