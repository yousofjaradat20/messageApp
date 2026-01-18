package com.example.chatmessenger

// ==========================
// 🔐 1. كلاسات التوثيق (Auth) - كانت ناقصة
// ==========================
data class RegisterRequest(
    val email: String,
    val password: String
)

data class VerifyRequest(
    val email: String,
    val otp: String
)

data class AuthResponse(
    val message: String
)

// ==========================
// 💬 2. كلاسات تحليل الشات (Analysis)
// ==========================
data class AnalyseRequest(
    val text: String
)

data class CombinedResponse(
    val decision: FinalDecision,
    val text_result: AnalyseResponse,
    val urls: List<UrlResult>,
    val anomaly: AnomalyResult? = null
)

data class FinalDecision(
    val final_label: String,
    val final_action: String,
    val severity: String,
    val reason: String,
    val prevention: List<String> = emptyList()
)

data class AnalyseResponse(
    val label: String,
    val score: Double,
    val severity: String,
    val action: String
)

data class UrlResult(
    val url: String,
    val label: String,
    val confidence: Double,
    val reasons: List<String> = emptyList(),
    val details: String? = null
)

data class AnomalyResult(
    val is_anomaly: Boolean,
    val type: String? = null,
    val severity: String? = null,
    val reason: String? = null
)