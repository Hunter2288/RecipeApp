package com.example.recipeapp.data.remote.recipes

import com.example.recipeapp.domain.recipes.Recipe
import com.example.recipeapp.domain.recipes.RecipePage
import com.example.recipeapp.domain.recipes.RecipeRepository
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable

@Serializable
private data class RecipesResponse(val recipes: List<RecipeDto>, val total: Int, val skip: Int, val limit: Int)

@Serializable
private data class RecipeDto(
    val id: Int,
    val name: String,
    val cuisine: String = "",
    val difficulty: String = "",
    val prepTimeMinutes: Int = 0,
    val cookTimeMinutes: Int = 0,
    val servings: Int = 0,
    val rating: Double = 0.0,
    val ingredients: List<String> = emptyList(),
    val instructions: List<String> = emptyList(),
)

private fun RecipeDto.toDomain() = Recipe(
    id, name, cuisine, difficulty, prepTimeMinutes, cookTimeMinutes, servings, rating, ingredients, instructions
)

class RecipeRepositoryNetwork(private val client: HttpClient) : RecipeRepository {
    override suspend fun getRecipes(limit: Int, offset: Int): Result<RecipePage> = try {
        val response = client.get("https://dummyjson.com/recipes") {
            parameter("limit", limit)
            parameter("skip", offset)
        }
        check(response.status.isSuccess()) { "Could not load recipes (${response.status.value})" }
        val page = response.body<RecipesResponse>()
        Result.success(RecipePage(page.recipes.map(RecipeDto::toDomain), page.total, page.skip, page.limit))
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }
}
