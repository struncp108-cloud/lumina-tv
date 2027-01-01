package cz.vistio.domain

import java.net.URI

/** Povolí jen zabezpečené adresy na uvedených doménách a jejich subdoménách. */
fun isAllowedPage(url: String, allowedDomains: List<String>): Boolean {
    val uri = runCatching { URI(url.substringBefore('?').substringBefore('#')) }.getOrNull() ?: return false
    val host = uri.host?.lowercase() ?: return false
    return uri.scheme == "https" && allowedDomains.any { host == it || host.endsWith(".$it") }
}
