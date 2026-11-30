package com.example.recipeapp.data.remote.auth

import com.example.recipeapp.data.local.preferences.SecureTokenStore
import com.example.recipeapp.domain.auth.AuthRemoteRepository
import com.example.recipeapp.domain.auth.AuthResult
import com.example.recipeapp.domain.auth.AuthTokens
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.accept
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class LoginRequest(val username: String, val password: String, val expiresInMins: Int = 30)

@Serializable
data class RefreshRequest(val refreshToken: String, val expiresInMins: Int = 30)

@Serializable
data class AuthTokensResponse(
    val accessToken: String,
    val refreshToken: String,
    val id: Int = 0,
    val username: String = "",
    val firstName: String = "",
    val lastName: String = "",
)

private fun AuthTokensResponse.toDomain() = AuthTokens(
    accessToken = accessToken,
    refreshToken = refreshToken,
    id = id,
    username = username,
    firstName = firstName,
    lastName = lastName,
)

@Serializable
private data class ApiError(val message: String = "Authentication failed")

private const val API_URL = "https://dummyjson.com/auth/"

fun createAuthHttpClient(tokens: SecureTokenStore): HttpClient = HttpClient {
    expectSuccess = false
    install(ContentNegotiation) {
        json(Json { ignoreUnknownKeys = true })
    }
    install(Auth) {
        bearer {
            loadTokens {
                val access = tokens.accessToken() ?: return@loadTokens null
                val refresh = tokens.refreshToken() ?: return@loadTokens null
                BearerTokens(access, refresh)
            }
            refreshTokens {
                val refresh = tokens.refreshToken() ?: return@refreshTokens null
                val response = client.post("${API_URL}refresh") {
                    contentType(ContentType.Application.Json)
                    setBody(RefreshRequest(refresh))
                }
                if (!response.status.isSuccess()) return@refreshTokens null
                val updated = response.body<AuthTokensResponse>().toDomain()
                tokens.save(updated)
                BearerTokens(updated.accessToken, updated.refreshToken)
            }
        }
    }
}

class AuthRepositoryNetwork(
    private val client: HttpClient,
    private val tokenStore: SecureTokenStore,
) : AuthRemoteRepository {
    override suspend fun signIn(username: String, password: String): AuthResult = try {
        val response = client.post("${API_URL}login") {
            contentType(ContentType.Application.Json)
            accept(ContentType.Application.Json)
            setBody(LoginRequest(username, password))
        }
        if (response.status.isSuccess()) {
            val tokens = response.body<AuthTokensResponse>().toDomain()
            tokenStore.save(tokens)
            AuthResult.Success(tokens)
        } else {
            val error = runCatching { Json.decodeFromString<ApiError>(response.bodyAsText()) }.getOrNull()
            AuthResult.Failure(error?.message ?: "Sign in failed (${response.status.value})")
        }
    } catch (_: Exception) {
        AuthResult.Failure("Could not connect. Check your internet connection and try again.")
    }
}
