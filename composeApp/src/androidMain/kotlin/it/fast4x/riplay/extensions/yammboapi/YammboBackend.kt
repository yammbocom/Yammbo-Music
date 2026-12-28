package it.fast4x.riplay.extensions.yammboapi

import android.content.Context
import android.net.Uri
import com.yambo.music.BuildConfig
import it.fast4x.riplay.extensions.customtabs.YammboCustomTabs

/**
 * Where the Yammbo backend lives. Release builds always talk to [PUBLIC_HOST]; a debug build can
 * be pointed at another server with `-PyammboHost=<host>`.
 *
 * Links people share, the update check and the Cast receiver stay on the public site whatever the
 * build: they are not part of the server under test.
 */
object YammboBackend {
    const val PUBLIC_HOST = "music.yammbo.com"
    const val HOST: String = BuildConfig.YAMMBO_HOST
    const val ORIGIN = "https://$HOST"

    fun isOurs(host: String?): Boolean = host == PUBLIC_HOST || host == HOST

    fun openPricing(context: Context) = openAccountPage(context, "/app-music/pricing")

    fun openBilling(context: Context) = openAccountPage(context, "/app-music/billing")

    /**
     * The token is what signs the person in on these pages. `user_id` alone means nothing to the
     * new server, which then shows prices to a stranger; it is still sent for the current one.
     */
    private fun openAccountPage(context: Context, path: String) {
        val auth = YammboAuthManager(context)
        val url = Uri.parse(ORIGIN + path).buildUpon().apply {
            auth.getUserId().takeIf { it > 0 }?.let { appendQueryParameter("user_id", it.toString()) }
            auth.getAccessToken()?.takeIf { it.isNotEmpty() }?.let { appendQueryParameter("token", it) }
            appendQueryParameter("lang", "es")
        }.build().toString()
        YammboCustomTabs.open(context, url)
    }
}
