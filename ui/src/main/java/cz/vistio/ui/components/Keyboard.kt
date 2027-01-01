package cz.vistio.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import cz.vistio.ui.R

private val rows = listOf("abcdefg", "hijklmn", "opqrstu", "vwxyz_.", "0123456", "789-@")

/** Vlastní klávesnice na obrazovce, pohodlná pro dálkový ovladač. */
@Composable
fun Keyboard(value: String, onValue: (String) -> Unit, focus: FocusMemory, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { letter ->
                    Key(letter.toString(), Modifier.weight(1f).then(focus.modifier("key:$letter"))) { onValue(value + letter) }
                }
                repeat(7 - row.length) { androidx.compose.foundation.layout.Spacer(Modifier.weight(1f)) }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Key(stringResource(R.string.key_space), Modifier.weight(1f)) { onValue("$value ") }
            Key(stringResource(R.string.key_delete), Modifier.weight(1f)) { onValue(value.dropLast(1)) }
            Key(stringResource(R.string.key_clear), Modifier.weight(1f)) { onValue("") }
        }
    }
}

@Composable
private fun Key(label: String, modifier: Modifier, onClick: () -> Unit) {
    FocusCard(onClick = onClick, modifier = modifier.height(36.dp)) {
        Text(label, fontSize = 15.sp, maxLines = 1, modifier = Modifier.align(Alignment.Center).padding(2.dp))
    }
}
