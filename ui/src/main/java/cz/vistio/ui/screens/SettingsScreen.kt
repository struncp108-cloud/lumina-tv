package cz.vistio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import cz.vistio.domain.ProviderInfo
import cz.vistio.ui.R
import cz.vistio.ui.components.Chip
import cz.vistio.ui.components.FocusCard
import cz.vistio.ui.components.FocusMemory
import cz.vistio.ui.components.ScreenHeader
import cz.vistio.ui.components.rememberFocusMemory
import cz.vistio.ui.theme.VistioColors
import cz.vistio.ui.theme.VistioDimens

data class DeviceInfo(
    val appVersion: String,
    val model: String,
    val androidVersion: String,
    val totalRamMb: Long,
    val freeRamMb: Long,
    val screen: String,
    val connected: Boolean,
)

@Composable
fun SettingsScreen(
    providers: List<ProviderInfo>,
    device: DeviceInfo,
    autoFocus: Boolean,
    cookieMode: String,
    onCookieMode: (String) -> Unit,
    onClearData: () -> Unit,
) {
    val focus = rememberFocusMemory(defaultKey = "app", autoFocus = autoFocus)
    val connection = stringResource(if (device.connected) R.string.connected else R.string.disconnected)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = VistioDimens.ScreenHorizontal,
            vertical = VistioDimens.ScreenVertical,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ScreenHeader(stringResource(R.string.menu_settings), stringResource(R.string.settings_description)) }
        item {
            Block(focus, "app", stringResource(R.string.about_title)) {
                Line(stringResource(R.string.about_version), device.appVersion)
                Line(stringResource(R.string.about_about), stringResource(R.string.about_text))
            }
        }
        item {
            Block(focus, "providers", stringResource(R.string.row_providers)) {
                providers.forEach { Line(it.displayName, stringResource(R.string.status_partial)) }
            }
        }
        item {
            Block(focus, "device", stringResource(R.string.diagnostics_title)) {
                Line(stringResource(R.string.diag_model), device.model)
                Line(stringResource(R.string.diag_android), device.androidVersion)
                Line(stringResource(R.string.diag_ram), stringResource(R.string.diag_ram_value, device.totalRamMb, device.freeRamMb))
                Line(stringResource(R.string.diag_screen), device.screen)
                Line(stringResource(R.string.diag_connection), connection)
            }
        }
        item {
            Block(focus, "data", stringResource(R.string.data_title)) {
                Line(stringResource(R.string.data_stored), stringResource(R.string.data_logins))
            }
        }
        item {
            Text(stringResource(R.string.cookies_title), fontSize = 16.sp, color = VistioColors.Accent)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(
                    "reject" to R.string.cookies_reject,
                    "accept" to R.string.cookies_accept,
                    "ask" to R.string.cookies_ask,
                ).forEach { (mode, label) ->
                    Chip(
                        stringResource(label),
                        onClick = { onCookieMode(mode) },
                        modifier = focus.modifier("cookies:$mode"),
                        selected = cookieMode == mode,
                    )
                }
            }
        }
        item {
            FocusCard(onClick = onClearData, modifier = focus.modifier("clear")) {
                Text(
                    stringResource(R.string.data_clear),
                    fontSize = 16.sp,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                )
            }
        }
    }
}

/** Blok jde vybrat ovladačem, aby se dal seznam posouvat. Není to tlačítko. */
@Composable
private fun Block(focus: FocusMemory, key: String, title: String, content: @Composable () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(VistioDimens.CardCorner)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(focus.modifier(key))
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .background(VistioColors.Card, shape)
            .border(2.dp, if (focused) VistioColors.Accent else Color.Transparent, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(title, fontSize = 18.sp, color = VistioColors.Accent)
        content()
    }
}

@Composable
private fun Line(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(label, fontSize = 14.sp, color = VistioColors.TextMuted, modifier = Modifier.weight(1f))
        Text(value, fontSize = 14.sp, modifier = Modifier.weight(2f))
    }
}
