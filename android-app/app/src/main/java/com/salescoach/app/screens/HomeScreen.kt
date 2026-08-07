package com.salescoach.app.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.salescoach.app.data.AuthTokenStore
import com.salescoach.app.data.CallSummary
import com.salescoach.app.data.NetworkModule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Screen 2 — Home. Per SRD: Start Recording, Previous Calls, Dashboard entry point.
 */
@Composable
fun HomeScreen(
    onStartRecording: () -> Unit,
    onOpenDashboard: () -> Unit,
    onOpenCall: (String) -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var calls by remember { mutableStateOf<List<CallSummary>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        scope.launch {
            val token = AuthTokenStore(context).tokenFlow.first()
            if (token != null) {
                val response = NetworkModule.apiService.listCalls("Bearer $token")
                if (response.isSuccessful) {
                    calls = response.body() ?: emptyList()
                }
            }
            isLoading = false
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("AI Sales Coach", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            Button(onClick = onStartRecording, modifier = Modifier.weight(1f)) {
                Text("Start Recording")
            }
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(onClick = onOpenDashboard, modifier = Modifier.weight(1f)) {
                Text("Dashboard")
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text("Previous Calls", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))

        if (isLoading) {
            CircularProgressIndicator()
        } else if (calls.isEmpty()) {
            Text("No calls yet. Tap Start Recording to begin.")
        } else {
            LazyColumn {
                items(calls) { call ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        onClick = { onOpenCall(call.id) },
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Status: ${call.status}")
                            call.sentiment?.let { Text("Sentiment: $it") }
                            call.score?.let { Text("Score: $it/100") }
                            Text(call.created_at, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
