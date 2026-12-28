package com.musicroom.android.data.remote

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException

@Serializable
private data class ApiErrorResponse(
    val code: String? = null,
    val message: String? = null,
)

private val apiErrorJson = Json { ignoreUnknownKeys = true }

fun friendlyApiError(
    exception: Exception,
    operation: String,
): String {
    if (exception is HttpException) {
        val response = exception.response()
        val body = response?.errorBody()?.string()
        val apiError = body?.let {
            try {
                apiErrorJson.decodeFromString<ApiErrorResponse>(it)
            } catch (_: Exception) {
                null
            }
        }

        return when {
            apiError?.code == "INVALID_CREDENTIALS" ->
                "Invalid email or password."
            apiError?.code == "EMAIL_ALREADY_EXISTS" ->
                "An account with this email already exists."
            apiError?.code == "VALIDATION_ERROR" ->
                "Check the email, password and display name."
            apiError?.code == "EMAIL_NOT_VERIFIED" ->
                "Please verify your email before signing in."
            apiError?.code == "ACCOUNT_TEMPORARILY_LOCKED" ->
                "Too many failed attempts. Please try again later."
            apiError?.code == "INVALID_GOOGLE_TOKEN" ->
                "Google sign-in token is invalid or expired."
            apiError?.code == "GOOGLE_AUTH_NOT_CONFIGURED" ->
                "Google sign-in is not configured on the server."
            apiError?.code == "REFRESH_TOKEN_EXPIRED" ->
                "Your session has expired. Please sign in again."
            apiError?.code == "REFRESH_TOKEN_REUSED" ->
                "Your session was revoked. Please sign in again."
            apiError?.message?.isNotBlank() == true ->
                apiError.message
            response?.code() == 401 ->
                "Authentication failed. Check your credentials."
            response?.code() == 429 ->
                "Too many requests. Please try again later."
            response?.code() == 403 ->
                "You do not have permission to perform this action."
            else -> "Unable to $operation."
        }
    }

    if (exception is IOException) {
        return "Unable to connect to the backend. Check the Backend URL and network."
    }

    return exception.message?.takeIf(String::isNotBlank)
        ?: "Unable to $operation."
}
