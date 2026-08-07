package com.salescoach.app.data

// --- Auth ---
data class LoginRequest(val mobile: String, val password: String)
data class TokenResponse(val access_token: String, val token_type: String = "bearer")

// --- Calls ---
data class UploadResponse(val call_id: String, val status: String)

data class CallSummary(
    val id: String,
    val status: String,
    val sentiment: String?,
    val score: Int?,
    val created_at: String,
)

data class CallDetail(
    val id: String,
    val status: String,
    val transcript: String?,
    val sentiment: String?,
    val interest_level: Int?,
    val buying_intent: String?,
    val talk_ratio: Double?,
    val listen_ratio: Double?,
    val mistakes: List<String>?,
    val improvements: List<String>?,
    val score: Int?,
    val follow_up_date: String?,
    val follow_up_time: String?,
    val created_at: String,
)

// --- Dashboard ---
data class SentimentTrendPoint(
    val date: String,
    val positive: Int,
    val neutral: Int,
    val negative: Int,
)

data class DashboardSummary(
    val total_calls: Int,
    val average_sales_score: Double,
    val sentiment_trend: List<SentimentTrendPoint>,
    val weekly_improvement: Double,
)
