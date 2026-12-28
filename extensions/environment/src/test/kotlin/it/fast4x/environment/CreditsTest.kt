package it.fast4x.environment

import it.fast4x.environment.models.NavigationEndpoint
import it.fast4x.environment.models.Runs
import it.fast4x.environment.models.credits
import kotlin.test.Test
import kotlin.test.assertEquals

class CreditsTest {
    private fun plain(text: String) = Runs.Run(text, null)
    private fun artist(name: String) = Runs.Run(
        name,
        NavigationEndpoint(null, null, NavigationEndpoint.Endpoint.Browse(browseId = "UC$name"), null)
    )

    @Test
    fun `keeps only the linked artists`() {
        val runs = listOf(artist("50 Cent"), plain(" & "), artist("Olivia"), plain(" • "), plain("12M views"))
        assertEquals(listOf("50 Cent", "Olivia"), runs.credits().map { it.text })
    }

    @Test
    fun `without links drops only the separators`() {
        val runs = listOf(plain("The Beatles"), plain(", "), plain("Selena"), plain(" • "))
        assertEquals(listOf("The Beatles", "Selena"), runs.credits().map { it.text })
    }
}
