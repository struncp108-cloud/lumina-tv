package cz.vistio.domain

enum class ProviderId { NOVA, PRIMA, CT }

enum class IntegrationStatus {
    FULL,
    PARTIAL,
    REQUIRES_PERMISSION,
    UNSUPPORTED,
}

data class ProviderInfo(
    val id: ProviderId,
    val displayName: String,
    val status: IntegrationStatus,
)

enum class ChannelGenre { GENERAL, NEWS, SPORT, FILMS, DOCUMENTARIES, ENTERTAINMENT, KIDS }

/** Živý kanál: oficiální stránka stanice s jejím vlastním přehrávačem. */
data class LiveChannel(
    val id: String,
    val provider: ProviderId,
    val name: String,
    val pageUrl: String,
    val genre: ChannelGenre,
    /** Kód kanálu v oficiálním XML programu ČT, jinak null. */
    val guideCode: String? = null,
)

/** Odkaz na část webu stanice (pořady, účet). */
data class ProviderLink(val title: String, val url: String)

interface Provider {
    val info: ProviderInfo
    val liveChannels: List<LiveChannel>

    /** Domény, na kterých smí zůstat stránka otevřená ve Vistiu. */
    val allowedDomains: List<String>

    /** Oficiální stránka s TV programem, pokud ji stanice má. */
    val programmeUrl: String?
    val links: List<ProviderLink>
}
