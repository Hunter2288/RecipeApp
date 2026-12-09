package com.example.recipeapp.data.local.preferences

import com.example.recipeapp.domain.auth.AuthTokens
import com.example.recipeapp.domain.auth.AuthTokenStore
import eu.anifantakis.lib.ksafe.KSafe

class SecureTokenStore(private val storage: KSafe) : AuthTokenStore {
    suspend fun accessToken(): String? = storage.get(ACCESS_TOKEN, "").ifBlank { null }
    suspend fun refreshToken(): String? = storage.get(REFRESH_TOKEN, "").ifBlank { null }

    suspend fun save(tokens: AuthTokens) {
        storage.put(ACCESS_TOKEN, tokens.accessToken)
        storage.put(REFRESH_TOKEN, tokens.refreshToken)
    }

    override suspend fun clear() {
        storage.delete(ACCESS_TOKEN)
        storage.delete(REFRESH_TOKEN)
    }

    private companion object {
        const val ACCESS_TOKEN = "auth_access_token"
        const val REFRESH_TOKEN = "auth_refresh_token"
    }
}
