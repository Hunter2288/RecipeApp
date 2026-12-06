package com.example.recipeapp.domain.recipes

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow

class GetRecipesStreamUseCase(private val repository: RecipeRepository) {
    operator fun invoke(): Flow<PagingData<Recipe>> = repository.getRecipesStream()
}
