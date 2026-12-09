package com.example.recipeapp.data.remote.recipes

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.example.recipeapp.domain.recipes.GetRecipesPageUseCase
import com.example.recipeapp.domain.recipes.Recipe
import com.example.recipeapp.domain.recipes.RecipePage
import com.example.recipeapp.domain.recipes.RecipeRepository
import com.example.recipeapp.data.local.recipes.IngredientEntity
import com.example.recipeapp.data.local.recipes.RecipeDao
import com.example.recipeapp.data.local.recipes.RecipeEntity
import com.example.recipeapp.data.local.recipes.RecipeMetadataEntity
import com.example.recipeapp.ui.home.RecipePagingSource
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

@Serializable
private data class RecipesResponse(val recipes: List<RecipeDto>, val total: Int, val skip: Int, val limit: Int)

@Serializable
internal data class RecipeDto(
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
    val image: String = "",
    val caloriesPerServing: Double = 0.0,
    val tags: List<String> = emptyList(),
    val mealType: List<String> = emptyList(),
    val userId: Int = 0,
    val reviewCount: Int = 0,
)

internal fun RecipeDto.toDomain() = Recipe(
    id, name, cuisine, difficulty, prepTimeMinutes, cookTimeMinutes, servings, rating, ingredients, instructions,
    image, caloriesPerServing, tags, mealType, userId, reviewCount,
)

class RecipeRepositoryNetwork(private val client: HttpClient, private val recipeDao: RecipeDao) : RecipeRepository {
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

    override fun getRecipesStream(): Flow<PagingData<Recipe>> {
        return Pager(
            config = PagingConfig(pageSize = 20, initialLoadSize = 20, enablePlaceholders = false),
            pagingSourceFactory = { RecipePagingSource(GetRecipesPageUseCase(this)) },
        ).flow
    }

    override fun observeSavedIds(): Flow<List<Int>> = recipeDao.observeSavedIds()

    override fun observeSavedRecipes(): Flow<List<Recipe>> = combine(
        recipeDao.observeRecipesWithIngredients(), recipeDao.observeRecipesWithMetadata(),
    ) { ingredients, metadata ->
        val metadataById = metadata.associateBy { it.recipe.id }
        ingredients.map { item ->
            val detail = metadataById[item.recipe.id]?.metadata
            Recipe(item.recipe.id, item.recipe.name, item.recipe.cuisineName, item.recipe.difficulty,
                item.recipe.prepTimeMinutes, item.recipe.cookTimeMinutes, item.recipe.servings, item.recipe.rating,
                item.ingredients.map { it.ingredientText }, item.recipe.instructions.split("\n").filter(String::isNotBlank),
                detail?.image.orEmpty(), detail?.caloriesPerServing ?: 0.0,
                detail?.tags?.split("\n")?.filter(String::isNotBlank).orEmpty(),
                detail?.mealTypes?.split("\n")?.filter(String::isNotBlank).orEmpty(), detail?.userId ?: 0,
                item.recipe.reviewCount)
        }
    }

    override suspend fun toggleSaved(recipe: Recipe) {
        if (recipeDao.isSaved(recipe.id)) recipeDao.deleteById(recipe.id)
        else recipeDao.save(
            RecipeEntity(recipe.id, recipe.name, recipe.cuisine, recipe.difficulty, recipe.prepTimeMinutes,
                recipe.cookTimeMinutes, recipe.servings, recipe.rating, recipe.instructions.joinToString("\n"),
                reviewCount = recipe.reviewCount),
            recipe.ingredients.map {
                IngredientEntity(
                    recipeId = recipe.id,
                    ingredientText = it,
                    ingredientSearchKey = it.trim().lowercase(),
                )
            },
            RecipeMetadataEntity(recipe.id, recipe.image, recipe.caloriesPerServing, recipe.tags.joinToString("\n"),
                recipe.mealTypes.joinToString("\n"), recipe.userId),
        )
    }
}
