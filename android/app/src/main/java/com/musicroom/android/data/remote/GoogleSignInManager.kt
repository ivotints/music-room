package com.musicroom.android.data.remote

import android.app.Activity
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.musicroom.android.BuildConfig

class GoogleSignInManager {
    suspend fun signIn(activity: Activity): String {
        val clientId = BuildConfig.GOOGLE_WEB_CLIENT_ID
        if (clientId.isBlank()) {
            throw IllegalStateException("Google Web Client ID is not configured")
        }

        val option = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(false)
            .build()
        val request = GetCredentialRequest(listOf(option))

        val credential = try {
            CredentialManager.create(activity)
                .getCredential(activity, request)
                .credential
        } catch (exception: GetCredentialException) {
            throw IllegalStateException("Unable to open Google sign-in", exception)
        }

        if (
            credential !is androidx.credentials.CustomCredential ||
            credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            throw IllegalStateException("Google did not return an ID token")
        }

        return GoogleIdTokenCredential.createFrom(credential.data).idToken
    }
}
