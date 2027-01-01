package cz.vistio.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import cz.vistio.domain.searchChannels
import cz.vistio.ui.LocalTouchUi
import cz.vistio.ui.R
import cz.vistio.ui.components.ChannelCard
import cz.vistio.ui.components.Keyboard
import cz.vistio.ui.components.rememberFocusMemory
import cz.vistio.ui.theme.VistioColors
import cz.vistio.ui.theme.VistioDimens

/** Hledá v názvech kanálů a v právě běžících pořadech. */
@Composable
fun SearchScreen(data: Channels, autoFocus: Boolean) {
    var query by rememberSaveable { mutableStateOf("") }
    val focus = rememberFocusMemory(defaultKey = "key:a", autoFocus = autoFocus)
    val byName = searchChannels(data.all, query)
    val byShow = if (query.isBlank()) {
        emptyList()
    } else {
        data.all.filter { data.nowPlaying[it.id]?.contains(query.trim(), ignoreCase = true) == true }
    }
    val results = (byName + byShow).distinct()

    val keyboard: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                query.ifEmpty { stringResource(R.string.search_hint) },
                fontSize = 22.sp,
                maxLines = 1,
                color = if (query.isEmpty()) VistioColors.TextMuted else VistioColors.Text,
            )
            Keyboard(query, { query = it }, focus)
        }
    }
    val grid: @Composable (Modifier) -> Unit = { modifier ->
        if (results.isEmpty()) {
            Text(stringResource(R.string.search_empty), color = VistioColors.TextMuted, modifier = modifier.padding(8.dp))
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(150.dp),
                modifier = modifier,
                contentPadding = PaddingValues(10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(results, key = { it.id }) { channel ->
                    ChannelCard(
                        channel = channel,
                        subtitle = data.nowPlaying[channel.id] ?: stringResource(R.string.live_now),
                        favorite = channel.id in data.favorites,
                        onClick = { data.open(channel, results) },
                        onLongClick = { data.toggleFavorite(channel) },
                        modifier = Modifier.fillMaxWidth().then(focus.modifier("result:${channel.id}")),
                        programInfo = data.programInfo[channel.id],
                    )
                }
            }
        }
    }

    val padding = Modifier.fillMaxSize()
        .padding(horizontal = VistioDimens.ScreenHorizontal, vertical = VistioDimens.ScreenVertical)
    if (LocalTouchUi.current) {
        Column(padding, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            keyboard(Modifier.fillMaxWidth())
            grid(Modifier.weight(1f))
        }
    } else {
        Row(padding, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            keyboard(Modifier.width(300.dp))
            grid(Modifier.weight(1f))
        }
    }
}
