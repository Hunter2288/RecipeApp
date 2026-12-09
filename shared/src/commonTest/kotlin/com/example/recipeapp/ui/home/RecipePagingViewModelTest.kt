package com.example.recipeapp.ui.home

import androidx.paging.PagingData
import com.example.recipeapp.MainDispatcherTest
import com.example.recipeapp.domain.recipes.GetRecipesStreamUseCase
import com.example.recipeapp.domain.recipes.ObserveSavedRecipeIdsUseCase
import com.example.recipeapp.domain.recipes.ObserveSavedRecipesUseCase
import com.example.recipeapp.domain.recipes.Recipe
import com.example.recipeapp.domain.recipes.RecipePage
import com.example.recipeapp.domain.recipes.RecipeRepository
import com.example.recipeapp.domain.recipes.ToggleSavedRecipeUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class RecipePagingViewModelTest : MainDispatcherTest() {
    @Test
    fun observesSavedIdsAndSelectionEffect() = runViewModelTest {
        val repository = FakeRecipeRepository()
        val viewModel = createViewModel(repository)
        advanceUntilIdle()

        assertEquals(setOf(4), viewModel.state.value.savedIds)
        val recipe = sampleRecipe()
        viewModel.onIntent(RecipePagingIntent.SelectRecipe(recipe))

        assertEquals(4, viewModel.state.value.selectedRecipeId)
        assertEquals(RecipePagingEffect.RecipeSelected(recipe), viewModel.effects.first())
    }

    @Test
    fun toggleSavedIntentCallsRepository() = runViewModelTest {
        val repository = FakeRecipeRepository()
        val viewModel = createViewModel(repository)
        val recipe = sampleRecipe()

        viewModel.onIntent(RecipePagingIntent.ToggleSaved(recipe))
        advanceUntilIdle()

        assertEquals(listOf(recipe), repository.toggled)
    }

    private fun createViewModel(repository: FakeRecipeRepository) = RecipePagingViewModel(
        GetRecipesStreamUseCase(repository),
        ObserveSavedRecipeIdsUseCase(repository),
        ObserveSavedRecipesUseCase(repository),
        ToggleSavedRecipeUseCase(repository),
    )
}

private class FakeRecipeRepository : RecipeRepository {
    val toggled = mutableListOf<Recipe>()
    override suspend fun getRecipes(limit: Int, offset: Int) =
        Result.success(RecipePage(emptyList(), 0, offset, limit))
    override fun getRecipesStream(): Flow<PagingData<Recipe>> = flowOf(PagingData.empty())
    override fun observeSavedIds(): Flow<List<Int>> = flowOf(listOf(4))
    override fun observeSavedRecipes(): Flow<List<Recipe>> = flowOf(emptyList())
    override suspend fun toggleSaved(recipe: Recipe) { toggled += recipe }
}

private fun sampleRecipe() = Recipe(4, "Soup", "Ukrainian", "Easy", 10, 20, 2, 4.5, emptyList(), emptyList())
