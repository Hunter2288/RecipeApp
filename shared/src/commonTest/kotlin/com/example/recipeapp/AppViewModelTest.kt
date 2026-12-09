package com.example.recipeapp

import com.example.recipeapp.domain.auth.AuthRepository
import com.example.recipeapp.domain.auth.IsLoggedInUseCase
import com.example.recipeapp.domain.onboarding.IsOnboardingCompletedUseCase
import com.example.recipeapp.domain.onboarding.OnboardingRepository
import kotlin.test.Test
import kotlin.test.assertEquals

class AppViewModelTest {
    @Test
    fun choosesOnboardingWhenItHasNotBeenCompleted() {
        val viewModel = createViewModel(onboardingCompleted = false, loggedIn = true)
        assertEquals(OnboardingRoute, viewModel.startRoute)
    }

    @Test
    fun choosesAuthenticationWhenOnboardingIsCompleteButUserIsLoggedOut() {
        val viewModel = createViewModel(onboardingCompleted = true, loggedIn = false)
        assertEquals(AuthRoute, viewModel.startRoute)
    }

    @Test
    fun choosesHomeWhenUserIsLoggedInAndOnboardingIsComplete() {
        val viewModel = createViewModel(onboardingCompleted = true, loggedIn = true)
        assertEquals(HomeRoute, viewModel.startRoute)
    }

    private fun createViewModel(onboardingCompleted: Boolean, loggedIn: Boolean) = AppViewModel(
        IsOnboardingCompletedUseCase(FakeOnboardingRepository(onboardingCompleted)),
        IsLoggedInUseCase(FakeAuthRepository(loggedIn)),
    )
}

internal class FakeAuthRepository(
    var isLoggedInValue: Boolean = false,
    var usernameValue: String = "",
) : AuthRepository {
    override fun isLoggedIn() = isLoggedInValue
    override fun setLoggedIn(value: Boolean) { isLoggedInValue = value }
    override fun getUsername() = usernameValue
    override fun setUsername(value: String) { usernameValue = value }
}

internal class FakeOnboardingRepository(var isCompletedValue: Boolean = false) : OnboardingRepository {
    override fun isCompleted() = isCompletedValue
    override fun setCompleted(value: Boolean) { isCompletedValue = value }
}
