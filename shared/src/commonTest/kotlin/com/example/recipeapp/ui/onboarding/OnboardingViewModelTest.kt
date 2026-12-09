package com.example.recipeapp.ui.onboarding

import com.example.recipeapp.AuthRoute
import com.example.recipeapp.HomeRoute
import com.example.recipeapp.MainDispatcherTest
import com.example.recipeapp.domain.auth.IsLoggedInUseCase
import com.example.recipeapp.domain.auth.AuthRepository
import com.example.recipeapp.domain.onboarding.SetOnboardingCompletedUseCase
import com.example.recipeapp.FakeAuthRepository
import com.example.recipeapp.FakeOnboardingRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest : MainDispatcherTest() {
    @Test
    fun nextAdvancesPagesAndFinishesOnTheLastPage() = runViewModelTest {
        val onboarding = FakeOnboardingRepository()
        val viewModel = createViewModel(onboarding, FakeAuthRepository(isLoggedInValue = true))

        repeat(3) { viewModel.onIntent(OnboardingIntent.Next) }
        assertEquals(3, viewModel.state.value.currentPage)
        viewModel.onIntent(OnboardingIntent.Next)
        advanceUntilIdle()

        assertEquals(true, onboarding.isCompletedValue)
        assertEquals(OnboardingEffect.NavigateToHome, viewModel.effects.first())
    }

    @Test
    fun skipCompletesOnboardingAndNavigatesToAuthenticationWhenLoggedOut() = runViewModelTest {
        val onboarding = FakeOnboardingRepository()
        val viewModel = createViewModel(onboarding, FakeAuthRepository())
        viewModel.onIntent(OnboardingIntent.PageChanged(2))

        viewModel.onIntent(OnboardingIntent.Skip)
        advanceUntilIdle()

        assertEquals(true, onboarding.isCompletedValue)
        assertEquals(OnboardingEffect.NavigateToAuth, viewModel.effects.first())
    }

    private fun createViewModel(
        onboarding: FakeOnboardingRepository,
        auth: AuthRepository,
    ) = OnboardingViewModel(SetOnboardingCompletedUseCase(onboarding), IsLoggedInUseCase(auth))
}
