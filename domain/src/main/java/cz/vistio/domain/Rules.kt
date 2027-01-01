package cz.vistio.domain

import java.text.Normalizer
import java.time.LocalDateTime

/** Jeden pořad v TV programu. */
data class Programme(
    val start: LocalDateTime,
    val title: String,
    val detail: String,
)

/** Právě běžící pořad se začátkem a koncem v milisekundách. */
data class OnAir(val title: String, val start: Long, val end: Long)

/** Program kanálů, který aplikace průběžně stahuje a přehrávač z něj čte. */
object Schedule {
    @Volatile
    var shows: Map<String, List<OnAir>> = emptyMap()

    fun now(channelId: String, time: Long): OnAir? =
        shows[channelId]?.firstOrNull { time >= it.start && time < it.end }
}

/** Pořad, který právě běží, nebo -1. */
fun onAirIndex(programmes: List<Programme>, now: LocalDateTime): Int =
    programmes.indexOfLast { !it.start.isAfter(now) }

private val marks = Regex("\\p{Mn}+")

fun normalize(text: String): String =
    Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD).replace(marks, "").trim()

/** Hledání bez ohledu na velikost písmen, háčky a čárky. */
fun searchChannels(channels: List<LiveChannel>, query: String): List<LiveChannel> {
    val needle = normalize(query)
    return if (needle.isEmpty()) channels else channels.filter { needle in normalize(it.name) }
}

/** Naposledy sledovaný kanál je první, bez opakování. */
fun pushHistory(history: List<String>, id: String, limit: Int = 20): List<String> =
    (listOf(id) + history.filter { it != id }).take(limit)
