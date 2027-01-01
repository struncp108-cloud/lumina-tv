package cz.vistio.app

import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Looper
import android.webkit.WebSettings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import cz.vistio.ui.LocalTouchUi
import cz.vistio.ui.theme.VistioTheme

class MainActivity : ComponentActivity() {
    /** Roste po každém návratu do aplikace, aby se obnovila historie a oblíbené. */
    private var resumes by mutableIntStateOf(0)

    override fun onResume() {
        super.onResume()
        resumes++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // Jádro prohlížeče se připraví v klidné chvíli, první kanál se pak otevře dřív.
        Looper.myQueue().addIdleHandler {
            runCatching { WebSettings.getDefaultUserAgent(applicationContext) }
            false
        }
        val container = (application as VistioApplication).container
        val touchUi = !packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
        setContent {
            CompositionLocalProvider(LocalTouchUi provides touchUi) {
                VistioTheme {
                    VistioApp(container, resumes)
                }
            }
        }
    }
}
