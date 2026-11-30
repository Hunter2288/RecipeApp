package com.example.recipeapp.ui.home

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.example.recipeapp.domain.recipes.GetRecipesPageUseCase
import com.example.recipeapp.domain.recipes.Recipe

class RecipePagingSource(private val getRecipesPage: GetRecipesPageUseCase) : PagingSource<Int, Recipe>() {
    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Recipe> {
        val offset = params.key ?: 0
        return getRecipesPage(params.loadSize, offset).fold(
            onSuccess = { page ->
                LoadResult.Page(
                    data = page.recipes,
                    prevKey = if (offset == 0) null else (offset - params.loadSize).coerceAtLeast(0),
                    nextKey = if (offset + page.recipes.size >= page.total || page.recipes.isEmpty()) null
                    else offset + page.recipes.size,
                )
            },
            onFailure = { LoadResult.Error(it) },
        )
    }

    override fun getRefreshKey(state: PagingState<Int, Recipe>): Int? = null
}
