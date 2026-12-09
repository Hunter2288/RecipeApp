package com.example.recipeapp.ui.login

import com.example.recipeapp.MainDispatcherTest
import com.example.recipeapp.domain.auth.AuthRemoteRepository
import com.example.recipeapp.domain.auth.AuthResult
import com.example.recipeapp.domain.auth.AuthTokens
import com.example.recipeapp.domain.auth.PasswordError
import com.example.recipeapp.domain.auth.SetLoggedInUseCase
import com.example.recipeapp.domain.auth.ValidatePasswordUseCase
import com.example.recipeapp.domain.auth.ValidateUsernameUseCase
import com.example.recipeapp.domain.auth.UsernameError
import com.example.recipeapp.FakeAuthRepository
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest : MainDispatcherTest() {
    @Test
    fun invalidCredentialsAreReportedWithoutCallingRemoteRepository() = runViewModelTest {
        val remote = FakeAuthRemoteRepository()
        val viewModel = createViewModel(remote)

        viewModel.onIntent(AuthIntent.SignIn)

        assertEquals(UsernameError.Empty, viewModel.state.value.usernameError)
        assertEquals(PasswordError.Empty, viewModel.state.value.passwordError)
        assertEquals(0, remote.calls)
    }

    @Test
    fun successfulSignInUpdatesSessionAndEmitsNavigation() = runViewModelTest {
        val remote = FakeAuthRemoteRepository(
            AuthResult.Success(AuthTokens("access", "refresh", username = "chef")),
        )
        val session = FakeAuthRepository()
        val viewModel = createViewModel(remote, session)
        viewModel.onIntent(AuthIntent.UsernameChanged("chef"))
        viewModel.onIntent(AuthIntent.PasswordChanged("secret1"))

        viewModel.onIntent(AuthIntent.SignIn)
        advanceUntilIdle()

        assertEquals(1, remote.calls)
        assertEquals("chef", session.usernameValue)
        assertEquals(true, session.isLoggedInValue)
        assertFalse(viewModel.state.value.isLoading)
        assertEquals(AuthEffect.NavigateToHome, viewModel.effects.first())
    }

    @Test
    fun remoteFailureEmitsErrorAndDoesNotMarkSessionLoggedIn() = runViewModelTest {
        val remote = FakeAuthRemoteRepository(AuthResult.Failure("Bad credentials"))
        val session = FakeAuthRepository()
        val viewModel = createViewModel(remote, session)
        viewModel.onIntent(AuthIntent.UsernameChanged("chef"))
        viewModel.onIntent(AuthIntent.PasswordChanged("secret1"))

        viewModel.onIntent(AuthIntent.SignIn)
        advanceUntilIdle()

        assertFalse(session.isLoggedInValue)
        assertEquals("", session.usernameValue)
        assertEquals(AuthEffect.ShowError("Bad credentials"), viewModel.effects.first())
    }

    private fun createViewModel(
        remote: FakeAuthRemoteRepository,
        session: FakeAuthRepository = FakeAuthRepository(),
    ) = AuthViewModel(
        ValidateUsernameUseCase(),
        ValidatePasswordUseCase(),
        SetLoggedInUseCase(session),
        com.example.recipeapp.domain.auth.SignInUseCase(remote),
    )
}

private class FakeAuthRemoteRepository(
    private val result: AuthResult = AuthResult.Failure("Unexpected call"),
) : AuthRemoteRepository {
    var calls = 0
    override suspend fun signIn(username: String, password: String): AuthResult {
        calls++
        return result
    }
}
