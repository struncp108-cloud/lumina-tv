package cz.vistio.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import cz.vistio.domain.LiveChannel
import cz.vistio.ui.R
import cz.vistio.ui.components.ChannelCard
import cz.vistio.ui.components.FocusMemory
import cz.vistio.ui.components.Pivot
import cz.vistio.ui.components.rememberFocusMemory
import cz.vistio.ui.theme.VistioColors
import cz.vistio.ui.theme.VistioDimens

data class Shelf(val key: String, val title: String, val channels: List<LiveChannel>)

/** Svislý seznam vodorovných řad kanálů (domů, kategorie, oblíbené, historie). */
@Composable
fun ChannelShelves(
    shelves: List<Shelf>,
    data: Channels,
    autoFocus: Boolean,
    header: @Composable () -> Unit,
) {
    val first = shelves.firstOrNull()?.let { shelf -> shelf.channels.firstOrNull()?.let { "${shelf.key}:${it.id}" } }
    val focus = rememberFocusMemory(defaultKey = first.orEmpty(), autoFocus = autoFocus)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = VistioDimens.ScreenVertical),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item(key = "header") { header() }
        items(shelves, key = { it.key }) { shelf -> ShelfRow(shelf, data, focus) }
    }
}

@Composable
private fun ShelfRow(shelf: Shelf, data: Channels, focus: FocusMemory) {
    Column {
        Text(
            shelf.title,
            fontSize = 19.sp,
            fontWeight = FontWeight.SemiBold,
            color = VistioColors.Text,
            modifier = Modifier.padding(horizontal = VistioDimens.ScreenHorizontal),
        )
        Pivot(start = VistioDimens.ScreenHorizontal) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = VistioDimens.ScreenHorizontal, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(VistioDimens.Gap),
            ) {
                items(shelf.channels, key = { it.id }) { channel ->
                    ChannelCard(
                        channel = channel,
                        subtitle = data.nowPlaying[channel.id] ?: stringResource(R.string.live_now),
                        favorite = channel.id in data.favorites,
                        onClick = { data.open(channel, shelf.channels) },
                        onLongClick = { data.toggleFavorite(channel) },
                        modifier = Modifier.width(216.dp).then(focus.modifier("${shelf.key}:${channel.id}")),
                        programInfo = data.programInfo[channel.id],
                    )
                }
            }
        }
    }
}
