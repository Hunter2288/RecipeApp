package com.example.recipeapp.ui.home

import com.example.recipeapp.FakeAuthRepository
import com.example.recipeapp.FakeOnboardingRepository
import com.example.recipeapp.MainDispatcherTest
import com.example.recipeapp.domain.auth.AuthTokenStore
import com.example.recipeapp.domain.auth.GetUsernameUseCase
import com.example.recipeapp.domain.auth.SetLoggedInUseCase
import com.example.recipeapp.domain.onboarding.SetOnboardingCompletedUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest : MainDispatcherTest() {
    @Test
    fun signOutClearsTokensSessionAndEmitsNavigation() = runViewModelTest {
        val session = FakeAuthRepository(isLoggedInValue = true, usernameValue = "cook")
        val onboarding = FakeOnboardingRepository(isCompletedValue = true)
        val tokens = FakeAuthTokenStore()
        val viewModel = HomeViewModel(
            SetOnboardingCompletedUseCase(onboarding),
            SetLoggedInUseCase(session),
            tokens,
            GetUsernameUseCase(session),
        )

        assertEquals(HomeState("cook"), viewModel.state.value)
        viewModel.onIntent(HomeIntent.SignOut)
        advanceUntilIdle()

        assertEquals(1, tokens.clearCalls)
        assertEquals(false, session.isLoggedInValue)
        assertEquals("", session.usernameValue)
        assertEquals(HomeEffect.NavigateToAuth, viewModel.effects.first())
    }

    @Test
    fun repeatOnboardingResetsFlagAndEmitsNavigation() = runViewModelTest {
        val session = FakeAuthRepository(isLoggedInValue = true, usernameValue = "cook")
        val onboarding = FakeOnboardingRepository(isCompletedValue = true)
        val viewModel = HomeViewModel(
            SetOnboardingCompletedUseCase(onboarding),
            SetLoggedInUseCase(session),
            FakeAuthTokenStore(),
            GetUsernameUseCase(session),
        )

        viewModel.onIntent(HomeIntent.RepeatOnboarding)
        advanceUntilIdle()

        assertEquals(false, onboarding.isCompletedValue)
        assertEquals(HomeEffect.NavigateToOnboarding, viewModel.effects.first())
    }
}

private class FakeAuthTokenStore : AuthTokenStore {
    var clearCalls = 0
    override suspend fun clear() { clearCalls++ }
}
