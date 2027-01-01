package cz.vistio.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged

/**
 * Pamatuje si, který prvek obrazovky měl naposledy focus,
 * a po návratu na obrazovku ho obnoví.
 */
@Stable
class FocusMemory(initialKey: String, private val onChange: (String) -> Unit) {
    var lastKey: String = initialKey
        private set
    private val requesters = mutableMapOf<String, FocusRequester>()

    fun modifier(key: String): Modifier {
        val requester = requesters.getOrPut(key) { FocusRequester() }
        return Modifier
            .focusRequester(requester)
            .onFocusChanged {
                if (it.isFocused) {
                    lastKey = key
                    onChange(key)
                }
            }
    }

    fun restore() {
        runCatching { requesters[lastKey]?.requestFocus() }
    }
}

/**
 * @param defaultKey prvek, který dostane focus při prvním zobrazení
 * @param autoFocus false, pokud má focus zůstat v postranním menu
 */
@Composable
fun rememberFocusMemory(defaultKey: String, autoFocus: Boolean = true): FocusMemory {
    var saved by rememberSaveable { mutableStateOf(defaultKey) }
    val memory = androidx.compose.runtime.remember { FocusMemory(saved) { saved = it } }
    LaunchedEffect(memory) {
        if (autoFocus) {
            // Počká, až budou prvky umístěné na obrazovce.
            withFrameNanos { }
            withFrameNanos { }
            memory.restore()
        }
    }
    return memory
}
