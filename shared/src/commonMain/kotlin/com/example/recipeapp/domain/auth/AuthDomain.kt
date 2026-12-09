package com.example.recipeapp.domain.auth

interface AuthRepository {
    fun isLoggedIn(): Boolean
    fun setLoggedIn(value: Boolean)
    fun getUsername(): String
    fun setUsername(value: String)
}

interface AuthTokenStore {
    suspend fun clear()
}

class IsLoggedInUseCase(private val repository: AuthRepository) {
    operator fun invoke(): Boolean = repository.isLoggedIn()
}

class SetLoggedInUseCase(private val repository: AuthRepository) {
    operator fun invoke(isLoggedIn: Boolean, username: String = "") {
        repository.setLoggedIn(isLoggedIn)
        if (isLoggedIn) {
            repository.setUsername(username)
        } else {
            repository.setUsername("")
        }
    }
}

class GetUsernameUseCase(private val repository: AuthRepository) {
    operator fun invoke(): String = repository.getUsername()
}

data class AuthTokens(
    val accessToken: String,
    val refreshToken: String,
    val id: Int = 0,
    val username: String = "",
    val firstName: String = "",
    val lastName: String = "",
)

sealed interface AuthResult {
    data class Success(val tokens: AuthTokens) : AuthResult
    data class Failure(val message: String) : AuthResult
}

interface AuthRemoteRepository {
    suspend fun signIn(username: String, password: String): AuthResult
}

class SignInUseCase(private val repository: AuthRemoteRepository) {
    suspend operator fun invoke(username: String, password: String): AuthResult =
        repository.signIn(username, password)
}
