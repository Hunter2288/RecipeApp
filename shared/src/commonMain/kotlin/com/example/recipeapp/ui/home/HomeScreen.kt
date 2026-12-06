package com.example.recipeapp.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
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
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import co.touchlab.kermit.Logger
import com.example.recipeapp.data.local.preferences.SecureTokenStore
import com.example.recipeapp.domain.auth.GetUsernameUseCase
import com.example.recipeapp.domain.auth.SetLoggedInUseCase
import com.example.recipeapp.domain.onboarding.SetOnboardingCompletedUseCase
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

data class HomeState(val username: String = "")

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
) : ViewModel() {
    private val log = Logger.withTag("Home")
    private val _state = MutableStateFlow(HomeState(username = getUsername()))
    val state: StateFlow<HomeState> = _state.asStateFlow()
    private val _effects = Channel<HomeEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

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
    homeViewModel: HomeViewModel = koinViewModel(),
    recipePagingViewModel: RecipePagingViewModel = koinViewModel(),
) {
    val homeState by homeViewModel.state.collectAsState()
    val pagingState by recipePagingViewModel.state.collectAsState()
    val recipes = recipePagingViewModel.recipesStream.collectAsLazyPagingItems()
    val savedRecipes by recipePagingViewModel.savedRecipes.collectAsState(emptyList())

    LaunchedEffect(Unit) {
        homeViewModel.effects.collect { effect ->
            when (effect) {
                HomeEffect.NavigateToOnboarding -> onNavigateToOnboarding()
                HomeEffect.NavigateToAuth -> onNavigateToAuth()
            }
        }
    }

    HomeScreen(
        homeState = homeState,
        pagingState = pagingState,
        recipes = recipes,
        savedRecipes = savedRecipes,
        onPagingIntent = recipePagingViewModel::onIntent,
        onHomeIntent = homeViewModel::onIntent,
    )
}

@Composable
fun HomeScreen(
    homeState: HomeState,
    pagingState: RecipePagingState,
    recipes: LazyPagingItems<Recipe>,
    savedRecipes: List<Recipe>,
    onPagingIntent: (RecipePagingIntent) -> Unit,
    onHomeIntent: (HomeIntent) -> Unit,
) {
    val twoPane = isTwoPaneLayout()
    var selectedTab by remember { mutableIntStateOf(0) }
    val selectedRecipe = recipes.itemSnapshotList.items.firstOrNull { it.id == pagingState.selectedRecipeId }
    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (homeState.username.isNotBlank()) "${stringResource(Res.string.home_welcome)}, ${homeState.username}!"
                    else stringResource(Res.string.home_welcome),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text("Discover something delicious", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row {
                TextButton(onClick = { recipes.refresh() }) { Text("Refresh") }
                TextButton(onClick = { onHomeIntent(HomeIntent.SignOut) }) { Text(stringResource(Res.string.sign_out)) }
            }
        }
        Spacer(Modifier.height(16.dp))
        if (selectedTab == 1) {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(savedRecipes.size, key = { savedRecipes[it].id }) { index ->
                    val recipe = savedRecipes[index]
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(recipe.name, style = MaterialTheme.typography.titleMedium)
                            Text("${recipe.cuisine} · ${recipe.caloriesPerServing} kcal / serving", style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { onPagingIntent(RecipePagingIntent.ToggleSaved(recipe)) }) {
                            Text("\u2665")
                        }
                    }
                }
                if (savedRecipes.isEmpty()) item { Text("No saved recipes yet", Modifier.padding(16.dp)) }
            }
        } else if (twoPane) {
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                RecipeList(recipes, pagingState.savedIds, { onPagingIntent(RecipePagingIntent.ToggleSaved(it)) }, onSelect = { onPagingIntent(RecipePagingIntent.SelectRecipe(it)) }, Modifier.weight(0.9f))
                RecipeDetails(selectedRecipe, Modifier.weight(1.1f))
            }
        } else {
            if (selectedRecipe == null) {
                RecipeList(recipes, pagingState.savedIds, { onPagingIntent(RecipePagingIntent.ToggleSaved(it)) }, onSelect = { onPagingIntent(RecipePagingIntent.SelectRecipe(it)) }, Modifier.weight(1f))
            } else {
                TextButton(onClick = { onPagingIntent(RecipePagingIntent.ClearSelection) }) { Text("РІвЂ С’ Recipes") }
                RecipeDetails(selectedRecipe, Modifier.weight(1f).fillMaxWidth())
            }
            TextButton(onClick = { onHomeIntent(HomeIntent.RepeatOnboarding) }) {
                Text(stringResource(Res.string.repeat_onboarding))
            }
        }
        NavigationBar {
            NavigationBarItem(selectedTab == 0, { selectedTab = 0 }, icon = { Text("\u2661") }, label = { Text("Network") })
            NavigationBarItem(selectedTab == 1, { selectedTab = 1 }, icon = { Text("\u2665") }, label = { Text("Saved") })
        }
    }
}

@Composable
private fun RecipeList(recipes: LazyPagingItems<Recipe>, savedIds: Set<Int>, onToggleSaved: (Recipe) -> Unit, onSelect: (Recipe) -> Unit, modifier: Modifier = Modifier) {
    LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(count = recipes.itemCount, key = recipes.itemKey { it.id }) { index ->
            recipes[index]?.let { recipe ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(recipe.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.clickable { onSelect(recipe) })
                            Text("${recipe.cuisine} Р’В· ${recipe.difficulty} Р’В· РІВвЂ¦ ${recipe.rating}", style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { onToggleSaved(recipe) }) {
                            Text(if (recipe.id in savedIds) "\u2665" else "\u2661")
                        }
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
                Text("${recipe.cuisine} Р’В· ${recipe.difficulty} Р’В· РІВвЂ¦ ${recipe.rating}")
                Text("${recipe.prepTimeMinutes + recipe.cookTimeMinutes} min Р’В· ${recipe.servings} servings")
                Spacer(Modifier.height(16.dp))
                Text("Ingredients", style = MaterialTheme.typography.titleMedium)
                recipe.ingredients.forEach { Text("РІР‚Сћ $it") }
                Spacer(Modifier.height(12.dp))
                Text("Instructions", style = MaterialTheme.typography.titleMedium)
                recipe.instructions.forEachIndexed { index, instruction -> Text("${index + 1}. $instruction") }
            }
        }
    }
}
