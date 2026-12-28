package com.musicroom.android.ui.auth

import android.app.Activity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.musicroom.android.data.remote.AuthRepository
import com.musicroom.android.data.remote.friendlyApiError
import kotlinx.coroutines.launch

data class AuthUiState(
    val email: String = "",
    val password: String = "",
    val displayName: String = "",
    val isRegisterMode: Boolean = false,
    val isLoading: Boolean = false,
    val isCheckingSession: Boolean = true,
    val isLoggedIn: Boolean = false,
    val error: String = "",
)

class AuthViewModel(private val repository: AuthRepository) : ViewModel() {
    var state by mutableStateOf(AuthUiState())
        private set

    init {
        viewModelScope.launch {
            state = state.copy(
                isCheckingSession = false,
                isLoggedIn = repository.hasSession(),
            )
        }
    }

    fun onEmailChange(value: String) {
        state = state.copy(email = value, error = "")
    }

    fun onPasswordChange(value: String) {
        state = state.copy(
            password = value.filterNot(Char::isWhitespace),
            error = "",
        )
    }

    fun onDisplayNameChange(value: String) {
        state = state.copy(displayName = value, error = "")
    }

    fun toggleRegisterMode() {
        state = state.copy(
            isRegisterMode = !state.isRegisterMode,
            error = "",
        )
    }

    fun login() {
        if (state.email.isBlank() || state.password.isBlank()) {
            state = state.copy(error = "Enter email and password")
            return
        }

        viewModelScope.launch {
            state = state.copy(isLoading = true, error = "")
            try {
                repository.login(state.email, state.password)
                state = state.copy(isLoading = false, isLoggedIn = true)
            } catch (exception: Exception) {
                state = state.copy(
                    isLoading = false,
                    error = friendlyApiError(exception, "sign in"),
                )
            }
        }

    }

    fun register() {
        if (
            state.email.isBlank() ||
            state.password.isBlank() ||
            state.displayName.isBlank()
        ) {
            state = state.copy(error = "Enter email, password and display name")
            return
        }

        viewModelScope.launch {
            state = state.copy(isLoading = true, error = "")
            try {
                repository.register(
                    email = state.email,
                    password = state.password,
                    displayName = state.displayName,
                )
                state = state.copy(
                    isLoading = false,
                    isRegisterMode = false,
                    password = "",
                    error = "Account created. Check your email to verify it.",
                )
            } catch (exception: Exception) {
                state = state.copy(
                    isLoading = false,
                    error = friendlyApiError(exception, "create account"),
                )
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            state = state.copy(isLoading = true, error = "")
            try {
                repository.logout()
                state = state.copy(
                    isLoading = false,
                    isLoggedIn = false,
                    password = "",
                )
            } catch (exception: Exception) {
                state = state.copy(
                    isLoading = false,
                    isLoggedIn = false,
                    error = friendlyApiError(exception, "sign out"),
                )
            }
        }
    }

    fun googleSignIn(activity: Activity) {
        viewModelScope.launch {
            state = state.copy(isLoading = true, error = "")
            try {
                repository.googleLogin(activity)
                state = state.copy(isLoading = false, isLoggedIn = true)
            } catch (exception: Exception) {
                state = state.copy(
                    isLoading = false,
                    error = friendlyApiError(exception, "sign in with Google"),
                )
            }
        }
    }
}
