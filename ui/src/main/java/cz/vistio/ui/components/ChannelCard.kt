package cz.vistio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import cz.vistio.domain.LiveChannel
import cz.vistio.domain.ProviderId
import cz.vistio.ui.screens.ChannelProgramInfo
import cz.vistio.ui.theme.VistioColors

fun providerColor(id: ProviderId): Color = when (id) {
    ProviderId.CT -> Color(0xFF2B64F6)
    ProviderId.NOVA -> Color(0xFF00B4A6)
    ProviderId.PRIMA -> Color(0xFFE03E78)
}

fun providerShortName(id: ProviderId): String = when (id) {
    ProviderId.CT -> "ČT"
    ProviderId.NOVA -> "NOVA"
    ProviderId.PRIMA -> "PRIMA"
}

/** Prémiová dlaždice kanálu s právě běžícím pořadem, časem a indikátorem průběhu. */
@Composable
fun ChannelCard(
    channel: LiveChannel,
    subtitle: String,
    favorite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    programInfo: ChannelProgramInfo? = null,
) {
    val accent = providerColor(channel.provider)
    val currentTitle = programInfo?.currentTitle ?: subtitle
    val progress = programInfo?.progress ?: 0f

    FocusCard(onClick = onClick, onLongClick = onLongClick, modifier = modifier.height(134.dp)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(
                            accent.copy(alpha = 0.34f),
                            VistioColors.Card,
                            VistioColors.BackgroundElevated,
                        ),
                    ),
                ),
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0x33FF3B5C))
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(VistioColors.Live),
                            )
                            Text(
                                "ŽIVĚ",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = VistioColors.Text,
                            )
                        }
                        Text(
                            providerShortName(channel.provider),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = VistioColors.TextMuted,
                        )
                    }
                    if (favorite) {
                        Text("★", fontSize = 14.sp, color = VistioColors.Gold)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        channel.name,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = VistioColors.Text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        currentTitle,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = VistioColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val meta = programInfo?.nextTitle?.let { "Další: $it" } ?: programInfo?.timeRange
                    if (!meta.isNullOrEmpty()) {
                        Text(
                            meta,
                            fontSize = 10.sp,
                            color = VistioColors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else {
                        Spacer(Modifier.height(2.dp))
                    }
                }
            }

            if (progress > 0f) {
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color(0x24FFFFFF)),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(progress.coerceIn(0.04f, 1f))
                            .fillMaxHeight()
                            .background(VistioColors.Accent),
                    )
                }
            }
        }
    }
}
