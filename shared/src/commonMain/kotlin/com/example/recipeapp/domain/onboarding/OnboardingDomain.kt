package com.example.recipeapp.domain.onboarding

interface OnboardingRepository {
    fun isCompleted(): Boolean
    fun setCompleted(value: Boolean)
}

class SetOnboardingCompletedUseCase(private val repository: OnboardingRepository) {
    operator fun invoke(completed: Boolean = true) = repository.setCompleted(completed)
}

class IsOnboardingCompletedUseCase(private val repository: OnboardingRepository) {
    operator fun invoke(): Boolean = repository.isCompleted()
}
