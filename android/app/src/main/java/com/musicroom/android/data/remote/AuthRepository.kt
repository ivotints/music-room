package com.musicroom.android.data.remote

import android.app.Activity
import com.musicroom.android.data.local.TokenStore

class AuthRepository(
    private val api: AuthApi,
    private val tokens: TokenStore,
    private val googleSignIn: GoogleSignInManager,
) {
    suspend fun login(email: String, password: String) {
        val response = api.login(LoginRequest(email.trim(), password))
        tokens.save(response.accessToken, response.refreshToken)
    }

    suspend fun logout() {
        val refreshToken = tokens.refreshToken()
        try {
            if (refreshToken != null) {
                api.logout(RefreshRequest(refreshToken))
            }
        } finally {
            tokens.clear()
        }
    }

    suspend fun googleLogin(activity: Activity) {
        val idToken = googleSignIn.signIn(activity)
        val response = api.google(GoogleRequest(idToken))
        tokens.save(response.accessToken, response.refreshToken)
    }

    suspend fun hasSession(): Boolean =
        tokens.accessToken() != null && tokens.refreshToken() != null
}
