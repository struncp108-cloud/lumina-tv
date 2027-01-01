package cz.vistio.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.tv.material3.Text
import cz.vistio.ui.theme.VistioColors

@Composable
fun ScreenHeader(title: String, description: String) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = title, fontSize = 32.sp, fontWeight = FontWeight.Bold, color = VistioColors.Text)
        Text(
            text = description,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            color = VistioColors.TextMuted,
            modifier = Modifier.widthIn(max = 640.dp),
        )
    }
}
