package com.salescoach.app.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.salescoach.app.data.AuthTokenStore
import com.salescoach.app.data.CallDetail
import com.salescoach.app.data.NetworkModule
import com.salescoach.app.util.ReminderScheduler
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Screen 4 — AI Analysis Screen. Per SRD: Customer Sentiment, Talk vs. Listen
 * Ratio, Sales Score, AI Tips, Follow-up Reminder.
 *
 * Polls /calls/{id} while status is pending/transcribing/analyzing (the
 * backend pipeline runs synchronously today, so in practice this resolves
 * quickly — polling keeps the UI simple either way, see docs/architecture.md).
 */
@Composable
fun AnalysisScreen(callId: String) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var call by remember { mutableStateOf<CallDetail?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(callId) {
        scope.launch {
            val token = AuthTokenStore(context).tokenFlow.first() ?: return@launch
            var attempts = 0
            while (attempts < 30) {
                val response = NetworkModule.apiService.getCall("Bearer $token", callId)
                if (response.isSuccessful) {
                    val detail = response.body()
                    call = detail
                    if (detail?.status == "complete" || detail?.status == "failed") {
                        if (detail.status == "complete" &&
                            detail.follow_up_date != null && detail.follow_up_time != null
                        ) {
                            ReminderScheduler.scheduleFollowUp(
                                context, callId, detail.follow_up_date, detail.follow_up_time
                            )
                        }
                        break
                    }
                } else {
                    errorMessage = "Could not load analysis."
                    break
                }
                attempts += 1
                kotlinx.coroutines.delay(2000)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {
        Text("AI Analysis", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))

        val current = call
        when {
            errorMessage != null -> Text(errorMessage!!, color = MaterialTheme.colorScheme.error)
            current == null || current.status in listOf("pending", "transcribing", "analyzing") -> {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(8.dp))
                Text("Analyzing call... (${current?.status ?: "starting"})")
            }
            current.status == "failed" -> {
                Text("Analysis failed. Please try again.", color = MaterialTheme.colorScheme.error)
            }
            else -> {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Customer Sentiment", style = MaterialTheme.typography.titleSmall)
                        Text("${current.sentiment ?: "-"} · Interest ${current.interest_level ?: 0}% · Buying intent: ${current.buying_intent ?: "-"}")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Talk vs. Listen Ratio", style = MaterialTheme.typography.titleSmall)
                        Text("Talk: ${current.talk_ratio ?: 0}% · Listen: ${current.listen_ratio ?: 0}%")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Sales Score", style = MaterialTheme.typography.titleSmall)
                        Text("${current.score ?: 0} / 100")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("AI Tips", style = MaterialTheme.typography.titleSmall)
                        Text("Mistakes:", style = MaterialTheme.typography.labelMedium)
                        current.mistakes?.forEach { Text("• $it") }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Improvements:", style = MaterialTheme.typography.labelMedium)
                        current.improvements?.forEach { Text("• $it") }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Follow-up Reminder", style = MaterialTheme.typography.titleSmall)
                        if (current.follow_up_date != null) {
                            Text("${current.follow_up_date} at ${current.follow_up_time ?: "-"}")
                        } else {
                            Text("No follow-up mentioned in this call.")
                        }
                    }
                }
            }
        }
    }
}
