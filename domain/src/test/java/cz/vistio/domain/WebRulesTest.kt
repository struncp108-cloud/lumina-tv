package cz.vistio.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebRulesTest {
    private val domains = listOf("iprima.cz")

    @Test
    fun allowsOwnDomainAndSubdomains() {
        assertTrue(isAllowedPage("https://www.iprima.cz/zive/prima", domains))
        assertTrue(isAllowedPage("https://ucet.iprima.cz/ucet/prihlaseni?x=a|b", domains))
    }

    @Test
    fun blocksForeignAndLookalikeAddresses() {
        assertFalse(isAllowedPage("https://example.com/?u=https://iprima.cz", domains))
        assertFalse(isAllowedPage("https://eviliprima.cz/", domains))
        assertFalse(isAllowedPage("https://iprima.cz.example.com/", domains))
        assertFalse(isAllowedPage("http://www.iprima.cz/", domains))
        assertFalse(isAllowedPage("intent://iprima.cz/#Intent;end", domains))
    }
}
