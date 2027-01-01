package cz.vistio.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import cz.vistio.domain.ChannelGenre
import cz.vistio.ui.R
import cz.vistio.ui.components.Chip
import cz.vistio.ui.components.ScreenHeader
import cz.vistio.ui.components.rememberFocusMemory
import cz.vistio.ui.theme.VistioDimens

@Composable
fun CategoriesScreen(data: Channels, autoFocus: Boolean) {
    val shelves = ChannelGenre.entries.mapNotNull { genre ->
        val list = data.all.filter { it.genre == genre }
        if (list.isEmpty()) null else Shelf(genre.name, stringResource(genreLabel(genre)), list)
    }
    ChannelShelves(shelves, data, autoFocus) {
        Header(R.string.menu_categories, R.string.categories_description)
    }
}

@Composable
fun FavoritesScreen(data: Channels, autoFocus: Boolean, onHome: () -> Unit) {
    val list = data.byIds(data.favorites)
    if (list.isEmpty()) {
        EmptyScreen(R.string.menu_favorites, R.string.favorites_empty, autoFocus, onHome)
        return
    }
    // Po odebrání položky se focus vrátí na první zbývající.
    key(list.size) {
        ChannelShelves(listOf(Shelf("fav", stringResource(R.string.menu_favorites), list)), data, autoFocus) {
            Header(R.string.menu_favorites, R.string.favorites_description)
        }
    }
}

@Composable
fun HistoryScreen(data: Channels, autoFocus: Boolean, onClear: () -> Unit, onHome: () -> Unit) {
    val list = data.byIds(data.history)
    if (list.isEmpty()) {
        EmptyScreen(R.string.menu_history, R.string.history_empty, autoFocus, onHome)
        return
    }
    ChannelShelves(listOf(Shelf("history", stringResource(R.string.row_recent), list)), data, autoFocus) {
        Header(R.string.menu_history, R.string.history_description)
        Chip(
            stringResource(R.string.history_clear),
            onClick = onClear,
            modifier = Modifier.padding(horizontal = VistioDimens.ScreenHorizontal),
        )
    }
}

@Composable
private fun Header(title: Int, description: Int) {
    Box(Modifier.padding(horizontal = VistioDimens.ScreenHorizontal)) {
        ScreenHeader(stringResource(title), stringResource(description))
    }
}

/** Prázdný seznam s vysvětlením; focus zůstává na menu. */
@Composable
private fun EmptyScreen(title: Int, description: Int, autoFocus: Boolean, onHome: () -> Unit) {
    val focus = rememberFocusMemory(defaultKey = "info", autoFocus = autoFocus)
    Box(Modifier.padding(horizontal = VistioDimens.ScreenHorizontal, vertical = VistioDimens.ScreenVertical)) {
        androidx.compose.foundation.layout.Column {
            ScreenHeader(stringResource(title), stringResource(description))
            Chip(stringResource(R.string.back_home), onClick = onHome, modifier = focus.modifier("info").padding(top = 16.dp))
        }
    }
}
