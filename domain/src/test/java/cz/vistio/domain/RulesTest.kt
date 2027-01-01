package cz.vistio.domain

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class RulesTest {
    private val ct = LiveChannel("d", ProviderId.CT, "ČT :D Déčko", "https://x.cz", ChannelGenre.KIDS)

    @Test
    fun searchIgnoresDiacriticsAndCase() {
        assertEquals(listOf(ct), searchChannels(listOf(ct), "DECKO"))
        assertEquals(emptyList<LiveChannel>(), searchChannels(listOf(ct), "nova"))
    }

    @Test
    fun historyKeepsNewestFirstWithoutDuplicates() {
        assertEquals(listOf("b", "a"), pushHistory(listOf("a", "b"), "b"))
        assertEquals(listOf("c", "a"), pushHistory(listOf("a", "b"), "c", limit = 2))
    }

    @Test
    fun findsProgrammeOnAir() {
        val day = LocalDateTime.of(2026, 12, 30, 10, 0)
        val list = listOf(Programme(day, "A", ""), Programme(day.plusHours(1), "B", ""))
        assertEquals(0, onAirIndex(list, day.plusMinutes(30)))
        assertEquals(1, onAirIndex(list, day.plusHours(2)))
        assertEquals(-1, onAirIndex(list, day.minusMinutes(1)))
    }
}
