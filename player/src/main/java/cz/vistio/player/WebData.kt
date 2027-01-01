package cz.vistio.player

import android.webkit.CookieManager
import android.webkit.WebStorage

/** Odhlásí uživatele z webů stanic a smaže jejich uložená data. */
fun clearWebData() {
    CookieManager.getInstance().removeAllCookies(null)
    CookieManager.getInstance().flush()
    WebStorage.getInstance().deleteAllData()
}
