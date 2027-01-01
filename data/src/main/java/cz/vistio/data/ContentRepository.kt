package cz.vistio.data

import cz.vistio.domain.LiveChannel
import cz.vistio.domain.Provider
import cz.vistio.domain.ProviderId
import cz.vistio.domain.ProviderInfo
import cz.vistio.domain.ProviderLink

class ContentRepository(private val providers: List<Provider>) {
    val channels: List<LiveChannel> = providers.flatMap { it.liveChannels }

    fun providerInfos(): List<ProviderInfo> = providers.map { it.info }

    fun allowedDomains(id: ProviderId): List<String> = providers.first { it.info.id == id }.allowedDomains

    fun programmeUrl(id: ProviderId): String? = providers.first { it.info.id == id }.programmeUrl

    fun links(id: ProviderId): List<ProviderLink> = providers.first { it.info.id == id }.links
}
