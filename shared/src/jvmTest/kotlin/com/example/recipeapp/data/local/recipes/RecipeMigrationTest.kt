package com.example.recipeapp.data.local.recipes

import androidx.room3.testing.MigrationTestHelper
import androidx.room3.Room
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Assume.assumeTrue

class RecipeMigrationTest {
    private val databasePath = Files.createTempDirectory("recipe-migration").resolve("recipes.db")

    @get:Rule
    val helper = MigrationTestHelper(
        schemaDirectoryPath = Path.of("schemas"),
        databasePath = databasePath,
        driver = BundledSQLiteDriver(),
        databaseClass = RecipeDatabase::class,
        databaseFactory = { RecipeDatabaseConstructor.initialize() },
    )

    @Test
    fun migrate1To2_addsReviewCountDefaultAndPreservesRecipe() = runTest {
        helper.createDatabase(1).apply {
            execSQL("""
                INSERT INTO recipes (id, name, cuisine, difficulty, prepTimeMinutes, cookTimeMinutes,
                    servings, rating, instructions, notes)
                VALUES (42, 'Old recipe', 'Ukrainian', 'Easy', 10, 20, 2, 4.5, 'Mix', '')
            """.trimIndent())
            close()
        }

        val connection = helper.runMigrationsAndValidate(2)
        connection.querySingleRow("SELECT name, cuisine, reviewCount FROM recipes WHERE id = 42") {
            assertEquals("Old recipe", getText(0))
            assertEquals("Ukrainian", getText(1))
            assertEquals(0, getInt(2))
        }
        connection.close()
    }

    @Test
    fun migrate2To3_renamesCuisineAndPreservesItsValue() = runTest {
        helper.createDatabase(2).apply {
            execSQL("""
                INSERT INTO recipes (id, name, cuisine, difficulty, prepTimeMinutes, cookTimeMinutes,
                    servings, rating, instructions, notes, reviewCount)
                VALUES (43, 'Renamed recipe', 'Italian', 'Medium', 15, 25, 3, 4.8, 'Bake', '', 7)
            """.trimIndent())
            close()
        }

        val connection = helper.runMigrationsAndValidate(3)
        connection.querySingleRow("SELECT name, cuisineName, reviewCount FROM recipes WHERE id = 43") {
            assertEquals("Renamed recipe", getText(0))
            assertEquals("Italian", getText(1))
            assertEquals(7, getInt(2))
        }
        connection.close()
    }

    @Test
    fun migrate1To3_runsAutomaticMigrationsInSequence() = runTest {
        helper.createDatabase(1).apply {
            execSQL("""
                INSERT INTO recipes (id, name, cuisine, difficulty, prepTimeMinutes, cookTimeMinutes,
                    servings, rating, instructions, notes)
                VALUES (44, 'Sequential recipe', 'Mexican', 'Easy', 5, 15, 2, 4.2, 'Cook', '')
            """.trimIndent())
            close()
        }

        val connection = helper.runMigrationsAndValidate(3)
        connection.querySingleRow("SELECT id, cuisineName, reviewCount FROM recipes WHERE id = 44") {
            assertEquals(44, getInt(0))
            assertEquals("Mexican", getText(1))
            assertEquals(0, getInt(2))
        }
        connection.close()
    }

    @Test
    fun migrate3To4_transformsIngredientAndPreservesItsIdAndParentId() = runTest {
        helper.createDatabase(3).apply {
            execSQL("""
                INSERT INTO recipes (id, name, cuisineName, difficulty, prepTimeMinutes, cookTimeMinutes,
                    servings, rating, instructions, notes, reviewCount)
                VALUES (55, 'Manual migration recipe', 'Thai', 'Easy', 5, 10, 2, 4.0, 'Mix', '', 3)
            """.trimIndent())
            execSQL("INSERT INTO recipe_ingredients (id, recipeId, ingredient) VALUES (9001, 55, '  Fresh Basil  ')")
            close()
        }

        val connection = helper.runMigrationsAndValidate(4, listOf(MIGRATION_3_4))
        connection.querySingleRow(
            "SELECT id, recipeId, ingredientText, ingredientSearchKey FROM recipe_ingredients WHERE id = 9001"
        ) {
            assertEquals(9001, getLong(0))
            assertEquals(55, getInt(1))
            assertEquals("  Fresh Basil  ", getText(2))
            assertEquals("fresh basil", getText(3))
        }
        connection.prepare("PRAGMA foreign_key_check").use { assertFalse(it.step()) }
        connection.close()
    }

    @Test
    fun migrate1To4_preservesRowsAcrossAllMigrations() = runTest {
        helper.createDatabase(1).apply {
            execSQL("""
                INSERT INTO recipes (id, name, cuisine, difficulty, prepTimeMinutes, cookTimeMinutes,
                    servings, rating, instructions, notes)
                VALUES (101, 'End-to-end recipe', 'Greek', 'Medium', 12, 18, 4, 4.9, 'Stir', '')
            """.trimIndent())
            execSQL("INSERT INTO recipe_ingredients (id, recipeId, ingredient) VALUES (9901, 101, '2 cups oats')")
            execSQL("""
                INSERT INTO recipe_metadata (recipeId, image, caloriesPerServing, tags, mealTypes, userId)
                VALUES (101, 'recipe.png', 250.0, 'quick', 'dinner', 7)
            """.trimIndent())
            close()
        }

        val connection = helper.runMigrationsAndValidate(4, listOf(MIGRATION_3_4))
        connection.querySingleRow("SELECT id, cuisineName, reviewCount FROM recipes WHERE id = 101") {
            assertEquals(101, getInt(0))
            assertEquals("Greek", getText(1))
            assertEquals(0, getInt(2))
        }
        connection.querySingleRow("SELECT id, recipeId, ingredientText, ingredientSearchKey FROM recipe_ingredients") {
            assertEquals(9901, getLong(0))
            assertEquals(101, getInt(1))
            assertEquals("2 cups oats", getText(2))
            assertEquals("2 cups oats", getText(3))
        }
        connection.querySingleRow("SELECT image, userId FROM recipe_metadata WHERE recipeId = 101") {
            assertEquals("recipe.png", getText(0))
            assertEquals(7, getInt(1))
        }
        connection.prepare("PRAGMA foreign_key_check").use { assertFalse(it.step()) }
        connection.close()
    }

    @Test
    fun appDatabaseBuilderRegistersManualMigration() = runTest {
        helper.createDatabase(1).apply {
            execSQL("""
                INSERT INTO recipes (id, name, cuisine, difficulty, prepTimeMinutes, cookTimeMinutes,
                    servings, rating, instructions, notes)
                VALUES (202, 'Builder recipe', 'Indian', 'Easy', 8, 12, 2, 4.1, 'Cook', '')
            """.trimIndent())
            execSQL("INSERT INTO recipe_ingredients (id, recipeId, ingredient) VALUES (20201, 202, 'Cumin')")
            close()
        }

        val database = getRoomDatabase(Room.databaseBuilder<RecipeDatabase>(databasePath.toString()))
        val saved = database.recipeDao().observeRecipesWithIngredients().first()
        assertEquals("Indian", saved.single().recipe.cuisineName)
        assertEquals("cumin", database.ingredientDao().search("CUMIN").single().ingredientSearchKey)
        database.close()
    }

    @Test
    fun migrateLegacyLocalDatabaseFromV1ThroughAppBuilder() = runTest {
        val legacyPath = System.getenv("RECIPEAPP_LEGACY_DB")
        assumeTrue("Set RECIPEAPP_LEGACY_DB to run against a copy of a real v1 database", legacyPath != null)
        val source = Path.of(requireNotNull(legacyPath))
        assumeTrue("Legacy database fixture does not exist", Files.exists(source))

        val sourceConnection = BundledSQLiteDriver().open(source.toAbsolutePath().toString())
        val oldRecipes = sourceConnection.readRows("SELECT id, name, cuisine FROM recipes ORDER BY id", 3)
        val oldIngredients = sourceConnection.readRows(
            "SELECT id, recipeId, ingredient FROM recipe_ingredients ORDER BY id", 3
        )
        val oldMetadata = sourceConnection.readRows("SELECT recipeId, image, userId FROM recipe_metadata ORDER BY recipeId", 3)
        sourceConnection.close()

        val destination = Files.createTempDirectory("recipe-legacy-migration").resolve("recipes.db")
        Files.copy(source, destination, StandardCopyOption.REPLACE_EXISTING)
        val database = getRoomDatabase(Room.databaseBuilder<RecipeDatabase>(destination.toString()))
        val migratedRecipes = database.recipeDao().observeRecipesWithMetadata().first()
        val migratedIngredients = database.ingredientDao().observeAll().first()
        val migratedMetadata = database.recipeMetadataDao().observeAll().first()

        assertEquals(oldRecipes.associate { it[0] to it[1] }, migratedRecipes.associate { it.recipe.id.toString() to it.recipe.name })
        assertEquals(oldRecipes.associate { it[0] to it[2] }, migratedRecipes.associate { it.recipe.id.toString() to it.recipe.cuisineName })
        assertTrue(migratedRecipes.all { it.recipe.reviewCount == 0 })
        assertEquals(
            oldIngredients.associate { it[0] to (it[1] to it[2]) },
            migratedIngredients.associate { it.id.toString() to (it.recipeId.toString() to it.ingredientText) },
        )
        assertTrue(migratedIngredients.all { it.ingredientSearchKey == it.ingredientText.trim().lowercase() })
        assertEquals(oldMetadata.associate { it[0] to (it[1] to it[2]) }, migratedMetadata.associate {
            it.recipeId.toString() to (it.image to it.userId.toString())
        })
        database.close()
    }
}

internal fun SQLiteConnection.querySingleRow(sql: String, block: SQLiteStatement.() -> Unit) {
    prepare(sql).use { statement ->
        assertTrue(statement.step(), "Expected a row for: $sql")
        statement.block()
    }
}

private fun SQLiteConnection.readRows(sql: String, columnCount: Int): List<List<String>> = buildList {
    prepare(sql).use { statement ->
        while (statement.step()) add((0 until columnCount).map(statement::getText))
    }
}
