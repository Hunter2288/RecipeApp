package com.example.recipeapp.data.local.recipes

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RecipeDatabaseInstrumentedTest {
    @Test
    fun saveObserveAndDeleteRecipeWithRelatedRows() = runTest {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder<RecipeDatabase>(context)
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()

        try {
            val recipe = RecipeEntity(
                id = 701,
                name = "Test borshch",
                cuisineName = "Ukrainian",
                difficulty = "Easy",
                prepTimeMinutes = 15,
                cookTimeMinutes = 40,
                servings = 4,
                rating = 4.7,
                instructions = "Cook vegetables",
            )
            val ingredient = IngredientEntity(
                recipeId = recipe.id,
                ingredientText = "Beetroot",
                ingredientSearchKey = "beetroot",
            )
            val metadata = RecipeMetadataEntity(
                recipeId = recipe.id,
                image = "borshch.jpg",
                caloriesPerServing = 220.0,
                tags = "soup",
                mealTypes = "dinner",
                userId = 5,
            )

            database.recipeDao().save(recipe, listOf(ingredient), metadata)

            val withIngredients = database.recipeDao().observeRecipesWithIngredients().first().single()
            val withMetadata = database.recipeDao().observeRecipesWithMetadata().first().single()
            assertEquals("Test borshch", withIngredients.recipe.name)
            assertEquals(listOf("Beetroot"), withIngredients.ingredients.map { it.ingredientText })
            assertEquals("borshch.jpg", withMetadata.metadata?.image)
            assertTrue(database.recipeDao().isSaved(recipe.id))

            database.recipeDao().deleteById(recipe.id)

            assertEquals(emptyList(), database.ingredientDao().observeAll().first())
            assertEquals(emptyList(), database.recipeMetadataDao().observeAll().first())
            assertEquals(false, database.recipeDao().isSaved(recipe.id))
        } finally {
            database.close()
        }
    }
}
