package it.fast4x.riplay.extensions.yammboapi

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import timber.log.Timber

object YammboApiService {

    private const val BASE_URL = "${YammboBackend.ORIGIN}/api/v1/auth"
    private const val SUPPORT_BASE = "${YammboBackend.ORIGIN}/api/v1"

    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                explicitNulls = false
                encodeDefaults = true
            })
        }
    }

    suspend fun login(email: String, password: String): Result<AuthResponse> = runCatching {
        client.post("$BASE_URL/login") {
            contentType(ContentType.Application.Json)
            header("Accept", "application/json")
            // A country offer cannot be judged through a VPN: the server would see the
            // exit node's country instead of this phone's.
            header("X-Yammbo-Vpn", VpnState.header())
            setBody(LoginRequest(email = email, password = password))
        }.body<AuthResponse>()
    }.onFailure {
        Timber.e("YammboApi login error: ${it.message}")
    }

    suspend fun register(
        email: String,
        password: String,
        passwordConfirmation: String
    ): Result<RegisterResponse> = runCatching {
        client.post("$BASE_URL/register") {
            contentType(ContentType.Application.Json)
            header("Accept", "application/json")
            header("X-Yammbo-Vpn", VpnState.header())
            setBody(
                RegisterRequest(
                    email = email,
                    password = password,
                    passwordConfirmation = passwordConfirmation
                )
            )
        }.body<RegisterResponse>()
    }.onFailure {
        Timber.e("YammboApi register error: ${it.message}")
    }

    // Answers like login: {"status":"success","user":{...,"access_token"}} signs the person
    // straight in; a wrong or expired code is a 422 and too many tries a 429, both with a
    // ready-to-show Spanish `message`.
    suspend fun verifyEmailCode(email: String, code: String): Result<AuthResponse> = runCatching {
        client.post("$BASE_URL/email/verify-code") {
            contentType(ContentType.Application.Json)
            header("Accept", "application/json")
            header("X-Yammbo-Vpn", VpnState.header())
            setBody(VerifyEmailCodeRequest(email = email, code = code))
        }.body<AuthResponse>()
    }.onFailure {
        Timber.e("YammboApi verifyEmailCode error: ${it.message}")
    }

    // Mails a fresh code and voids the previous one.
    suspend fun resendEmailCode(email: String): Result<ResendEmailCodeResponse> = runCatching {
        client.post("$BASE_URL/email/resend") {
            contentType(ContentType.Application.Json)
            header("Accept", "application/json")
            setBody(ResendEmailCodeRequest(email = email))
        }.body<ResendEmailCodeResponse>()
    }.onFailure {
        Timber.e("YammboApi resendEmailCode error: ${it.message}")
    }

    suspend fun forgotPassword(email: String): Result<ForgotPasswordResponse> = runCatching {
        client.post("$BASE_URL/password/email") {
            contentType(ContentType.Application.Json)
            header("Accept", "application/json")
            setBody(ForgotPasswordRequest(email = email))
        }.body<ForgotPasswordResponse>()
    }.onFailure {
        Timber.e("YammboApi forgotPassword error: ${it.message}")
    }

    // Mails a 6-digit reset code. 200 {"status":"sent","message":"..."} whether or not the
    // account exists; 422 and 429 carry a ready-to-show `message`.
    suspend fun requestPasswordResetCode(email: String): Result<ResendEmailCodeResponse> = runCatching {
        client.post("$BASE_URL/password/code") {
            contentType(ContentType.Application.Json)
            header("Accept", "application/json")
            setBody(PasswordResetCodeRequest(email = email))
        }.body<ResendEmailCodeResponse>()
    }.onFailure {
        Timber.e("YammboApi requestPasswordResetCode error: ${it.message}")
    }

    // Answers like login: a 200 signs the person straight in with the token.
    suspend fun resetPasswordWithCode(
        email: String,
        code: String,
        password: String,
        passwordConfirmation: String
    ): Result<AuthResponse> = runCatching {
        client.post("$BASE_URL/password/reset-code") {
            contentType(ContentType.Application.Json)
            header("Accept", "application/json")
            header("X-Yammbo-Vpn", VpnState.header())
            setBody(
                ResetPasswordWithCodeRequest(
                    email = email,
                    code = code,
                    password = password,
                    passwordConfirmation = passwordConfirmation
                )
            )
        }.body<AuthResponse>()
    }.onFailure {
        Timber.e("YammboApi resetPasswordWithCode error: ${it.message}")
    }

    /**
     * Fails (instead of answering "not subscribed") on any non-2xx reply or a body without
     * `subscribed`: a Laravel error page in JSON (`{"message":"Service Unavailable"}` during
     * maintenance) used to parse as subscribed=false and was saved, locking Premium users out.
     * Callers keep the last stored status on failure.
     *
     * The session token identifies the user: the server answers for the token's own account and
     * ignores user_id (kept only for servers/versions that predate the token check).
     */
    suspend fun checkSubscription(userId: Int, token: String?): Result<SubscriptionStatusResponse> = runCatching {
        val response = client.get("${YammboBackend.ORIGIN}/app-music/subscription-status") {
            header("Accept", "application/json")
            if (!token.isNullOrBlank()) header("Authorization", "Bearer $token")
            url { parameters.append("user_id", userId.toString()) }
        }
        check(response.status.isSuccess()) { "HTTP ${response.status.value}" }
        response.body<SubscriptionStatusResponse>()
    }.onFailure {
        Timber.e("YammboApi checkSubscription error: ${it.message}")
    }

    suspend fun logout(token: String): Result<AuthResponse> = runCatching {
        client.get("$BASE_URL/logout") {
            header("Authorization", "Bearer $token")
            header("Accept", "application/json")
        }.body<AuthResponse>()
    }.onFailure {
        Timber.e("YammboApi logout error: ${it.message}")
    }

    suspend fun reportBug(
        name: String,
        email: String,
        message: String,
        appVersion: String,
        device: String,
        token: String?
    ): Result<BugReportResponse> = runCatching {
        client.post("$SUPPORT_BASE/bug-report") {
            contentType(ContentType.Application.Json)
            header("Accept", "application/json")
            if (!token.isNullOrBlank()) header("Authorization", "Bearer $token")
            setBody(BugReportRequest(name, email, message, appVersion, device))
        }.body<BugReportResponse>()
    }.onFailure { Timber.e("YammboApi reportBug error: ${it.message}") }

    /**
     * Report one finished listen so it shows up in the admin panel.
     *
     * Fire and forget: the caller is the playback service finishing a song, and a
     * failed report must never surface to the user or hold up the next track. The
     * server de-duplicates repeats of the same video within a minute, so a retry
     * that the caller cannot know succeeded is harmless.
     *
     * Sent anonymously when there is no token — a play still counts towards the
     * totals, it just is not attributed to anyone.
     */
    suspend fun reportPlay(
        request: PlayReportRequest,
        token: String?
    ): Result<PlayReportResponse> = runCatching {
        client.post("$SUPPORT_BASE/app-plays") {
            contentType(ContentType.Application.Json)
            header("Accept", "application/json")
            if (!token.isNullOrBlank()) header("Authorization", "Bearer $token")
            setBody(request)
        }.body<PlayReportResponse>()
    }.onFailure { Timber.e("YammboApi reportPlay error: ${it.message}") }

    /** What a link shared from the website (music.yammbo.com/track/{number}/…) points at. */
    suspend fun resolveWebTrack(id: String): WebTrackLink? = runCatching {
        client.get("$SUPPORT_BASE/app-links/track/$id") {
            header("Accept", "application/json")
        }.body<WebTrackLink>()
    }.onFailure { Timber.e("YammboApi resolveWebTrack error: ${it.message}") }
        .getOrNull()?.takeIf { it.found }

    /**
     * The songs of a playlist or list shared from the website. Null when the server does not know
     * it, it is private, or the server predates this route: the caller opens the web page instead.
     */
    suspend fun resolveWebList(kind: String, id: String): WebListLink? = runCatching {
        client.get("$SUPPORT_BASE/app-links/$kind/$id") {
            header("Accept", "application/json")
        }.takeIf { it.status.isSuccess() }?.body<WebListLink>()
    }.onFailure { Timber.e("YammboApi resolveWebList error: ${it.message}") }
        .getOrNull()?.takeIf { it.found && it.songs.isNotEmpty() }

    /**
     * Send a batch of app events. False only when it is worth trying again later (no network,
     * a 5xx); a 4xx means the batch itself is wrong, so it is dropped rather than retried.
     */
    suspend fun reportEvents(request: AppEventsRequest, token: String?): Boolean = runCatching {
        val response = client.post("$SUPPORT_BASE/app-events") {
            contentType(ContentType.Application.Json)
            header("Accept", "application/json")
            if (!token.isNullOrBlank()) header("Authorization", "Bearer $token")
            setBody(request)
        }
        if (response.status.value in 400..499) {
            Timber.e("YammboApi reportEvents rejected: ${response.status.value}")
        }
        response.status.value < 500
    }.onFailure { Timber.e("YammboApi reportEvents error: ${it.message}") }.getOrDefault(false)

    // TV Link (QR device pairing)
    private const val TV_LINK_BASE = "${YammboBackend.ORIGIN}/api/v1/tv-link"

    suspend fun tvLinkGenerate(): Result<TvLinkGenerateResponse> = runCatching {
        client.post("$TV_LINK_BASE/generate") {
            contentType(ContentType.Application.Json)
            header("Accept", "application/json")
        }.body<TvLinkGenerateResponse>()
    }.onFailure {
        Timber.e("YammboApi tvLinkGenerate error: ${it.message}")
    }

    suspend fun tvLinkPoll(code: String): Result<TvLinkPollResponse> = runCatching {
        client.post("$TV_LINK_BASE/poll") {
            contentType(ContentType.Application.Json)
            header("Accept", "application/json")
            setBody(TvLinkPollRequest(code = code))
        }.body<TvLinkPollResponse>()
    }.onFailure {
        Timber.e("YammboApi tvLinkPoll error: ${it.message}")
    }

    /**
     * Confirms a TV pairing code as the currently logged-in mobile user.
     * Uses Sanctum Bearer auth with the existing app token.
     * Returns the raw HTTP status code so callers can show friendly errors.
     */
    suspend fun tvLinkConfirmFromApp(code: String, bearerToken: String): Result<Int> = runCatching {
        val response = client.post("$TV_LINK_BASE/confirm-app") {
            contentType(ContentType.Application.Json)
            header("Accept", "application/json")
            header("Authorization", "Bearer $bearerToken")
            setBody(TvLinkPollRequest(code = code))
        }
        response.status.value
    }.onFailure {
        Timber.e("YammboApi tvLinkConfirmFromApp error: ${it.message}")
    }
}
