package it.fast4x.environment.utils

import okhttp3.Dns
import java.io.IOException
import java.net.InetAddress
import java.net.UnknownHostException

/**
 * Resolves with the DNS-over-HTTPS server the user chose and falls back to the system's when it
 * does not answer: a network that blocks it would otherwise leave the app without a connection.
 * After a fallback the chosen server is skipped for [retryAfterMs], so that its timeout is not paid
 * on every request, and then tried again. Based on RiPlay's FallbackDns.
 */
class FallbackDns(
    private val primary: Dns,
    private val fallback: Dns = Dns.SYSTEM,
    private val retryAfterMs: Long = 5 * 60_000L,
    private val now: () -> Long = { System.nanoTime() / 1_000_000 },
) : Dns {

    @Volatile
    private var skipUntil: Long? = null

    override fun lookup(hostname: String): List<InetAddress> {
        skipUntil?.let { if (now() < it) return fallback.lookup(hostname) }

        val cause: IOException = try {
            val addresses = primary.lookup(hostname)
            if (addresses.isNotEmpty()) {
                skipUntil = null
                return addresses
            }
            UnknownHostException("No address for $hostname")
        } catch (e: IOException) {
            e
        }

        // When the system cannot resolve it either the phone is offline: the choice still stands.
        val addresses = try {
            fallback.lookup(hostname)
        } catch (e: IOException) {
            e.addSuppressed(cause)
            throw e
        }
        skipUntil = now() + retryAfterMs
        return addresses
    }
}
