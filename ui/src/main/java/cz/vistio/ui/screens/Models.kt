package cz.vistio.ui.screens

import androidx.annotation.StringRes
import cz.vistio.domain.ChannelGenre
import cz.vistio.domain.LiveChannel
import cz.vistio.domain.ProviderId
import cz.vistio.ui.R

/** Informace o právě běžícím a následujícím pořadu pro zobrazení v kartě kanálu a banneru. */
data class ChannelProgramInfo(
    val currentTitle: String,
    val nextTitle: String? = null,
    val timeRange: String? = null,
    val progress: Float = 0f,
    val detail: String = "",
)

/** Co obrazovky potřebují vědět o kanálech. */
data class Channels(
    val all: List<LiveChannel>,
    val favorites: List<String>,
    val history: List<String>,
    /** Právě běžící pořad podle id kanálu (jen kde máme program). */
    val nowPlaying: Map<String, String>,
    /** Rozšířené informace o aktuálním a následujícím pořadu podle id kanálu. */
    val programInfo: Map<String, ChannelProgramInfo> = emptyMap(),
    val open: (LiveChannel, List<LiveChannel>) -> Unit,
    val toggleFavorite: (LiveChannel) -> Unit,
) {
    fun byIds(ids: List<String>): List<LiveChannel> = ids.mapNotNull { id -> all.firstOrNull { it.id == id } }
}

@StringRes
fun genreLabel(genre: ChannelGenre): Int = when (genre) {
    ChannelGenre.GENERAL -> R.string.genre_general
    ChannelGenre.NEWS -> R.string.genre_news
    ChannelGenre.SPORT -> R.string.genre_sport
    ChannelGenre.FILMS -> R.string.genre_films
    ChannelGenre.DOCUMENTARIES -> R.string.genre_documentaries
    ChannelGenre.ENTERTAINMENT -> R.string.genre_entertainment
    ChannelGenre.KIDS -> R.string.genre_kids
}

@StringRes
fun providerLabel(id: ProviderId): Int = when (id) {
    ProviderId.CT -> R.string.provider_ct
    ProviderId.NOVA -> R.string.provider_nova
    ProviderId.PRIMA -> R.string.provider_prima
}
