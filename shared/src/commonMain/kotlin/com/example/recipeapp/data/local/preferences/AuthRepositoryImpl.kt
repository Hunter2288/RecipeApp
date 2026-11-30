package com.example.recipeapp.data.local.preferences

import com.example.recipeapp.domain.auth.AuthRepository
import com.example.recipeapp.domain.onboarding.OnboardingRepository
import com.russhwolf.settings.Settings

class AuthRepositoryImpl(private val settings: Settings) : AuthRepository {
    override fun isLoggedIn(): Boolean = settings.getBoolean(KEY_LOGGED_IN, false)
    override fun setLoggedIn(value: Boolean) = settings.putBoolean(KEY_LOGGED_IN, value)
    override fun getUsername(): String = settings.getString(KEY_USERNAME, "")
    override fun setUsername(value: String) = settings.putString(KEY_USERNAME, value)

    private companion object {
        const val KEY_LOGGED_IN = "is_logged_in"
        const val KEY_USERNAME = "logged_in_username"
    }
}

class OnboardingRepositoryImpl(private val settings: Settings) : OnboardingRepository {
    override fun isCompleted(): Boolean = settings.getBoolean(KEY_ONBOARDING_DONE, false)
    override fun setCompleted(value: Boolean) = settings.putBoolean(KEY_ONBOARDING_DONE, value)

    private companion object {
        const val KEY_ONBOARDING_DONE = "onboarding_completed"
    }
}
