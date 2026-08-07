package com.salescoach.app.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.salescoach.app.data.AuthTokenStore
import com.salescoach.app.data.DashboardSummary
import com.salescoach.app.data.NetworkModule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Screen 5 — Dashboard. Per SRD: Total Calls, Average Sales Score,
 * Sentiment Trend, Weekly Improvement.
 */
@Composable
fun DashboardScreen() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var summary by remember { mutableStateOf<DashboardSummary?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        scope.launch {
            val token = AuthTokenStore(context).tokenFlow.first()
            if (token != null) {
                val response = NetworkModule.apiService.getDashboardSummary("Bearer $token")
                if (response.isSuccessful) {
                    summary = response.body()
                }
            }
            isLoading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {
        Text("Dashboard", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
            CircularProgressIndicator()
            return@Column
        }

        val data = summary
        if (data == null) {
            Text("No data yet — complete a few calls to see your dashboard.")
            return@Column
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            StatCard("Total Calls", data.total_calls.toString(), Modifier.weight(1f))
            Spacer(modifier = Modifier.width(8.dp))
            StatCard("Avg Score", "${data.average_sales_score}", Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(8.dp))
        StatCard(
            "Weekly Improvement",
            "${if (data.weekly_improvement >= 0) "+" else ""}${data.weekly_improvement}%",
            Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(16.dp))
        Text("Sentiment Trend", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))

        if (data.sentiment_trend.isEmpty()) {
            Text("No trend data yet.")
        } else {
            data.sentiment_trend.forEach { point ->
                Text("${point.date} — Positive: ${point.positive}, Neutral: ${point.neutral}, Negative: ${point.negative}")
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.headlineSmall)
        }
    }
}
