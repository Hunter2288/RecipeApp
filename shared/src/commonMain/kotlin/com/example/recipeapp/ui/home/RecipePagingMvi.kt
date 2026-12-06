package com.example.recipeapp.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.example.recipeapp.domain.recipes.GetRecipesStreamUseCase
import com.example.recipeapp.domain.recipes.Recipe
import com.example.recipeapp.domain.recipes.ObserveSavedRecipeIdsUseCase
import com.example.recipeapp.domain.recipes.ObserveSavedRecipesUseCase
import com.example.recipeapp.domain.recipes.ToggleSavedRecipeUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RecipePagingState(
    val selectedRecipeId: Int? = null,
    val savedIds: Set<Int> = emptySet(),
)

sealed interface RecipePagingIntent {
    data class SelectRecipe(val recipe: Recipe) : RecipePagingIntent
    data object ClearSelection : RecipePagingIntent
    data class ToggleSaved(val recipe: Recipe) : RecipePagingIntent
}

sealed interface RecipePagingEffect {
    data class RecipeSelected(val recipe: Recipe) : RecipePagingEffect
}

class RecipePagingViewModel(
    getRecipesStream: GetRecipesStreamUseCase,
    observeSavedIds: ObserveSavedRecipeIdsUseCase,
    observeSavedRecipes: ObserveSavedRecipesUseCase,
    private val toggleSaved: ToggleSavedRecipeUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(RecipePagingState())
    val state: StateFlow<RecipePagingState> = _state.asStateFlow()

    private val _effects = Channel<RecipePagingEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    val recipesStream: Flow<PagingData<Recipe>> = getRecipesStream().cachedIn(viewModelScope)
    val savedRecipes: Flow<List<Recipe>> = observeSavedRecipes()

    fun onIntent(intent: RecipePagingIntent) {
        when (intent) {
            is RecipePagingIntent.ToggleSaved -> viewModelScope.launch { toggleSaved(intent.recipe) }
            is RecipePagingIntent.SelectRecipe -> {
                _state.update { it.copy(selectedRecipeId = intent.recipe.id) }
                _effects.trySend(RecipePagingEffect.RecipeSelected(intent.recipe))
            }
            RecipePagingIntent.ClearSelection -> {
                _state.update { it.copy(selectedRecipeId = null) }
            }
        }
    }

    init {
        viewModelScope.launch {
            observeSavedIds().collect { ids -> _state.update { it.copy(savedIds = ids.toSet()) } }
        }
    }
}
