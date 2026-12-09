package com.example.recipeapp.di

import com.example.recipeapp.AppViewModel
import com.example.recipeapp.data.local.preferences.AuthRepositoryImpl
import com.example.recipeapp.data.local.preferences.OnboardingRepositoryImpl
import com.example.recipeapp.data.local.preferences.SecureTokenStore
import com.example.recipeapp.data.local.recipes.RecipeDatabase
import com.example.recipeapp.data.local.recipes.getDatabaseBuilder
import com.example.recipeapp.data.local.recipes.getRoomDatabase
import com.example.recipeapp.data.remote.auth.AuthRepositoryNetwork
import com.example.recipeapp.data.remote.auth.createAuthHttpClient
import com.example.recipeapp.data.remote.recipes.RecipeRepositoryNetwork
import com.example.recipeapp.domain.auth.AuthRemoteRepository
import com.example.recipeapp.domain.auth.AuthRepository
import com.example.recipeapp.domain.auth.AuthTokenStore
import com.example.recipeapp.domain.auth.GetUsernameUseCase
import com.example.recipeapp.domain.auth.IsLoggedInUseCase
import com.example.recipeapp.domain.auth.SetLoggedInUseCase
import com.example.recipeapp.domain.auth.SignInUseCase
import com.example.recipeapp.domain.auth.ValidatePasswordUseCase
import com.example.recipeapp.domain.auth.ValidateUsernameUseCase
import com.example.recipeapp.domain.onboarding.IsOnboardingCompletedUseCase
import com.example.recipeapp.domain.onboarding.OnboardingRepository
import com.example.recipeapp.domain.onboarding.SetOnboardingCompletedUseCase
import com.example.recipeapp.domain.recipes.GetRecipesPageUseCase
import com.example.recipeapp.domain.recipes.GetRecipesStreamUseCase
import com.example.recipeapp.domain.recipes.ObserveSavedRecipeIdsUseCase
import com.example.recipeapp.domain.recipes.ObserveSavedRecipesUseCase
import com.example.recipeapp.domain.recipes.ToggleSavedRecipeUseCase
import com.example.recipeapp.domain.recipes.RecipeRepository
import com.example.recipeapp.ui.home.HomeViewModel
import com.example.recipeapp.ui.home.RecipePagingViewModel
import com.example.recipeapp.ui.login.AuthViewModel
import com.example.recipeapp.ui.onboarding.OnboardingViewModel
import com.russhwolf.settings.Settings
import eu.anifantakis.lib.ksafe.KSafe
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

fun appModule(secureStorage: KSafe) = module {
    single<RecipeDatabase> { getRoomDatabase(getDatabaseBuilder()) }
    single { get<RecipeDatabase>().recipeDao() }
    single<Settings> { Settings() }
    single { SecureTokenStore(secureStorage) }
    single<AuthTokenStore> { get<SecureTokenStore>() }
    single { createAuthHttpClient(get()) }
    single<AuthRemoteRepository> { AuthRepositoryNetwork(get(), get()) }
    single<RecipeRepository> { RecipeRepositoryNetwork(get(), get()) }
    single<OnboardingRepository> { OnboardingRepositoryImpl(get()) }
    single<AuthRepository> { AuthRepositoryImpl(get()) }

    factory { IsOnboardingCompletedUseCase(get()) }
    factory { SetOnboardingCompletedUseCase(get()) }
    factory { IsLoggedInUseCase(get()) }
    factory { SetLoggedInUseCase(get()) }
    factory { GetUsernameUseCase(get()) }
    factory { SignInUseCase(get()) }
    factory { GetRecipesPageUseCase(get()) }
    factory { GetRecipesStreamUseCase(get()) }
    factory { ObserveSavedRecipeIdsUseCase(get()) }
    factory { ObserveSavedRecipesUseCase(get()) }
    factory { ToggleSavedRecipeUseCase(get()) }
    factory { ValidateUsernameUseCase() }
    factory { ValidatePasswordUseCase() }

    viewModel { AppViewModel(get(), get()) }
    viewModel { OnboardingViewModel(get(), get()) }
    viewModel { AuthViewModel(get(), get(), get(), get()) }
    viewModel { HomeViewModel(get(), get(), get(), get()) }
    viewModel { RecipePagingViewModel(get(), get(), get(), get()) }
}
