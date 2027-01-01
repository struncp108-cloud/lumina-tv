package cz.vistio.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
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
import cz.vistio.domain.ProviderId
import cz.vistio.domain.ProviderLink
import cz.vistio.ui.R
import cz.vistio.ui.components.Chip
import cz.vistio.ui.components.ScreenHeader
import cz.vistio.ui.components.rememberFocusMemory
import cz.vistio.ui.theme.VistioColors
import cz.vistio.ui.theme.VistioDimens

/** Pořady a účet na webech stanic. */
@Composable
fun ShowsScreen(
    providers: List<Pair<ProviderId, List<ProviderLink>>>,
    autoFocus: Boolean,
    open: (ProviderId, ProviderLink) -> Unit,
) {
    val first = providers.firstOrNull()?.let { (id, links) -> links.firstOrNull()?.let { "$id:${it.url}" } }
    val focus = rememberFocusMemory(defaultKey = first.orEmpty(), autoFocus = autoFocus)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = VistioDimens.ScreenHorizontal, vertical = VistioDimens.ScreenVertical),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { ScreenHeader(stringResource(R.string.menu_shows), stringResource(R.string.shows_description)) }
        items(providers, key = { it.first }) { (id, links) ->
            Column {
                Text(stringResource(providerLabel(id)), fontSize = 19.sp, fontWeight = FontWeight.SemiBold,
                    color = VistioColors.Text)
                LazyRow(
                    contentPadding = PaddingValues(vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(VistioDimens.Gap),
                ) {
                    items(links, key = { it.url }) { link ->
                        Chip(link.title, onClick = { open(id, link) }, modifier = focus.modifier("$id:${link.url}"))
                    }
                }
            }
        }
    }
}
