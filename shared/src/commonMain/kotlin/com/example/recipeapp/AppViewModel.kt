package com.example.recipeapp

import androidx.lifecycle.ViewModel
import com.example.recipeapp.domain.auth.IsLoggedInUseCase
import com.example.recipeapp.domain.onboarding.IsOnboardingCompletedUseCase

class AppViewModel(
    isOnboardingCompleted: IsOnboardingCompletedUseCase,
    isLoggedIn: IsLoggedInUseCase,
) : ViewModel() {
    val startRoute: Route = when {
        !isOnboardingCompleted() -> OnboardingRoute
        !isLoggedIn() -> AuthRoute
        else -> HomeRoute
    }
}
