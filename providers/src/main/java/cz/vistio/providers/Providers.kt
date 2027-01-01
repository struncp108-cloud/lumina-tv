package cz.vistio.providers

import cz.vistio.domain.ChannelGenre
import cz.vistio.domain.IntegrationStatus
import cz.vistio.domain.LiveChannel
import cz.vistio.domain.Provider
import cz.vistio.domain.ProviderId
import cz.vistio.domain.ProviderInfo
import cz.vistio.domain.ProviderLink

// Moduly jen odkazují na oficiální stránky stanic. Stream z nich nezískávají:
// přehrávač, přihlášení, reklamy v přehrávači i ochrana obsahu patří stanici.
// Adresy ověřeny na webech stanic 30. 12. 2026.

class NovaProvider : Provider {
    override val info = ProviderInfo(ProviderId.NOVA, "TV Nova", IntegrationStatus.PARTIAL)
    override val allowedDomains = listOf("nova.cz", "oneplay.cz")
    override val programmeUrl: String? = "https://tv.nova.cz/program"
    override val links = listOf(
        ProviderLink("Pořady", "https://tv.nova.cz/porady"),
        ProviderLink("Moje oblíbené", "https://tv.nova.cz/oblibene"),
        ProviderLink("Přihlášení", "https://tv.nova.cz/prihlaseni"),
    )
    override val liveChannels = listOf(
        LiveChannel("nova-nova", ProviderId.NOVA, "Nova", "https://tv.nova.cz/sledujte-zive/1-nova", ChannelGenre.GENERAL, "nova:1-nova"),
        LiveChannel("nova-cinema", ProviderId.NOVA, "Nova Cinema", "https://tv.nova.cz/sledujte-zive/2-nova-cinema", ChannelGenre.FILMS, "nova:2-nova-cinema"),
        LiveChannel("nova-action", ProviderId.NOVA, "Nova Action", "https://tv.nova.cz/sledujte-zive/3-nova-action", ChannelGenre.ENTERTAINMENT, "nova:3-nova-action"),
        LiveChannel("nova-fun", ProviderId.NOVA, "Nova Fun", "https://tv.nova.cz/sledujte-zive/4-nova-fun", ChannelGenre.ENTERTAINMENT, "nova:4-nova-fun"),
        LiveChannel("nova-lady", ProviderId.NOVA, "Nova Lady", "https://tv.nova.cz/sledujte-zive/29-nova-lady", ChannelGenre.ENTERTAINMENT, "nova:29-nova-lady"),
        LiveChannel("nova-krimi", ProviderId.NOVA, "Nova Krimi", "https://tv.nova.cz/sledujte-zive/5-nova-krimi", ChannelGenre.ENTERTAINMENT, "nova:5-nova-krimi"),
    )
}

class PrimaProvider : Provider {
    override val info = ProviderInfo(ProviderId.PRIMA, "Prima+", IntegrationStatus.PARTIAL)
    override val allowedDomains = listOf("iprima.cz")
    override val programmeUrl: String? = "https://www.iprima.cz/tv-program"
    override val links = listOf(ProviderLink("Web Prima+", "https://www.iprima.cz/"))
    override val liveChannels = listOf(
        LiveChannel("prima-prima", ProviderId.PRIMA, "Prima", "https://www.iprima.cz/zive/prima", ChannelGenre.GENERAL, "prima:prima"),
        LiveChannel("prima-zoom", ProviderId.PRIMA, "Prima ZOOM", "https://www.iprima.cz/zive/zoom", ChannelGenre.DOCUMENTARIES, "prima:zoom"),
        LiveChannel("prima-love", ProviderId.PRIMA, "Prima LOVE", "https://www.iprima.cz/zive/love", ChannelGenre.ENTERTAINMENT, "prima:love"),
        LiveChannel("prima-krimi", ProviderId.PRIMA, "Prima KRIMI", "https://www.iprima.cz/zive/krimi", ChannelGenre.ENTERTAINMENT, "prima:krimi"),
        LiveChannel("prima-cool", ProviderId.PRIMA, "Prima COOL", "https://www.iprima.cz/zive/cool", ChannelGenre.ENTERTAINMENT, "prima:cool"),
        LiveChannel("prima-max", ProviderId.PRIMA, "Prima MAX", "https://www.iprima.cz/zive/max", ChannelGenre.FILMS, "prima:max"),
        LiveChannel("prima-show", ProviderId.PRIMA, "Prima SHOW", "https://www.iprima.cz/zive/show", ChannelGenre.ENTERTAINMENT, "prima:show"),
        LiveChannel("prima-star", ProviderId.PRIMA, "Prima STAR", "https://www.iprima.cz/zive/star", ChannelGenre.ENTERTAINMENT, "prima:star"),
        LiveChannel("prima-sport", ProviderId.PRIMA, "Prima SPORT", "https://www.iprima.cz/zive/sport", ChannelGenre.SPORT, "prima:sport"),
        LiveChannel("prima-cnn", ProviderId.PRIMA, "CNN Prima News", "https://cnn.iprima.cz/vysilani", ChannelGenre.NEWS, "prima:cnn"),
    )
}

class IPlayerProvider : Provider {
    override val info = ProviderInfo(ProviderId.CT, "ČT iVysílání", IntegrationStatus.PARTIAL)
    override val allowedDomains = listOf("ceskatelevize.cz")
    override val programmeUrl: String? = null
    override val links = listOf(ProviderLink("Pořady", "https://www.ceskatelevize.cz/porady/"))
    override val liveChannels = listOf(
        LiveChannel("ct-1", ProviderId.CT, "ČT1", "https://www.ceskatelevize.cz/zive/ct1/", ChannelGenre.GENERAL, "ct1"),
        LiveChannel("ct-2", ProviderId.CT, "ČT2", "https://www.ceskatelevize.cz/zive/ct2/", ChannelGenre.GENERAL, "ct2"),
        LiveChannel("ct-24", ProviderId.CT, "ČT24", "https://www.ceskatelevize.cz/zive/ct24/", ChannelGenre.NEWS, "ct24"),
        LiveChannel("ct-sport", ProviderId.CT, "ČT sport", "https://www.ceskatelevize.cz/zive/sport/", ChannelGenre.SPORT, "ct4"),
        LiveChannel("ct-decko", ProviderId.CT, "ČT :D Déčko", "https://www.ceskatelevize.cz/zive/decko/", ChannelGenre.KIDS, "ct5"),
    )
}

fun allProviders(): List<Provider> = listOf(IPlayerProvider(), NovaProvider(), PrimaProvider())
