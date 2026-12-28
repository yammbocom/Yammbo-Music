package it.fast4x.riplay.extensions.yammboapi

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonPrimitive

const val STATUS_NEEDS_EMAIL_VERIFICATION = "needs_email_verification"

@Serializable
data class LoginRequest(
    val email: String,
    val password: String,
    @SerialName("token_name") val tokenName: String = "yambo_music_android"
)

@Serializable
data class RegisterRequest(
    val email: String,
    val password: String,
    @SerialName("password_confirmation") val passwordConfirmation: String,
    @SerialName("token_name") val tokenName: String = "yambo_music_android"
)

@Serializable
data class ForgotPasswordRequest(
    val email: String
)

// Accounts created since e-mail verification came back must confirm a 6-digit code
// mailed to them before they get a token.
@Serializable
data class VerifyEmailCodeRequest(
    val email: String,
    val code: String,
    @SerialName("token_name") val tokenName: String = "yambo_music_android"
)

@Serializable
data class ResendEmailCodeRequest(
    val email: String
)

// Resend answers the same whether or not the account exists:
// {"status":"sent","message":"..."}, or {"status":"error","message":"..."} on 422/429
@Serializable
data class ResendEmailCodeResponse(
    val status: String? = null,
    val message: String? = null,
    val errors: Map<String, List<String>>? = null
) {
    val isSuccess: Boolean get() = status == "sent"
    val firstError: String? get() =
        errors?.values?.firstOrNull()?.firstOrNull() ?: message
}

// Mails a 6-digit password reset code; answers the same whether or not the account exists.
@Serializable
data class PasswordResetCodeRequest(
    val email: String
)

@Serializable
data class ResetPasswordWithCodeRequest(
    val email: String,
    val code: String,
    val password: String,
    @SerialName("password_confirmation") val passwordConfirmation: String,
    @SerialName("token_name") val tokenName: String = "yambo_music_android"
)

// Login response: {"status":"success","user":{"id":...,"email":...,"access_token":"..."},...}
@Serializable
data class AuthResponse(
    val status: String? = null,
    val message: String? = null,
    val user: YammboUser? = null,
    // Sent with a 403 when the account has not confirmed its e-mail yet
    val email: String? = null,
    val errors: Map<String, List<String>>? = null
) {
    val isSuccess: Boolean get() = status == "success" && user?.accessToken != null
    val needsEmailVerification: Boolean get() = status == STATUS_NEEDS_EMAIL_VERIFICATION
    val firstError: String? get() =
        errors?.values?.firstOrNull()?.firstOrNull() ?: message
}

// Register response may wrap in bootstrapData: {"status":"success","bootstrapData":{"user":{...}}}
// bootstrapData can be either a JSON object or a stringified JSON string
@Serializable
data class RegisterResponse(
    val status: String? = null,
    val message: String? = null,
    val user: YammboUser? = null,
    @SerialName("bootstrapData") val bootstrapDataRaw: JsonElement? = null,
    val errors: Map<String, List<String>>? = null
) {
    companion object {
        private val json = Json { ignoreUnknownKeys = true }
    }

    val bootstrapData: BootstrapData? get() = try {
        bootstrapDataRaw?.let { raw ->
            try {
                // Try as stringified JSON first
                val str = raw.jsonPrimitive.content
                json.decodeFromString<BootstrapData>(str)
            } catch (_: Exception) {
                // Fall back to direct object
                json.decodeFromJsonElement(BootstrapData.serializer(), raw)
            }
        }
    } catch (_: Exception) { null }

    val resolvedUser: YammboUser? get() = user ?: bootstrapData?.user
    val isSuccess: Boolean get() = status == "success" || needsEmailVerification
    val needsEmailVerification: Boolean get() = status == STATUS_NEEDS_EMAIL_VERIFICATION
    val firstError: String? get() =
        errors?.values?.firstOrNull()?.firstOrNull() ?: message
}

@Serializable
data class BootstrapData(
    val user: YammboUser? = null
)

@Serializable
data class YammboUser(
    val id: Int? = null,
    val email: String? = null,
    val name: String? = null,
    @SerialName("avatar") val avatarUrl: String? = null,
    val image: String? = null,
    @SerialName("access_token") val accessToken: String? = null
)

// Subscription status response from /app-music/subscription-status
@Serializable
data class SubscriptionStatusResponse(
    val subscribed: Boolean,
    val plan: String? = null,
    @SerialName("renews_at") val renewsAt: String? = null
)

// Forgot password response: {"status":"We have emailed your password reset link."} or error
// Laravel may return success text in either `status` or `message` field
@Serializable
data class ForgotPasswordResponse(
    val status: String? = null,
    val message: String? = null,
    val errors: Map<String, List<String>>? = null
) {
    val isSuccess: Boolean get() = errors == null && (status != null || message != null)
    val successMessage: String? get() = status ?: message
    val firstError: String? get() =
        errors?.values?.firstOrNull()?.firstOrNull() ?: if (!isSuccess) message else null
}

// TV Link (QR device pairing)
@Serializable
data class TvLinkGenerateResponse(
    val code: String? = null,
    @SerialName("expires_in") val expiresIn: Int = 600,
    @SerialName("confirm_url") val confirmUrl: String? = null
)

// poll returns one of: {status:"pending"}, {status:"linked", access_token, user}, {status:"expired"}, {status:"invalid"}
@Serializable
data class TvLinkPollResponse(
    val status: String? = null,
    @SerialName("access_token") val accessToken: String? = null,
    val user: TvLinkUser? = null
)

@Serializable
data class TvLinkUser(
    val id: Int? = null,
    val email: String? = null,
    @SerialName("first_name") val firstName: String? = null,
    @SerialName("last_name") val lastName: String? = null
)

@Serializable
data class TvLinkPollRequest(val code: String)

// Bug report (Report a bug form) -> POST /api/v1/bug-report
@Serializable
data class BugReportRequest(
    val name: String,
    val email: String,
    val message: String,
    @SerialName("app_version") val appVersion: String,
    val device: String,
    val platform: String = "android"
)

@Serializable
data class BugReportResponse(
    val success: Boolean = false,
    val message: String? = null
)

// Play reporting (listening stats for the admin panel) -> POST /api/v1/app-plays
//
// The country is deliberately absent: the server resolves it from the request IP,
// because a figure that ends up in an admin chart should not be a client's claim.
@Serializable
data class PlayReportRequest(
    @SerialName("video_id") val videoId: String,
    val title: String? = null,
    val artist: String? = null,
    @SerialName("duration_ms") val durationMs: Int? = null,
    @SerialName("played_ms") val playedMs: Int? = null,
    val source: String = "online",
    @SerialName("app_version") val appVersion: String? = null,
    @SerialName("android_sdk") val androidSdk: Int? = null,
    @SerialName("device_model") val deviceModel: String? = null
)

@Serializable
data class PlayReportResponse(
    val success: Boolean = false,
    val logged: Boolean = false
)

// A website catalogue track behind a shared link -> GET /api/v1/app-links/track/{id}
@Serializable
data class WebTrackLink(
    val found: Boolean = false,
    @SerialName("video_id") val videoId: String? = null,
    val title: String? = null,
    val artist: String? = null
)

// A playlist (/playlist/{uuid}) or catalogue list (/list/d{n}) shared from the website
// -> GET /api/v1/app-links/{playlist|list}/{id}. Songs carry no YouTube id: the app matches them.
@Serializable
data class WebListLink(
    val found: Boolean = false,
    val title: String? = null,
    val songs: List<WebListSong> = emptyList(),
    val truncated: Boolean = false
)

@Serializable
data class WebListSong(
    val title: String,
    val artist: String? = null,
    @SerialName("duration_ms") val durationMs: Long? = null
)

// Feature use, empty searches and playback errors -> POST /api/v1/app-events.
// The server keeps a closed list of names (AppEventController::EVENTS); anything else is a 422.
@Serializable
data class AppEventItem(
    val name: String,
    val detail: String? = null,
    @SerialName("video_id") val videoId: String? = null,
    // Epoch ms on the phone, so events that waited for a connection keep their time.
    val at: Long? = null
)

@Serializable
data class AppEventsRequest(
    val events: List<AppEventItem>,
    @SerialName("app_version") val appVersion: String? = null
)
