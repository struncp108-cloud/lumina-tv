package cz.vistio.app

import android.app.Application
import cz.vistio.data.ContentRepository
import cz.vistio.data.CtGuide
import cz.vistio.data.NovaGuide
import cz.vistio.providers.allProviders
import cz.vistio.storage.UserStore
import java.net.HttpURLConnection
import java.net.URL

/** Ručně skládané závislosti. */
class AppContainer(application: Application) {
    val repository = ContentRepository(allProviders())
    val store = UserStore(application)
    val guide = CtGuide(::download)
    val novaGuide = NovaGuide(::download)

    private fun download(url: String): ByteArray {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 8_000
        connection.readTimeout = 8_000
        return try {
            connection.inputStream.use { it.readBytes() }
        } finally {
            connection.disconnect()
        }
    }
}

class VistioApplication : Application() {
    val container by lazy { AppContainer(this) }
}
