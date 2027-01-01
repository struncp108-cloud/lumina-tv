package cz.vistio.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import cz.vistio.ui.LocalTouchUi
import cz.vistio.ui.theme.VistioColors
import cz.vistio.ui.theme.VistioDimens

/** Jednotný ovladatelný prvek se zřetelným focusem. Podržení OK = [onLongClick]. */
@Composable
fun FocusCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = VistioColors.Card,
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(VistioDimens.CardCorner)
    if (LocalTouchUi.current) {
        Box(
            modifier = modifier
                .clip(shape)
                .background(containerColor)
                .border(1.dp, VistioColors.BorderSubtle, shape)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick),
            content = content,
        )
        return
    }
    Surface(
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier,
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = containerColor,
            contentColor = VistioColors.Text,
            focusedContainerColor = VistioColors.CardFocused,
            focusedContentColor = VistioColors.Text,
            pressedContainerColor = VistioColors.CardFocused,
            pressedContentColor = VistioColors.Text,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.06f),
        border = ClickableSurfaceDefaults.border(
            border = Border(border = BorderStroke(1.dp, VistioColors.BorderSubtle), shape = shape),
            focusedBorder = Border(border = BorderStroke(2.5.dp, VistioColors.Accent), shape = shape),
        ),
        content = content,
    )
}
