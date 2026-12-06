package com.example.recipeapp.domain.recipes

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

data class Recipe(
    val id: Int,
    val name: String,
    val cuisine: String,
    val difficulty: String,
    val prepTimeMinutes: Int,
    val cookTimeMinutes: Int,
    val servings: Int,
    val rating: Double,
    val ingredients: List<String>,
    val instructions: List<String>,
    val image: String = "",
    val caloriesPerServing: Double = 0.0,
    val tags: List<String> = emptyList(),
    val mealTypes: List<String> = emptyList(),
    val userId: Int = 0,
    val reviewCount: Int = 0,
)

data class RecipePage(val recipes: List<Recipe>, val total: Int, val skip: Int, val limit: Int)

interface RecipeRepository {
    suspend fun getRecipes(limit: Int, offset: Int): Result<RecipePage>
    fun getRecipesStream(): Flow<PagingData<Recipe>>
    fun observeSavedIds(): Flow<List<Int>> = emptyFlow()
    fun observeSavedRecipes(): Flow<List<Recipe>> = emptyFlow()
    suspend fun toggleSaved(recipe: Recipe) {}
}

class GetRecipesPageUseCase(private val repository: RecipeRepository) {
    suspend operator fun invoke(limit: Int, offset: Int): Result<RecipePage> =
        repository.getRecipes(limit, offset)
}

class ObserveSavedRecipesUseCase(private val repository: RecipeRepository) {
    operator fun invoke(): Flow<List<Recipe>> = repository.observeSavedRecipes()
}

class ObserveSavedRecipeIdsUseCase(private val repository: RecipeRepository) {
    operator fun invoke(): Flow<List<Int>> = repository.observeSavedIds()
}

class ToggleSavedRecipeUseCase(private val repository: RecipeRepository) {
    suspend operator fun invoke(recipe: Recipe) = repository.toggleSaved(recipe)
}
