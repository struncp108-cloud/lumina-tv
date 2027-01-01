package cz.vistio.data

import cz.vistio.domain.Programme
import java.io.ByteArrayInputStream
import java.net.URLEncoder
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

/**
 * Oficiální XML TV program ČT (ceskatelevize.cz/xml/tv-program). Vyžaduje vlastní
 * registrované jméno uživatele. Data se drží jen v paměti a nikam se nepředávají.
 */
class CtGuide(
    private val download: (String) -> ByteArray,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val cache = HashMap<String, Pair<Long, List<Programme>>>()

    @Synchronized
    fun load(user: String, code: String, date: LocalDate): List<Programme> {
        val url = url(user, code, date)
        cache[url]?.let { (time, list) -> if (clock() - time < CACHE_MS) return list }
        val list = parse(download(url), date)
        check(list.isNotEmpty()) { "Program je prázdný. Zkontrolujte jméno uživatele." }
        cache[url] = clock() to list
        return list
    }

    companion object {
        private const val CACHE_MS = 30 * 60 * 1000L
        private val day = DateTimeFormatter.ofPattern("dd.MM.yyyy")
        private val time = DateTimeFormatter.ofPattern("H:mm")

        fun url(user: String, code: String, date: LocalDate): String =
            "https://www.ceskatelevize.cz/services-old/programme/xml/schedule.php" +
                "?user=${URLEncoder.encode(user, "UTF-8")}&date=${date.format(day)}&channel=$code"

        /** Časy po půlnoci patří do následujícího dne. */
        fun parse(xml: ByteArray, date: LocalDate): List<Programme> {
            val factory = DocumentBuilderFactory.newInstance()
            runCatching { factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            val document = factory.newDocumentBuilder().parse(ByteArrayInputStream(xml))
            val nodes = document.getElementsByTagName("porad")
            val result = ArrayList<Programme>(nodes.length)
            var current = date
            var previous: LocalTime? = null
            for (i in 0 until nodes.length) {
                val show = nodes.item(i) as Element
                val start = runCatching { LocalTime.parse(show.text("cas"), time) }.getOrNull() ?: continue
                if (previous != null && start.isBefore(previous)) current = current.plusDays(1)
                previous = start
                val title = show.text("nazev").ifEmpty { show.text("nadtitul") }
                if (title.isEmpty()) continue
                val detail = listOf(show.text("nazev_casti"), show.text("noticka"))
                    .filter { it.isNotEmpty() }
                    .joinToString(" · ")
                result += Programme(current.atTime(start), title, detail)
            }
            return result
        }

        private fun Element.text(tag: String): String =
            getElementsByTagName(tag).item(0)?.textContent?.trim().orEmpty()
    }
}
