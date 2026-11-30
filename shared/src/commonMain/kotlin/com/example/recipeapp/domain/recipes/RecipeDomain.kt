package com.example.recipeapp.domain.recipes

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
)

data class RecipePage(val recipes: List<Recipe>, val total: Int, val skip: Int, val limit: Int)

interface RecipeRepository {
    suspend fun getRecipes(limit: Int, offset: Int): Result<RecipePage>
}

class GetRecipesPageUseCase(private val repository: RecipeRepository) {
    suspend operator fun invoke(limit: Int, offset: Int): Result<RecipePage> =
        repository.getRecipes(limit, offset)
}
