package com.musicroom.android.data.remote

import com.musicroom.android.data.local.TokenStore
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

class TokenAuthenticator(
    private val tokens: TokenStore,
    private val api: AuthApi
) : Authenticator {
    override fun authenticate(route: Route?, response: Response): Request? {
        val sent = response.request.header("Authorization") ?: return null
        if (response.priorResponse != null) return null

        // Только один refresh за раз: повторное использование токена отзывает сессию
        return synchronized(this) {
            val current = runBlocking { tokens.accessToken() } ?: return null
            if (sent != "Bearer $current") return response.request.withToken(current)

            val refresh = runBlocking { tokens.refreshToken() } ?: return null
            val result = api.refresh(RefreshRequest(refresh)).execute()
            if (result.code() == 401) runBlocking { tokens.clear() }
            val body = result.body() ?: return null

            runBlocking { tokens.save(body.accessToken, body.refreshToken) }
            response.request.withToken(body.accessToken)
        }
    }

    private fun Request.withToken(token: String) =
        newBuilder().header("Authorization", "Bearer $token").build()
}
