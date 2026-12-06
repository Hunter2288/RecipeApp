package com.example.recipeapp.data.local.recipes

import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import org.junit.Rule

class RecipeMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(
        schemaDirectoryPath = Path.of("schemas"),
        databasePath = Files.createTempDirectory("recipe-migration").resolve("recipes.db"),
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
}

internal fun SQLiteConnection.querySingleRow(sql: String, block: SQLiteStatement.() -> Unit) {
    prepare(sql).use { statement ->
        assertTrue(statement.step(), "Expected a row for: $sql")
        statement.block()
    }
}
