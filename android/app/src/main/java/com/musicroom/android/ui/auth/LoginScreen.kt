package com.musicroom.android.ui.auth

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    onSettings: () -> Unit,
) {
    val state = viewModel.state
    val activity = LocalContext.current as? Activity

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                if (state.isRegisterMode) "Create a Music Room account"
                else "Sign in to Music Room",
                style = MaterialTheme.typography.headlineMedium,
            )
            if (state.isRegisterMode) {
                OutlinedTextField(
                    value = state.displayName,
                    onValueChange = viewModel::onDisplayNameChange,
                    label = { Text("Display name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            OutlinedTextField(
                value = state.email,
                onValueChange = viewModel::onEmailChange,
                label = { Text("Email") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.password,
                onValueChange = viewModel::onPasswordChange,
                label = { Text("Password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
            )
            if (state.error.isNotBlank()) {
                Text(state.error, color = MaterialTheme.colorScheme.error)
            }
            if (state.isLoading) {
                CircularProgressIndicator()
            } else {
                Button(
                    onClick = if (state.isRegisterMode) viewModel::register else viewModel::login,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (state.isRegisterMode) "Create account" else "Sign in")
                }
            }
            OutlinedButton(
                onClick = viewModel::toggleRegisterMode,
                enabled = !state.isLoading,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    if (state.isRegisterMode) "Already have an account? Sign in"
                    else "Create account",
                )
            }
            OutlinedButton(
                onClick = {
                    activity?.let(viewModel::googleSignIn)
                },
                enabled = activity != null && !state.isLoading,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Sign in with Google")
            }
            OutlinedButton(
                onClick = onSettings,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Backend URL Settings")
            }
        }
    }
}
