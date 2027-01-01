package cz.vistio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import cz.vistio.domain.ProviderId
import cz.vistio.ui.R
import cz.vistio.ui.components.FocusCard
import cz.vistio.ui.components.providerColor
import cz.vistio.ui.components.providerShortName
import cz.vistio.ui.theme.VistioColors
import cz.vistio.ui.theme.VistioDimens

@Composable
fun HomeScreen(data: Channels, autoFocus: Boolean) {
    val recent = data.byIds(data.history)
    val favorites = data.byIds(data.favorites)
    val shelves = buildList {
        if (recent.isNotEmpty()) add(Shelf("recent", stringResource(R.string.row_recent), recent))
        if (favorites.isNotEmpty()) add(Shelf("favorites", stringResource(R.string.menu_favorites), favorites))
        ProviderId.entries.asReversed().forEach { id ->
            add(Shelf(id.name, stringResource(providerLabel(id)), data.all.filter { it.provider == id }))
        }
    }
    val featured = recent.firstOrNull() ?: data.all.firstOrNull()

    ChannelShelves(shelves, data, autoFocus) {
        if (featured != null) {
            val info = data.programInfo[featured.id]
            val accent = providerColor(featured.provider)
            val shape = RoundedCornerShape(18.dp)
            Box(
                modifier = Modifier
                    .padding(horizontal = VistioDimens.ScreenHorizontal)
                    .fillMaxWidth()
                    .clip(shape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                accent.copy(alpha = 0.42f),
                                VistioColors.Card,
                                VistioColors.BackgroundElevated,
                            ),
                        ),
                    )
                    .border(1.dp, VistioColors.BorderSubtle, shape)
                    .padding(horizontal = 28.dp, vertical = 22.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0x33FF3B5C))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.size(6.dp).clip(CircleShape).background(VistioColors.Live))
                                Text(
                                    "ŽIVĚ NYNÍ",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = VistioColors.Text,
                                )
                            }
                            Text(
                                providerShortName(featured.provider),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = VistioColors.TextSecondary,
                            )
                            info?.timeRange?.let { range ->
                                Text(range, fontSize = 12.sp, color = VistioColors.TextMuted)
                            }
                        }

                        Text(
                            featured.name,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Bold,
                            color = VistioColors.Text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        Text(
                            info?.currentTitle ?: data.nowPlaying[featured.id] ?: stringResource(R.string.hero_text),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = VistioColors.Accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        if (info != null && info.detail.isNotEmpty()) {
                            Text(
                                info.detail,
                                fontSize = 13.sp,
                                color = VistioColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (info != null && info.progress > 0f) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(top = 2.dp),
                            ) {
                                Box(
                                    Modifier
                                        .weight(1f, fill = false)
                                        .fillMaxWidth(0.55f)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(Color(0x26FFFFFF)),
                                ) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth(info.progress.coerceIn(0.05f, 1f))
                                            .fillMaxHeight()
                                            .background(VistioColors.Accent),
                                    )
                                }
                                info.nextTitle?.let { next ->
                                    Text(
                                        stringResource(R.string.next_up, next),
                                        fontSize = 12.sp,
                                        color = VistioColors.TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    FocusCard(
                        onClick = { data.open(featured, data.all) },
                        containerColor = VistioColors.Accent,
                    ) {
                        Text(
                            "▶  ${stringResource(R.string.hero_watch)}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = VistioColors.Background,
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 13.dp),
                        )
                    }
                }
            }
        }
    }
}
