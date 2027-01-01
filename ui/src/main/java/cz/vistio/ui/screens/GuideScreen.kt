package cz.vistio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import cz.vistio.domain.LiveChannel
import cz.vistio.domain.Programme
import cz.vistio.domain.onAirIndex
import cz.vistio.ui.R
import cz.vistio.ui.components.Chip
import cz.vistio.ui.components.FocusCard
import cz.vistio.ui.components.FocusMemory
import cz.vistio.ui.components.Keyboard
import cz.vistio.ui.components.ScreenHeader
import cz.vistio.ui.components.rememberFocusMemory
import cz.vistio.ui.theme.VistioColors
import cz.vistio.ui.theme.VistioDimens
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class GuideActions(
    val user: String,
    val saveUser: (String) -> Unit,
    /** Vrátí program, nebo null, když se ho nepodařilo stáhnout. */
    val load: suspend (LiveChannel, LocalDate) -> List<Programme>?,
    val openWebGuide: (LiveChannel) -> Unit,
)

private val clock = DateTimeFormatter.ofPattern("H:mm")

@Composable
fun GuideScreen(data: Channels, guide: GuideActions, autoFocus: Boolean) {
    val withGuide = data.all.filter { it.guideCode != null }
    var selectedId by rememberSaveable { mutableStateOf(withGuide.firstOrNull()?.id.orEmpty()) }
    var dayOffset by rememberSaveable { mutableStateOf(0) }
    var editing by rememberSaveable { mutableStateOf(false) }
    val focus = rememberFocusMemory(defaultKey = "channel:$selectedId", autoFocus = autoFocus)
    val channel = withGuide.firstOrNull { it.id == selectedId } ?: return

    if (editing) {
        GuideSetup(guide, data, focus, onSelect = {
            selectedId = it
            editing = false
        }) {
            editing = false
        }
        return
    }

    val date = LocalDate.now().plusDays(dayOffset.toLong())
    // Prázdný pár = načítá se.
    val result by produceState<Pair<Boolean, List<Programme>?>>(false to null, selectedId, date, guide.user) {
        value = false to null
        value = true to guide.load(channel, date)
    }

    Column(Modifier.fillMaxSize().padding(vertical = VistioDimens.ScreenVertical)) {
        Box(Modifier.padding(horizontal = VistioDimens.ScreenHorizontal, vertical = 4.dp)) {
            ScreenHeader(stringResource(R.string.menu_guide), channel.name)
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = VistioDimens.ScreenHorizontal, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(withGuide, key = { it.id }) {
                Chip(
                    it.name,
                    onClick = { selectedId = it.id },
                    selected = it.id == selectedId,
                    modifier = focus.modifier("channel:${it.id}"),
                )
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = VistioDimens.ScreenHorizontal, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Chip(
                    stringResource(R.string.guide_today),
                    onClick = { dayOffset = 0 },
                    selected = dayOffset == 0,
                    modifier = focus.modifier("today"),
                )
            }
            item {
                Chip(
                    stringResource(R.string.guide_tomorrow),
                    onClick = { dayOffset = 1 },
                    selected = dayOffset == 1,
                    modifier = focus.modifier("tomorrow"),
                )
            }
            item {
                Chip(
                    stringResource(R.string.guide_ct_settings),
                    onClick = { editing = true },
                    modifier = focus.modifier("user"),
                )
            }
            item { WebGuideChips(guide, data, focus) }
        }
        val (done, programmes) = result
        when {
            !done -> Message(stringResource(R.string.guide_loading))
            programmes.isNullOrEmpty() -> Message(stringResource(R.string.guide_error))
            else -> ProgrammeList(programmes, channel, data, focus, isToday = dayOffset == 0)
        }
    }
}

@Composable
private fun ProgrammeList(
    programmes: List<Programme>,
    channel: LiveChannel,
    data: Channels,
    focus: FocusMemory,
    isToday: Boolean,
) {
    val now = LocalDateTime.now()
    val live = if (isToday) onAirIndex(programmes, now) else -1
    val state = rememberLazyListState()
    LaunchedEffect(programmes, isToday) { state.scrollToItem(maxOf(live, 0)) }
    LazyColumn(
        state = state,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = VistioDimens.ScreenHorizontal, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        itemsIndexed(programmes) { index, show ->
            val onAir = index == live && show.start.toLocalDate() >= LocalDate.now().minusDays(1)
            val nextStart = programmes.getOrNull(index + 1)?.start ?: show.start.plusHours(2)
            val timeRange = "${show.start.format(clock)} – ${nextStart.format(clock)}"
            val progress = if (onAir) {
                val totalMin = Duration.between(show.start, nextStart).toMinutes().coerceAtLeast(1)
                val elapsedMin = Duration.between(show.start, now).toMinutes().coerceAtLeast(0)
                (elapsedMin.toFloat() / totalMin.toFloat()).coerceIn(0.05f, 1f)
            } else {
                0f
            }

            FocusCard(
                onClick = { data.open(channel, data.all) },
                containerColor = if (onAir) VistioColors.CardFocused else VistioColors.Card,
                modifier = Modifier.fillMaxWidth().then(focus.modifier("show:$index")),
            ) {
                Column(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.width(98.dp)) {
                            Text(
                                show.start.format(clock),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (onAir) VistioColors.Accent else VistioColors.Text,
                            )
                            Text(
                                timeRange,
                                fontSize = 11.sp,
                                color = VistioColors.TextMuted,
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (onAir) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(Color(0x33FF3B5C))
                                            .padding(horizontal = 8.dp, vertical = 2.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(Modifier.size(5.dp).clip(CircleShape).background(VistioColors.Live))
                                        Text(
                                            "PRÁVĚ BĚŽÍ",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = VistioColors.Text,
                                        )
                                    }
                                }
                                Text(
                                    show.title,
                                    fontSize = 16.sp,
                                    fontWeight = if (onAir) FontWeight.Bold else FontWeight.Medium,
                                    color = VistioColors.Text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (show.detail.isNotEmpty()) {
                                Text(
                                    show.detail,
                                    fontSize = 12.sp,
                                    color = VistioColors.TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (onAir) {
                            Text(
                                "▶ Živě",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = VistioColors.Accent,
                            )
                        }
                    }
                    if (progress > 0f) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(Color(0x22FFFFFF)),
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth(progress)
                                    .fillMaxHeight()
                                    .background(VistioColors.Accent),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Programy stanic na jejich oficiálních webech. */
@Composable
private fun WebGuideChips(guide: GuideActions, data: Channels, focus: FocusMemory) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf("nova-nova" to R.string.guide_web_nova, "prima-prima" to R.string.guide_web_prima).forEach { (id, label) ->
            data.all.firstOrNull { it.id == id }?.let { channel ->
                Chip(stringResource(label), onClick = { guide.openWebGuide(channel) }, modifier = focus.modifier("web:$id"))
            }
        }
    }
}

@Composable
private fun GuideSetup(
    guide: GuideActions,
    data: Channels,
    focus: FocusMemory,
    onSelect: (String) -> Unit,
    onDone: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(guide.user) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = VistioDimens.ScreenHorizontal, vertical = VistioDimens.ScreenVertical),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ScreenHeader(stringResource(R.string.menu_guide), stringResource(R.string.guide_setup)) }
        item { WebGuideChips(guide, data, focus) }
        data.all.firstOrNull { it.id == "nova-nova" }?.let { nova ->
            item {
                Chip(stringResource(R.string.guide_show_nova), onClick = { onSelect(nova.id) },
                    modifier = focus.modifier("nova-guide"))
            }
        }
        item { Text(stringResource(R.string.guide_user, name), fontSize = 18.sp) }
        item { Keyboard(name, { name = it.trim() }, focus, Modifier.width(420.dp)) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Chip(
                    stringResource(R.string.guide_save),
                    onClick = {
                        guide.saveUser(name)
                        onDone()
                    },
                    selected = true,
                    modifier = focus.modifier("save"),
                )
                Chip(
                    stringResource(R.string.back_home),
                    onClick = onDone,
                    modifier = focus.modifier("cancel"),
                )
            }
        }
    }
}

@Composable
private fun Message(text: String) {
    Text(text, color = VistioColors.TextMuted, modifier = Modifier.padding(horizontal = VistioDimens.ScreenHorizontal, vertical = 16.dp))
}
