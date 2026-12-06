package com.example.recipeapp.data.local.recipes

import androidx.room3.ConstructedBy
import androidx.room3.AutoMigration
import androidx.room3.RenameColumn
import androidx.room3.ColumnInfo
import androidx.room3.Dao
import androidx.room3.Database
import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Relation
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.room3.Transaction
import androidx.room3.Update
import androidx.room3.migration.AutoMigrationSpec
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val cuisineName: String,
    val difficulty: String,
    val prepTimeMinutes: Int,
    val cookTimeMinutes: Int,
    val servings: Int,
    val rating: Double,
    val instructions: String,
    // Deliberately extra column for the migration exercise in the next lab.
    val notes: String = "",
    @ColumnInfo(defaultValue = "0") val reviewCount: Int = 0,
)

@Entity(
    tableName = "recipe_ingredients",
    foreignKeys = [ForeignKey(
        entity = RecipeEntity::class,
        parentColumns = ["id"],
        childColumns = ["recipeId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("recipeId")],
)
data class IngredientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recipeId: Int,
    val ingredientText: String,
    val ingredientSearchKey: String,
)

@Entity(
    tableName = "recipe_metadata",
    foreignKeys = [ForeignKey(
        entity = RecipeEntity::class,
        parentColumns = ["id"],
        childColumns = ["recipeId"],
        onDelete = ForeignKey.CASCADE,
    )],
)
data class RecipeMetadataEntity(
    @PrimaryKey val recipeId: Int,
    val image: String,
    val caloriesPerServing: Double,
    val tags: String,
    val mealTypes: String,
    val userId: Int,
)

data class RecipeWithIngredients(
    @Embedded val recipe: RecipeEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["recipeId"])
    val ingredients: List<IngredientEntity>,
)

data class RecipeWithMetadata(
    @Embedded val recipe: RecipeEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["recipeId"])
    val metadata: RecipeMetadataEntity?,
)

@Dao
interface RecipeDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipe(recipe: RecipeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIngredients(ingredients: List<IngredientEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMetadata(metadata: RecipeMetadataEntity)

    @Query("DELETE FROM recipes WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("SELECT * FROM recipes ORDER BY name")
    fun observeAll(): Flow<List<RecipeEntity>>

    @Query("SELECT id FROM recipes")
    fun observeSavedIds(): Flow<List<Int>>

    @Query("SELECT EXISTS(SELECT 1 FROM recipes WHERE id = :id)")
    suspend fun isSaved(id: Int): Boolean

    @Transaction
    @Query("SELECT * FROM recipes ORDER BY name")
    fun observeRecipesWithIngredients(): Flow<List<RecipeWithIngredients>>

    @Transaction
    @Query("SELECT * FROM recipes ORDER BY name")
    fun observeRecipesWithMetadata(): Flow<List<RecipeWithMetadata>>

    @Transaction
    suspend fun save(recipe: RecipeEntity, ingredients: List<IngredientEntity>, metadata: RecipeMetadataEntity) {
        insertRecipe(recipe)
        deleteIngredientsForRecipe(recipe.id)
        insertIngredients(ingredients)
        insertMetadata(metadata)
    }

    @Query("DELETE FROM recipe_ingredients WHERE recipeId = :recipeId")
    suspend fun deleteIngredientsForRecipe(recipeId: Int)
}

@Dao
interface IngredientDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(ingredient: IngredientEntity)

    @Update
    suspend fun update(ingredient: IngredientEntity)

    @Query("DELETE FROM recipe_ingredients WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM recipe_ingredients ORDER BY recipeId, id")
    fun observeAll(): Flow<List<IngredientEntity>>

    @Query("SELECT * FROM recipe_ingredients WHERE ingredientSearchKey LIKE '%' || lower(:query) || '%' ORDER BY recipeId, id")
    suspend fun search(query: String): List<IngredientEntity>
}

@Dao
interface RecipeMetadataDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(metadata: RecipeMetadataEntity)

    @Update
    suspend fun update(metadata: RecipeMetadataEntity)

    @Query("DELETE FROM recipe_metadata WHERE recipeId = :recipeId")
    suspend fun deleteById(recipeId: Int)

    @Query("SELECT * FROM recipe_metadata ORDER BY recipeId")
    fun observeAll(): Flow<List<RecipeMetadataEntity>>
}

@RenameColumn(tableName = "recipes", fromColumnName = "cuisine", toColumnName = "cuisineName")
class RecipeMigration2To3 : AutoMigrationSpec

@Database(
    entities = [RecipeEntity::class, IngredientEntity::class, RecipeMetadataEntity::class],
    version = 4,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3, spec = RecipeMigration2To3::class),
    ],
)
@ConstructedBy(RecipeDatabaseConstructor::class)
abstract class RecipeDatabase : RoomDatabase() {
    abstract fun recipeDao(): RecipeDao
    abstract fun ingredientDao(): IngredientDao
    abstract fun recipeMetadataDao(): RecipeMetadataDao
}

@Suppress("KotlinNoActualForExpect")
expect object RecipeDatabaseConstructor : RoomDatabaseConstructor<RecipeDatabase> {
    override fun initialize(): RecipeDatabase
}

fun getRoomDatabase(builder: RoomDatabase.Builder<RecipeDatabase>): RecipeDatabase =
    builder
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .addMigrations(MIGRATION_3_4)
        .build()

expect fun getDatabaseBuilder(): RoomDatabase.Builder<RecipeDatabase>
