package com.salescoach.app.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.salescoach.app.data.AuthTokenStore
import com.salescoach.app.data.LoginRequest
import com.salescoach.app.data.NetworkModule
import kotlinx.coroutines.launch

/**
 * Screen 1 — Login. Fields per SRD: Mobile, Password.
 * `password` is passed through as the Firebase ID token obtained from the
 * Firebase Auth SDK before calling this (see backend/app/routers/auth.py note).
 */
@Composable
fun LoginScreen(onLoginSuccess: () -> Unit) {
    var mobile by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("AI Sales Coach", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(32.dp))

        OutlinedTextField(
            value = mobile,
            onValueChange = { mobile = it },
            label = { Text("Mobile") },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(24.dp))

        errorMessage?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
            Spacer(modifier = Modifier.height(8.dp))
        }

        Button(
            onClick = {
                isLoading = true
                errorMessage = null
                scope.launch {
                    try {
                        val response = NetworkModule.apiService.login(
                            LoginRequest(mobile, password)
                        )
                        if (response.isSuccessful && response.body() != null) {
                            AuthTokenStore(context).saveToken(response.body()!!.access_token)
                            onLoginSuccess()
                        } else {
                            errorMessage = "Login failed. Check your credentials."
                        }
                    } catch (e: Exception) {
                        errorMessage = "Network error: ${e.message}"
                    } finally {
                        isLoading = false
                    }
                }
            },
            enabled = !isLoading && mobile.isNotBlank() && password.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (isLoading) "Logging in..." else "Login")
        }
    }
}
