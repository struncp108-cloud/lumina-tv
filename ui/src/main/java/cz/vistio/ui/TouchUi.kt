package cz.vistio.ui

import androidx.compose.runtime.staticCompositionLocalOf

/** true = telefon nebo tablet (dotyk), false = televize (dálkový ovladač). */
val LocalTouchUi = staticCompositionLocalOf { false }
