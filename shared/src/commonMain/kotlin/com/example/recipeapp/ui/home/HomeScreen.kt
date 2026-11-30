package com.example.recipeapp.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.LoadState
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.cachedIn
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import co.touchlab.kermit.Logger
import com.example.recipeapp.data.local.preferences.SecureTokenStore
import com.example.recipeapp.domain.auth.GetUsernameUseCase
import com.example.recipeapp.domain.auth.SetLoggedInUseCase
import com.example.recipeapp.domain.onboarding.SetOnboardingCompletedUseCase
import com.example.recipeapp.domain.recipes.GetRecipesPageUseCase
import com.example.recipeapp.domain.recipes.Recipe
import com.example.recipeapp.ui.common.isTwoPaneLayout
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import recipeapp.shared.generated.resources.Res
import recipeapp.shared.generated.resources.home_welcome
import recipeapp.shared.generated.resources.repeat_onboarding
import recipeapp.shared.generated.resources.sign_out

data class HomeState(val username: String = "", val selectedRecipeId: Int? = null)

sealed interface HomeIntent {
    data object RepeatOnboarding : HomeIntent
    data object SignOut : HomeIntent
}

sealed interface HomeEffect {
    data object NavigateToOnboarding : HomeEffect
    data object NavigateToAuth : HomeEffect
}

class HomeViewModel(
    private val setOnboardingCompleted: SetOnboardingCompletedUseCase,
    private val setLoggedIn: SetLoggedInUseCase,
    private val tokenStore: SecureTokenStore,
    getUsername: GetUsernameUseCase,
    getRecipesPage: GetRecipesPageUseCase,
) : ViewModel() {
    private val log = Logger.withTag("Home")
    private val _state = MutableStateFlow(HomeState(username = getUsername()))
    val state: StateFlow<HomeState> = _state.asStateFlow()
    private val _effects = Channel<HomeEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    val recipes = Pager(
        config = PagingConfig(pageSize = 20, initialLoadSize = 20, enablePlaceholders = false),
        pagingSourceFactory = { RecipePagingSource(getRecipesPage) },
    ).flow.cachedIn(viewModelScope)

    fun selectRecipe(recipe: Recipe) {
        _state.value = _state.value.copy(selectedRecipeId = recipe.id)
    }

    fun clearSelectedRecipe() {
        _state.value = _state.value.copy(selectedRecipeId = null)
    }

    fun onIntent(intent: HomeIntent) {
        when (intent) {
            HomeIntent.RepeatOnboarding -> viewModelScope.launch {
                setOnboardingCompleted(false)
                log.i { "Reset onboarding for re-taking" }
                _effects.send(HomeEffect.NavigateToOnboarding)
            }
            HomeIntent.SignOut -> viewModelScope.launch {
                tokenStore.clear()
                setLoggedIn(isLoggedIn = false)
                log.i { "User signed out" }
                _effects.send(HomeEffect.NavigateToAuth)
            }
        }
    }
}

@Composable
fun HomeContainer(
    onNavigateToOnboarding: () -> Unit,
    onNavigateToAuth: () -> Unit,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val recipes = viewModel.recipes.collectAsLazyPagingItems()
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                HomeEffect.NavigateToOnboarding -> onNavigateToOnboarding()
                HomeEffect.NavigateToAuth -> onNavigateToAuth()
            }
        }
    }
    HomeScreen(state, recipes, viewModel::selectRecipe, viewModel::clearSelectedRecipe, viewModel::onIntent)
}

@Composable
fun HomeScreen(
    state: HomeState,
    recipes: LazyPagingItems<Recipe>,
    onSelectRecipe: (Recipe) -> Unit,
    onClearSelection: () -> Unit,
    onIntent: (HomeIntent) -> Unit,
) {
    val twoPane = isTwoPaneLayout()
    val selectedRecipe = recipes.itemSnapshotList.items.firstOrNull { it.id == state.selectedRecipeId }
    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (state.username.isNotBlank()) "${stringResource(Res.string.home_welcome)}, ${state.username}!"
                    else stringResource(Res.string.home_welcome),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text("Discover something delicious", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row {
                TextButton(onClick = { recipes.refresh() }) { Text("Refresh") }
                TextButton(onClick = { onIntent(HomeIntent.SignOut) }) { Text(stringResource(Res.string.sign_out)) }
            }
        }
        Spacer(Modifier.height(16.dp))
        if (twoPane) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                RecipeList(recipes, onSelectRecipe, Modifier.weight(0.9f))
                RecipeDetails(selectedRecipe, Modifier.weight(1.1f))
            }
        } else {
            if (selectedRecipe == null) {
                RecipeList(recipes, onSelectRecipe, Modifier.weight(1f))
            } else {
                TextButton(onClick = onClearSelection) { Text("← Recipes") }
                RecipeDetails(selectedRecipe, Modifier.weight(1f).fillMaxWidth())
            }
            TextButton(onClick = { onIntent(HomeIntent.RepeatOnboarding) }) {
                Text(stringResource(Res.string.repeat_onboarding))
            }
        }
    }
}

@Composable
private fun RecipeList(recipes: LazyPagingItems<Recipe>, onSelect: (Recipe) -> Unit, modifier: Modifier = Modifier) {
    LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(count = recipes.itemCount, key = recipes.itemKey { it.id }) { index ->
            recipes[index]?.let { recipe ->
                Card(onClick = { onSelect(recipe) }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(recipe.name, style = MaterialTheme.typography.titleMedium)
                        Text("${recipe.cuisine} · ${recipe.difficulty} · ★ ${recipe.rating}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        when (val append = recipes.loadState.append) {
            is LoadState.Loading -> item { LoadingIndicator() }
            is LoadState.Error -> item { LoadError(append.error.message ?: "Could not load more recipes", recipes::retry) }
            else -> Unit
        }
        when (val refresh = recipes.loadState.refresh) {
            is LoadState.Loading -> if (recipes.itemCount == 0) item { LoadingIndicator() }
            is LoadState.Error -> if (recipes.itemCount == 0) item { LoadError(refresh.error.message ?: "Could not load recipes", recipes::retry) }
            else -> Unit
        }
    }
}

@Composable
private fun LoadingIndicator() {
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
private fun LoadError(message: String, retry: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(message, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.error)
        TextButton(onClick = retry) { Text("Retry") }
    }
}

@Composable
private fun RecipeDetails(recipe: Recipe?, modifier: Modifier = Modifier) {
    Surface(modifier, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        if (recipe == null) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text("Select a recipe to see its details", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            Column(Modifier.fillMaxSize().padding(24.dp)) {
                Text(recipe.name, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(8.dp))
                Text("${recipe.cuisine} · ${recipe.difficulty} · ★ ${recipe.rating}")
                Text("${recipe.prepTimeMinutes + recipe.cookTimeMinutes} min · ${recipe.servings} servings")
                Spacer(Modifier.height(16.dp))
                Text("Ingredients", style = MaterialTheme.typography.titleMedium)
                recipe.ingredients.forEach { Text("• $it") }
                Spacer(Modifier.height(12.dp))
                Text("Instructions", style = MaterialTheme.typography.titleMedium)
                recipe.instructions.forEachIndexed { index, instruction -> Text("${index + 1}. $instruction") }
            }
        }
    }
}
