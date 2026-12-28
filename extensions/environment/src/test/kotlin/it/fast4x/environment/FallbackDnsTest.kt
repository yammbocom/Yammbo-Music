package it.fast4x.environment

import it.fast4x.environment.utils.FallbackDns
import okhttp3.Dns
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class FallbackDnsTest {
    private val chosen = listOf(InetAddress.getByAddress(byteArrayOf(1, 1, 1, 1)))
    private val system = listOf(InetAddress.getByAddress(byteArrayOf(8, 8, 8, 8)))
    private var clock = 0L
    private var primaryCalls = 0
    private var primaryAnswer: () -> List<InetAddress> = { chosen }

    private fun dns(fallback: Dns = Dns { system }) = FallbackDns(
        primary = Dns { primaryCalls++; primaryAnswer() },
        fallback = fallback,
        retryAfterMs = 1_000,
        now = { clock },
    )

    @Test
    fun `uses the chosen server while it answers`() {
        assertEquals(chosen, dns(Dns { error("not needed") }).lookup("a"))
    }

    @Test
    fun `falls back and tries the chosen server again later`() {
        val dns = dns()
        primaryAnswer = { throw SocketTimeoutException() }
        assertEquals(system, dns.lookup("a"))
        assertEquals(system, dns.lookup("b"))
        assertEquals(1, primaryCalls)

        clock = 1_000
        primaryAnswer = { chosen }
        assertEquals(chosen, dns.lookup("a"))
        assertEquals(chosen, dns.lookup("b"))
        assertEquals(3, primaryCalls)
    }

    @Test
    fun `an empty answer counts as a failure`() {
        primaryAnswer = { emptyList() }
        assertEquals(system, dns().lookup("a"))
    }

    @Test
    fun `being offline does not give up on the chosen server`() {
        val dns = dns(Dns { throw UnknownHostException() })
        primaryAnswer = { throw SocketTimeoutException() }
        assertFailsWith<UnknownHostException> { dns.lookup("a") }
        primaryAnswer = { chosen }
        assertEquals(chosen, dns.lookup("a"))
    }
}
