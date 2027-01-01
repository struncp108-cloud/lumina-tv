package cz.vistio.app

import android.app.Activity
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import cz.vistio.data.FallbackGuide
import cz.vistio.domain.LiveChannel
import cz.vistio.domain.OnAir
import cz.vistio.domain.Programme
import cz.vistio.domain.ProviderId
import cz.vistio.domain.Schedule
import cz.vistio.domain.onAirIndex
import cz.vistio.player.WebPlayerActivity
import cz.vistio.player.clearWebData
import cz.vistio.ui.LocalTouchUi
import cz.vistio.ui.R
import cz.vistio.ui.Section
import cz.vistio.ui.components.BottomBar
import cz.vistio.ui.components.SideMenu
import cz.vistio.ui.screens.CategoriesScreen
import cz.vistio.ui.screens.ChannelProgramInfo
import cz.vistio.ui.screens.Channels
import cz.vistio.ui.screens.FavoritesScreen
import cz.vistio.ui.screens.GuideActions
import cz.vistio.ui.screens.GuideScreen
import cz.vistio.ui.screens.HistoryScreen
import cz.vistio.ui.screens.HomeScreen
import cz.vistio.ui.screens.SearchScreen
import cz.vistio.ui.screens.SettingsScreen
import cz.vistio.ui.screens.ShowsScreen
import cz.vistio.ui.theme.VistioColors
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun VistioApp(container: AppContainer, resumes: Int) {
    val context = LocalContext.current
    val repository = container.repository
    val store = container.store
    var section by rememberSaveable { mutableStateOf(Section.HOME) }
    var changes by remember { mutableIntStateOf(0) }
    var menuFocused by remember { mutableStateOf(false) }
    var onAir by remember { mutableStateOf(emptyMap<String, OnAir>()) }
    var programInfo by remember { mutableStateOf(emptyMap<String, ChannelProgramInfo>()) }
    var lastBack by remember { mutableLongStateOf(0L) }
    val menuRequester = remember { FocusRequester() }
    val screenStates = rememberSaveableStateHolder()
    val touchUi = LocalTouchUi.current

    val favorites = remember(resumes, changes) { store.favorites() }
    val history = remember(resumes, changes) { store.history() }
    val guideUser = remember(changes) { store.guideUser }

    val programme: suspend (LiveChannel, LocalDate) -> List<Programme>? = { channel, date ->
        val code = channel.guideCode
        val live = when {
            code == null -> null
            code.startsWith("nova:") -> if (date != LocalDate.now()) {
                null
            } else {
                withContext(Dispatchers.IO) {
                    runCatching { container.novaGuide.load(channel.pageUrl, LocalDateTime.now()) }.getOrNull()
                }
            }
            code.startsWith("prima:") -> null
            guideUser.isNotEmpty() -> withContext(Dispatchers.IO) {
                runCatching { container.guide.load(guideUser, code, date) }.getOrNull()
            }
            else -> null
        }
        if (!live.isNullOrEmpty()) live else FallbackGuide.load(channel.id, date)
    }

    LaunchedEffect(guideUser, resumes) {
        val timeFormatter = DateTimeFormatter.ofPattern("H:mm")
        while (true) {
            // Kanály se načítají současně, ať je program vidět co nejdřív.
            coroutineScope {
                repository.channels.forEach { channel ->
                    launch {
                        val nowTime = LocalDateTime.now()
                        val list = programme(channel, LocalDate.now()) ?: return@launch
                        val from = maxOf(onAirIndex(list, nowTime), 0)
                        val shows = list.drop(from).take(30).mapIndexed { i, show ->
                            val end = list.getOrNull(from + i + 1)?.start ?: show.start.plusHours(2)
                            OnAir(show.title, show.start.millis(), end.millis())
                        }
                        Schedule.shows = Schedule.shows + (channel.id to shows)
                        val nowMs = System.currentTimeMillis()
                        Schedule.now(channel.id, nowMs)?.let { current ->
                            onAir = onAir + (channel.id to current)
                            val next = shows.getOrNull(1)?.title
                            val totalMs = (current.end - current.start).coerceAtLeast(1L)
                            val progress = ((nowMs - current.start).toFloat() / totalMs).coerceIn(0.05f, 1f)
                            val currentShow = list.getOrNull(from)
                            val endTime = list.getOrNull(from + 1)?.start ?: currentShow?.start?.plusHours(2)
                            val timeRange = if (currentShow != null && endTime != null) {
                                "${currentShow.start.format(timeFormatter)} – ${endTime.format(timeFormatter)}"
                            } else {
                                null
                            }
                            programInfo = programInfo + (
                                channel.id to ChannelProgramInfo(
                                    currentTitle = current.title,
                                    nextTitle = next,
                                    timeRange = timeRange,
                                    progress = progress,
                                    detail = currentShow?.detail.orEmpty(),
                                )
                            )
                        }
                    }
                }
            }
            delay(60_000)
        }
    }

    val data = Channels(
        all = repository.channels,
        favorites = favorites,
        history = history,
        nowPlaying = onAir.mapValues { it.value.title },
        programInfo = programInfo,
        open = { channel, _ ->
            // Přehrávač dostane všechny kanály, aby byly všechny v liště.
            val all = repository.channels
            context.startActivity(
                WebPlayerActivity.channels(
                    context = context,
                    channels = all,
                    index = maxOf(all.indexOf(channel), 0),
                    allowedDomains = { repository.allowedDomains(it.provider) },
                    links = { repository.links(it.provider) },
                ),
            )
        },
        toggleFavorite = {
            val added = store.toggleFavorite(it.id)
            val message = if (added) R.string.favorite_added else R.string.favorite_removed
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            changes++
        },
    )
    val goHome = { section = Section.HOME }

    // Zpět: na domovskou obrazovku → otevřít menu → z menu ukončit aplikaci.
    BackHandler(enabled = section != Section.HOME) { section = Section.HOME }
    BackHandler(enabled = !touchUi && section == Section.HOME && !menuFocused) {
        runCatching { menuRequester.requestFocus() }
    }
    // Ukončení až druhým stisknutím Zpět.
    BackHandler(enabled = section == Section.HOME && (touchUi || menuFocused)) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastBack < 2_000) {
            (context as? Activity)?.finish()
        } else {
            lastBack = now
            Toast.makeText(context, R.string.press_back_again, Toast.LENGTH_SHORT).show()
        }
    }

    val screen: @Composable () -> Unit = {
        // Po výběru v menu focus zůstává v menu, jinak přejde do obsahu.
        val autoFocus = !touchUi && !menuFocused
        screenStates.SaveableStateProvider(section.name) {
            when (section) {
                Section.HOME -> HomeScreen(data, autoFocus)
                Section.SEARCH -> SearchScreen(data, autoFocus)
                Section.GUIDE -> GuideScreen(
                    data = data,
                    guide = GuideActions(
                        user = guideUser,
                        saveUser = {
                            store.guideUser = it
                            changes++
                        },
                        load = programme,
                        openWebGuide = { channel ->
                            repository.programmeUrl(channel.provider)?.let { url ->
                                context.startActivity(
                                    WebPlayerActivity.page(context, url, repository.allowedDomains(channel.provider)),
                                )
                            }
                        },
                    ),
                    autoFocus = autoFocus,
                )
                Section.SHOWS -> ShowsScreen(
                    providers = repository.providerInfos().map { it.id to repository.links(it.id) },
                    autoFocus = autoFocus,
                    open = { provider, link ->
                        context.startActivity(
                            WebPlayerActivity.page(
                                context,
                                link.url,
                                repository.allowedDomains(provider),
                                repository.links(provider),
                            ),
                        )
                    },
                )
                Section.CATEGORIES -> CategoriesScreen(data, autoFocus)
                Section.FAVORITES -> FavoritesScreen(data, autoFocus, goHome)
                Section.HISTORY -> HistoryScreen(
                    data = data,
                    autoFocus = autoFocus,
                    onClear = {
                        store.clearHistory()
                        changes++
                    },
                    onHome = goHome,
                )
                Section.SETTINGS -> {
                    val device = remember { readDeviceInfo(context) }
                    val cookieMode = remember(changes) { store.cookieMode }
                    SettingsScreen(
                        providers = repository.providerInfos(),
                        device = device,
                        autoFocus = autoFocus,
                        cookieMode = cookieMode,
                        onCookieMode = {
                            store.cookieMode = it
                            changes++
                        },
                    ) {
                        clearWebData()
                        Toast.makeText(context, R.string.data_cleared, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    val background = Modifier.fillMaxSize()
        .background(Brush.verticalGradient(listOf(Color(0xFF0C1324), VistioColors.Background)))
    if (touchUi) {
        Column(background.safeDrawingPadding()) {
            Box(Modifier.weight(1f)) { screen() }
            BottomBar(selected = section, onSelect = { section = it })
        }
    } else {
        Row(background) {
            SideMenu(
                selected = section,
                selectedRequester = menuRequester,
                onFocusChange = { menuFocused = it },
                onSelect = { section = it },
            )
            Box(Modifier.weight(1f)) { screen() }
        }
    }
}

private fun LocalDateTime.millis(): Long = atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
