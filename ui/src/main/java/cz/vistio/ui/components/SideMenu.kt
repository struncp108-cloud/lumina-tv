package cz.vistio.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import cz.vistio.ui.R
import cz.vistio.ui.Section
import cz.vistio.ui.theme.VistioColors
import cz.vistio.ui.theme.VistioDimens

private data class MenuEntry(val section: Section, @StringRes val label: Int, @DrawableRes val icon: Int)

private val entries = listOf(
    MenuEntry(Section.HOME, R.string.menu_home, R.drawable.ic_home),
    MenuEntry(Section.SEARCH, R.string.menu_search, R.drawable.ic_search),
    MenuEntry(Section.GUIDE, R.string.menu_guide, R.drawable.ic_guide),
    MenuEntry(Section.SHOWS, R.string.menu_shows, R.drawable.ic_shows),
    MenuEntry(Section.CATEGORIES, R.string.menu_categories, R.drawable.ic_categories),
    MenuEntry(Section.FAVORITES, R.string.menu_favorites, R.drawable.ic_star),
    MenuEntry(Section.HISTORY, R.string.menu_history, R.drawable.ic_history),
    MenuEntry(Section.SETTINGS, R.string.menu_settings, R.drawable.ic_settings),
)

/** Levé menu: sbalené ukazuje ikony, s focusem se rozbalí a ukáže značku Lumina TV. */
@Composable
fun SideMenu(
    selected: Section,
    selectedRequester: FocusRequester,
    onFocusChange: (Boolean) -> Unit,
    onSelect: (Section) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val width by animateDpAsState(if (expanded) 232.dp else 76.dp, tween(150), label = "menuWidth")

    Column(
        modifier = modifier
            .width(width)
            .fillMaxHeight()
            .background(VistioColors.BackgroundElevated.copy(alpha = 0.85f))
            .onFocusChanged {
                expanded = it.hasFocus
                onFocusChange(it.hasFocus)
            }
            .focusRestorer(selectedRequester)
            .focusGroup()
            .padding(horizontal = 12.dp, vertical = VistioDimens.ScreenVertical),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_vistio_mark),
                contentDescription = stringResource(R.string.app_title),
                tint = Color.Unspecified,
                modifier = Modifier.size(38.dp),
            )
            if (expanded) {
                Text(
                    stringResource(R.string.app_title),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = VistioColors.Text,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        entries.forEach { entry ->
            val isSelected = entry.section == selected
            FocusCard(
                onClick = { onSelect(entry.section) },
                containerColor = if (isSelected) VistioColors.AccentMuted else Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isSelected) Modifier.focusRequester(selectedRequester) else Modifier),
            ) {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(entry.icon),
                        contentDescription = stringResource(entry.label),
                        tint = if (isSelected) VistioColors.Accent else VistioColors.TextMuted,
                        modifier = Modifier.size(22.dp),
                    )
                    if (expanded) {
                        Spacer(Modifier.width(12.dp))
                        Text(
                            stringResource(entry.label),
                            fontSize = 15.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) VistioColors.Text else VistioColors.TextSecondary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

/** Spodní lišta pro telefon. */
@Composable
fun BottomBar(selected: Section, onSelect: (Section) -> Unit) {
    Column(Modifier.fillMaxWidth().background(VistioColors.Surface)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(VistioColors.BorderSubtle))
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            entries.forEach { entry ->
                val isSelected = entry.section == selected
                val color = if (isSelected) VistioColors.Accent else VistioColors.TextMuted
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelect(entry.section) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        painter = painterResource(entry.icon),
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        stringResource(entry.label),
                        fontSize = 9.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = color,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}
