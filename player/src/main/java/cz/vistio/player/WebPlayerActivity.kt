package cz.vistio.player

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.view.Gravity
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import cz.vistio.domain.LiveChannel
import cz.vistio.domain.ProviderLink
import cz.vistio.domain.Schedule
import cz.vistio.domain.isAllowedPage
import cz.vistio.storage.UserStore

/**
 * Otevře oficiální stránku stanice a její vlastní přehrávač roztáhne přes obrazovku
 * (obdoba tlačítka „celá obrazovka“). Stream se nevytahuje; přihlášení, reklamy
 * v přehrávači i DRM obstarává stránka.
 */
class WebPlayerActivity : ComponentActivity() {
    private lateinit var root: FrameLayout
    private var webView: WebView? = null
    private var cursor: CursorView? = null
    private var fullscreenView: View? = null
    private var fullscreenCallback: WebChromeClient.CustomViewCallback? = null
    private var allowed: List<String> = emptyList()
    private lateinit var store: UserStore
    private var ids: List<String> = emptyList()
    private var names: List<String> = emptyList()
    private var urls: List<String> = emptyList()
    private var domains: List<String> = emptyList()
    private var index = 0

    /** Chce uživatel jen přehrávač? */
    private var wantPlayer = false
    /** Vyplňuje právě přehrávač obrazovku? */
    private var playerShown = false
    private var usePointer = false
    /** Uživatel chce přehrávač i přes rozpoznané okno na stránce. */
    private var forcePlayer = false
    private var okDown = false
    private var okLong = false
    private var backLong = false
    private var lastOk = 0L
    /** Umí WebView vložit frame.js i do přehrávače z jiné domény? */
    private var frameControl = false
    private var strip: ChannelStrip? = null
    private var hint: Toast? = null
    private var errorDialog: AlertDialog? = null
    private var crashes = 0
    /** Přehrávač se zapnul sám, protože je otevřená stránka s videem. */
    private var videoPage = false
    /** Z kanálu se odešlo na jinou stránku; po návratu se přehrávač zase zapne. */
    private var leftChannel = false
    private var links: List<String> = emptyList()
    private var menu: AlertDialog? = null
    private var loading: LoadingView? = null
    private var loadingSince = 0L
    private var stateSince = 0L
    private var lastState = ""
    /** Dokud se nezobrazí nová stránka, stav té staré se ignoruje. */
    private var awaitingPage = false
    private var slowPoll = false
    private val script by lazy { assets.open("vistio.js").bufferedReader().use { it.readText() } }
    private val poll = object : Runnable {
        override fun run() {
            tick()
            slowPoll = loading?.visibility != View.VISIBLE
            webView?.postDelayed(this, if (slowPoll) POLL_MS else FAST_POLL_MS)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = UserStore(this)
        ids = list(EXTRA_IDS)
        names = list(EXTRA_NAMES)
        urls = list(EXTRA_URLS)
        domains = list(EXTRA_DOMAINS)
        links = list(EXTRA_LINKS)
        crashes = savedInstanceState?.getInt(STATE_CRASHES) ?: 0
        index = (savedInstanceState?.getInt(STATE_INDEX) ?: intent.getIntExtra(EXTRA_INDEX, 0))
            .coerceIn(0, maxOf(urls.size - 1, 0))
        wantPlayer = ids.isNotEmpty()
        val url = urls.getOrNull(index).orEmpty()
        allowed = allowedFor(index)
        if (!isAllowedPage(url, allowed)) {
            finish()
            return
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val web = runCatching { WebView(this) }.getOrNull()
        if (web == null) {
            Toast.makeText(this, R.string.web_unavailable, Toast.LENGTH_LONG).show()
            finish()
            return
        }
        webView = web
        root = FrameLayout(this)
        root.setBackgroundColor(Color.BLACK)
        root.addView(web, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        if (wantPlayer) {
            loading = LoadingView(this).also {
                it.elevation = 50f
                root.addView(it, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            }
        }
        strip = ChannelStrip(this, ::pick).also {
            it.elevation = 60f
            root.addView(it, FrameLayout.LayoutParams(MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM))
        }
        val tv = packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
        if (tv) {
            cursor = CursorView(this).also {
                it.elevation = 100f
                it.isFocusable = false
                it.visibility = View.GONE
                root.addView(it, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            }
            root.post {
                cursor?.apply {
                    cursorX = root.width / 2f
                    cursorY = root.height / 2f
                }
            }
        } else {
            // Telefon nemá dlouhé OK, nabídku otevírá tlačítko v rohu.
            val button = TextView(this).apply {
                text = "⋮"
                textSize = 24f
                setTextColor(Color.WHITE)
                setBackgroundColor(0x88000000.toInt())
                gravity = Gravity.CENTER
                elevation = 100f
                contentDescription = getString(R.string.menu_title)
                setOnClickListener { showMenu() }
            }
            val size = (44 * resources.displayMetrics.density).toInt()
            root.addView(button, FrameLayout.LayoutParams(size, size, Gravity.TOP or Gravity.END))
            if (wantPlayer) requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
        setContentView(root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            useWideViewPort = true
            loadWithOverviewMode = true
            javaScriptCanOpenWindowsAutomatically = false
            allowFileAccess = false
            allowContentAccess = false
            // Přehrávač stanice se smí spustit sám po otevření kanálu.
            mediaPlaybackRequiresUserGesture = false
        }
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true)
        web.setBackgroundColor(Color.BLACK)
        web.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, true)
        web.webViewClient = client
        web.webChromeClient = chrome
        frameControl = WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)
        if (frameControl) {
            val frameScript = assets.open("frame.js").bufferedReader().use { it.readText() }
            WebViewCompat.addDocumentStartJavaScript(web, frameScript, setOf("*"))
        }
        onBackPressedDispatcher.addCallback(this, back)
        systemBars(visible = false)
        open(index)
        // U kanálu je jen úvodní obrazovka, nápověda se ukazuje u stránek.
        if (tv && !wantPlayer) Toast.makeText(this, R.string.hint_page, Toast.LENGTH_LONG).show()
    }

    private fun list(key: String): List<String> = intent.getStringArrayExtra(key)?.toList().orEmpty()

    private fun allowedFor(position: Int): List<String> =
        domains.getOrNull(position).orEmpty().split(',').filter { it.isNotEmpty() }

    private fun open(position: Int) {
        index = position
        allowed = allowedFor(position)
        val url = urls[position]
        if (!isAllowedPage(url, allowed)) return
        playerShown = false
        forcePlayer = false
        videoPage = false
        leftChannel = false
        wantPlayer = ids.isNotEmpty()
        usePointer = false
        cursor?.visibility = View.GONE
        strip?.visibility = View.GONE
        ids.getOrNull(position)?.let(store::addHistory)
        if (wantPlayer) {
            awaitingPage = true
            showLoading(names.getOrNull(position).orEmpty())
        }
        webView?.loadUrl(url)
    }

    private fun showLoading(name: String, live: Boolean = true) {
        val id = if (live) ids.getOrNull(index).orEmpty() else ""
        val color = Color.parseColor(
            when {
                id.startsWith("ct-") -> "#2456D6"
                id.startsWith("nova-") -> "#0F8C8C"
                id.startsWith("prima-") -> "#B92A60"
                else -> "#12665E"
            },
        )
        loading?.show(name, live, Schedule.now(id, System.currentTimeMillis()), color)
        loadingSince = SystemClock.uptimeMillis()
        stateSince = loadingSince
        lastState = ""
        restartPoll()
    }

    /** Po zobrazení clony se zase ptáme často. */
    private fun restartPoll() {
        val web = webView ?: return
        if (!slowPoll) return
        slowPoll = false
        web.removeCallbacks(poll)
        web.postDelayed(poll, FAST_POLL_MS)
    }

    private fun hideLoading() {
        loading?.dismiss()
    }

    /** Clonu s názvem kanálu odkryjeme, jakmile se přehrává; sama zmizí vždy, bez mačkání OK. */
    private fun updateLoading(state: String) {
        val now = SystemClock.uptimeMillis()
        if (state != lastState) {
            lastState = state
            stateSince = now
        }
        if (loading?.visibility != View.VISIBLE) return
        val steady = now - stateSince
        val done = (state == "ready" && steady >= SETTLE_MS) ||
            (state == "user" && steady > USER_GRACE_MS) ||
            // Přehrávač je roztažený, jen se nedá poznat, že už hraje.
            (state == "player" && steady > PLAYER_GRACE_MS) ||
            now - loadingSince > LOADING_LIMIT_MS
        if (done) hideLoading()
    }

    private fun switchChannel(step: Int) {
        if (ids.size < 2) return
        leaveFullscreen()
        open(Math.floorMod(index + step, urls.size))
    }

    /** Pravidelně drží přehrávač přes celou obrazovku (stránky se mění za běhu). */
    private fun tick() {
        val web = webView ?: return
        if (awaitingPage) {
            updateLoading("")
            return
        }
        val call = "window.__vistio ? window.__vistio.tick($wantPlayer, $forcePlayer, '${store.cookieMode}') : 'none'"
        web.evaluateJavascript(call) { result ->
            val state = result.trim('"')
            // Skript se do stránky vkládá jen jednou.
            if (state == "none" || state == "null") {
                web.evaluateJavascript(script, null)
                return@evaluateJavascript
            }
            if (awaitingPage) return@evaluateJavascript
            playerShown = state == "player" || state == "ready" || state == "fitting"
            updateLoading(state)
        }
    }

    private fun pageArrived() {
        if (!awaitingPage) {
            // Návrat na kanál po přihlášení: znovu zakryjeme web, dokud se přehrávač neroztáhne.
            val here = Uri.parse(webView?.url.orEmpty()).path.orEmpty().trimEnd('/')
            val channel = Uri.parse(urls.getOrNull(index).orEmpty()).path.orEmpty().trimEnd('/')
            if (wantPlayer && !videoPage && !usePointer && ids.isNotEmpty() && here == channel &&
                !playerShown && loading?.visibility != View.VISIBLE
            ) {
                showLoading(names.getOrNull(index).orEmpty())
            }
        }
        awaitingPage = false
        webView?.evaluateJavascript(script, null)
        tick()
    }

    private fun pick(position: Int) {
        strip?.visibility = View.GONE
        if (position == index && playerShown) return
        leaveFullscreen()
        open(position)
    }

    private fun showStrip() {
        val bar = strip ?: return
        if (ids.size < 2) return
        // Vlastní celá obrazovka stránky by lištu zakryla.
        leaveFullscreen()
        val items = names.mapIndexed { i, name ->
            StripItem(name, Schedule.now(ids[i], System.currentTimeMillis()))
        }
        bar.show(items, index)
    }

    private fun showHint(text: String) {
        hint?.cancel()
        hint = Toast.makeText(this, text, Toast.LENGTH_SHORT).also { it.show() }
    }

    /** Pauza a posun přes frame.js; když video neodpoví, OK klepne doprostřed přehrávače. */
    private fun command(name: String) {
        val web = webView ?: return
        if (!frameControl) {
            if (name == "toggle") tap(root.width / 2f, root.height / 2f)
            return
        }
        web.evaluateJavascript("window.__vistioState='';window.postMessage({vistio:'cmd',name:'$name'},'*')", null)
        web.postDelayed({
            webView?.evaluateJavascript("window.__vistioState||''") { result ->
                val parts = result.trim('"').split('/').mapNotNull { it.toIntOrNull() }
                if (parts.size != 3) {
                    if (name == "toggle") tap(root.width / 2f, root.height / 2f)
                    return@evaluateJavascript
                }
                val state = getString(if (parts[0] == 1) R.string.state_paused else R.string.state_playing)
                val label = when (name) {
                    "back" -> getString(R.string.seek_back)
                    "forward" -> getString(R.string.seek_forward)
                    else -> state
                }
                // U živého vysílání čas neukazujeme, délka není pevná.
                val time = if (ids.isEmpty() || videoPage) "   ${clock(parts[1])} / ${clock(parts[2])}" else ""
                showHint(label + time)
            }
        }, COMMAND_ANSWER_MS)
    }

    private fun clock(seconds: Int) = "%d:%02d".format(seconds / 60, seconds % 60)

    private fun showPage(url: String) {
        if (!isAllowedPage(url, allowed)) return
        leaveFullscreen()
        leftChannel = ids.isNotEmpty()
        awaitingPage = false
        wantPlayer = false
        forcePlayer = false
        playerShown = false
        usePointer = false
        cursor?.visibility = View.GONE
        hideLoading()
        webView?.loadUrl(url)
    }

    private fun setPointer(on: Boolean) {
        val pointer = cursor ?: return
        usePointer = on
        if (on) {
            hideLoading()
            strip?.visibility = View.GONE
        }
        pointer.visibility = if (on) View.VISIBLE else View.GONE
    }

    private fun showError() {
        if (errorDialog?.isShowing == true || isFinishing) return
        hideLoading()
        errorDialog = AlertDialog.Builder(this)
            .setMessage(R.string.page_error)
            .setPositiveButton(R.string.retry) { _, _ -> webView?.reload() }
            .setNegativeButton(R.string.back) { _, _ -> finish() }
            .show()
    }

    private fun showMenu() {
        val items = mutableListOf<Pair<String, () -> Unit>>()
        items += getString(R.string.menu_player) to {
            wantPlayer = true
            forcePlayer = true
            setPointer(false)
            tick()
        }
        if (ids.isNotEmpty()) {
            items += getString(R.string.menu_channels) to { showStrip() }
            items += getString(R.string.menu_next) to { switchChannel(1) }
            items += getString(R.string.menu_previous) to { switchChannel(-1) }
            val id = ids[index]
            val label = if (id in store.favorites()) R.string.menu_unfavorite else R.string.menu_favorite
            items += getString(label) to {
                store.toggleFavorite(id)
                Unit
            }
        }
        links.getOrNull(index).orEmpty().split('\n').forEach { line ->
            val parts = line.split('\t')
            if (parts.size == 2) items += parts[0] to { showPage(parts[1]) }
        }
        items += getString(R.string.menu_page) to {
            wantPlayer = false
            forcePlayer = false
                usePointer = false
            cursor?.visibility = View.GONE
            hideLoading()
            leaveFullscreen()
            tick()
        }
        if (cursor != null) {
            items += getString(R.string.menu_pointer) to {
                wantPlayer = false
                forcePlayer = false
                setPointer(true)
                tick()
            }
        }
        items += getString(R.string.menu_reload) to {
            playerShown = false
            if (wantPlayer && !videoPage && ids.isNotEmpty()) {
                awaitingPage = true
                showLoading(names.getOrNull(index).orEmpty())
            }
            webView?.reload()
            Unit
        }
        items += getString(R.string.menu_to_vistio) to { finish() }
        items += getString(R.string.menu_exit) to { finishAffinity() }
        menu?.dismiss()
        menu = AlertDialog.Builder(this)
            .setTitle(names.getOrNull(index) ?: getString(R.string.menu_title))
            .setItems(items.map { it.first }.toTypedArray()) { _, which -> items[which].second() }
            .show()
    }

    private val client = object : WebViewClient() {
        override fun onPageCommitVisible(view: WebView, url: String) {
            pageArrived()
        }

        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            val scheme = request.url.scheme
            // Odkazy do jiných aplikací se neotevírají.
            if (scheme != "https" && scheme != "http") return true
            // Vnořené rámce (přehrávač, reklamy) zůstávají beze změny.
            if (!request.isForMainFrame || isAllowedPage(request.url.toString(), allowed)) return false
            Toast.makeText(this@WebPlayerActivity, R.string.blocked_redirect, Toast.LENGTH_SHORT).show()
            return true
        }

        override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
            val path = Uri.parse(url).path.orEmpty().trimEnd('/')
            val channelPath = Uri.parse(urls.getOrNull(index).orEmpty()).path.orEmpty().trimEnd('/')
            val atChannel = ids.isNotEmpty() && path == channelPath
            // Stránka s videem Novy se otevře rovnou v přehrávači.
            val video = path.contains("/video-")
            if (video == videoPage && !(atChannel && leftChannel)) return
            videoPage = video
            wantPlayer = video || atChannel
            if (atChannel) leftChannel = false
            forcePlayer = false
            playerShown = false
            if (!wantPlayer) {
                hideLoading()
                return
            }
            if (loading == null) {
                loading = LoadingView(this@WebPlayerActivity).also {
                    it.elevation = 50f
                    root.addView(it, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
                }
            }
            showLoading(if (video) getString(R.string.video_title) else names.getOrNull(index).orEmpty(), !video)
        }

        override fun onPageFinished(view: WebView, url: String) {
            if (awaitingPage) pageArrived()
            CookieManager.getInstance().flush()
        }

        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
            if (request.isForMainFrame) showError()
        }

        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
            Toast.makeText(this@WebPlayerActivity, R.string.web_crashed, Toast.LENGTH_LONG).show()
            root.removeView(view)
            view.destroy()
            webView = null
            // Jednou zkusíme začít znovu, podruhé se vrátíme do Vistia.
            if (crashes++ == 0) recreate() else finish()
            return true
        }
    }

    private val chrome = object : WebChromeClient() {
        override fun onShowCustomView(view: View, callback: CustomViewCallback) {
            if (fullscreenView != null) {
                callback.onCustomViewHidden()
                return
            }
            fullscreenView = view
            fullscreenCallback = callback
            root.addView(view, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            cursor?.visibility = View.GONE
            systemBars(visible = false)
        }

        override fun onHideCustomView() {
            leaveFullscreen()
        }

        override fun onPermissionRequest(request: PermissionRequest) {
            // Povolí se jen identifikátor pro chráněné přehrávání, nikdy kamera ani mikrofon.
            val drm = PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID
            if (drm in request.resources && isAllowedPage(request.origin.toString(), allowed)) {
                request.grant(arrayOf(drm))
            } else {
                request.deny()
            }
        }
    }

    private val back = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            val web = webView
            val start = Uri.parse(urls.getOrNull(index).orEmpty()).path.orEmpty().trimEnd('/')
            val here = Uri.parse(web?.url.orEmpty()).path.orEmpty().trimEnd('/')
            when {
                strip?.visibility == View.VISIBLE -> strip?.visibility = View.GONE
                fullscreenView != null -> leaveFullscreen()
                usePointer -> setPointer(false)
                loading?.visibility == View.VISIBLE && !videoPage -> finish()
                // Zpět z videa, po přihlášení nebo proklikání; u živého kanálu rovnou do Vistia.
                (videoPage || !playerShown) && web != null && here != start && web.canGoBack() -> web.goBack()
                else -> finish()
            }
        }
    }

    private fun leaveFullscreen() {
        val view = fullscreenView ?: return
        fullscreenView = null
        root.removeView(view)
        fullscreenCallback?.onCustomViewHidden()
        fullscreenCallback = null
    }

    private fun systemBars(visible: Boolean) {
        val controller = WindowCompat.getInsetsController(window, root)
        if (visible) {
            controller.show(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    /**
     * Ovladač. Přehrávač: OK pauza (dvakrát celá obrazovka), vlevo a vpravo 15 s, dolů seznam kanálů.
     * Stránka: šipky skáčou mezi prvky. Podržené OK zapne ukazovátko, podržené Zpět otevře nabídku.
     */
    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val code = event.keyCode
        val down = event.action == KeyEvent.ACTION_DOWN
        if (code == KeyEvent.KEYCODE_MENU) {
            if (event.action == KeyEvent.ACTION_UP) showMenu()
            return true
        }
        if (cursor == null) return super.dispatchKeyEvent(event)
        if (code == KeyEvent.KEYCODE_BACK) {
            if (down) {
                if (event.repeatCount == 0) {
                    backLong = false
                } else if (!backLong && event.eventTime - event.downTime >= LONG_PRESS_MS) {
                    backLong = true
                    showMenu()
                }
            } else if (!backLong && !event.isCanceled) {
                onBackPressedDispatcher.onBackPressed()
            }
            return true
        }
        val bar = strip?.takeIf { it.visibility == View.VISIBLE }
        if (code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER) {
            if (down) {
                if (event.repeatCount == 0) {
                    okDown = true
                    okLong = false
                } else if (okDown && !okLong && event.eventTime - event.downTime >= LONG_PRESS_MS) {
                    okLong = true
                    setPointer(!usePointer)
                }
            } else if (okDown) {
                okDown = false
                if (!okLong) {
                    if (bar != null) pick(bar.selected) else click()
                }
            }
            return true
        }
        if (code == KeyEvent.KEYCODE_CHANNEL_UP || code == KeyEvent.KEYCODE_CHANNEL_DOWN) {
            if (down && event.repeatCount == 0) switchChannel(if (code == KeyEvent.KEYCODE_CHANNEL_UP) 1 else -1)
            return true
        }
        val direction = when (code) {
            KeyEvent.KEYCODE_DPAD_LEFT -> "left"
            KeyEvent.KEYCODE_DPAD_RIGHT -> "right"
            KeyEvent.KEYCODE_DPAD_UP -> "up"
            KeyEvent.KEYCODE_DPAD_DOWN -> "down"
            else -> return super.dispatchKeyEvent(event)
        }
        if (bar != null) {
            if (down) {
                when (direction) {
                    "left" -> bar.move(-1)
                    "right" -> bar.move(1)
                    else -> if (event.repeatCount == 0) {
                        bar.visibility = View.GONE
                    }
                }
            }
            return true
        }
        if (usePointer) {
            if (down) movePointer(direction, event.repeatCount)
            return true
        }
        // Během načítání jde jen otevřít lišta kanálů.
        if (loading?.visibility == View.VISIBLE) {
            if (direction == "down" && down && event.repeatCount == 0) showStrip()
            return true
        }
        if (playerShown || fullscreenView != null) {
            when (direction) {
                "left", "right" -> if (!frameControl) {
                    return super.dispatchKeyEvent(event)
                } else if (down && event.repeatCount % 4 == 0) {
                    command(if (direction == "left") "back" else "forward")
                }
                "down" -> if (down && event.repeatCount == 0) showStrip()
            }
            return true
        }
        if (down && event.repeatCount % 2 == 0) {
            webView?.evaluateJavascript("window.__vistio && window.__vistio.move('$direction')", null)
        }
        return true
    }

    private fun click() {
        val web = webView ?: return
        if (loading?.visibility == View.VISIBLE) return
        val pointer = cursor
        if (usePointer && pointer != null) {
            tap(pointer.cursorX, pointer.cursorY)
            return
        }
        val now = SystemClock.uptimeMillis()
        val double = now - lastOk < DOUBLE_PRESS_MS
        lastOk = if (double) 0L else now
        when {
            playerShown || fullscreenView != null -> command("toggle")
            double -> {
                wantPlayer = true
                forcePlayer = true
                tick()
            }
            else -> web.evaluateJavascript("window.__vistio ? window.__vistio.point() : ''") { result ->
                val parts = result.trim('"').split(',').mapNotNull { it.toFloatOrNull() }
                if (parts.size == 2) {
                    tap(web.left + parts[0] * web.width, web.top + parts[1] * web.height)
                }
            }
        }
    }

    private fun movePointer(direction: String, repeat: Int) {
        val pointer = cursor ?: return
        val step = resources.displayMetrics.density * (16 + minOf(repeat, 10) * 4)
        val width = root.width.toFloat()
        val height = root.height.toFloat()
        val dx = when (direction) { "left" -> -step; "right" -> step; else -> 0f }
        val dy = when (direction) { "up" -> -step; "down" -> step; else -> 0f }
        val newY = pointer.cursorY + dy
        if (newY < 0 || newY > height) scrollWheel(pointer.cursorX, pointer.cursorY, if (dy < 0) 1f else -1f)
        pointer.cursorX = (pointer.cursorX + dx).coerceIn(0f, width - 1)
        pointer.cursorY = newY.coerceIn(0f, height - 1)
        pointer.invalidate()
    }

    /** Na okraji obrazovky posune stránku jako kolečko myši (i vnitřní seznamy). */
    private fun scrollWheel(x: Float, y: Float, amount: Float) {
        val properties = MotionEvent.PointerProperties().apply {
            id = 0
            toolType = MotionEvent.TOOL_TYPE_MOUSE
        }
        val coordinates = MotionEvent.PointerCoords().apply {
            this.x = x
            this.y = y
            setAxisValue(MotionEvent.AXIS_VSCROLL, amount)
        }
        val time = SystemClock.uptimeMillis()
        val motion = MotionEvent.obtain(
            time, time, MotionEvent.ACTION_SCROLL, 1, arrayOf(properties), arrayOf(coordinates),
            0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_MOUSE, 0,
        )
        root.dispatchGenericMotionEvent(motion)
        motion.recycle()
    }

    private fun tap(x: Float, y: Float) {
        val time = SystemClock.uptimeMillis()
        listOf(MotionEvent.ACTION_DOWN to 0L, MotionEvent.ACTION_UP to 60L).forEach { (action, delay) ->
            val motion = MotionEvent.obtain(time, time + delay, action, x, y, 0)
            motion.source = InputDevice.SOURCE_TOUCHSCREEN
            root.dispatchTouchEvent(motion)
            motion.recycle()
        }
    }

    override fun onResume() {
        super.onResume()
        webView?.let {
            it.onResume()
            it.removeCallbacks(poll)
            it.postDelayed(poll, FAST_POLL_MS)
        }
    }

    override fun onPause() {
        webView?.removeCallbacks(poll)
        webView?.onPause()
        CookieManager.getInstance().flush()
        super.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(STATE_INDEX, index)
        outState.putInt(STATE_CRASHES, crashes)
    }

    override fun onDestroy() {
        menu?.dismiss()
        errorDialog?.dismiss()
        webView?.let {
            (it.parent as? FrameLayout)?.removeView(it)
            it.destroy()
        }
        webView = null
        super.onDestroy()
    }

    companion object {
        private const val EXTRA_IDS = "ids"
        private const val EXTRA_NAMES = "names"
        private const val EXTRA_URLS = "urls"
        private const val EXTRA_DOMAINS = "domains"
        private const val EXTRA_INDEX = "index"
        private const val EXTRA_LINKS = "links"
        private const val STATE_CRASHES = "crashes"
        private const val LONG_PRESS_MS = 600L
        private const val DOUBLE_PRESS_MS = 600L
        private const val COMMAND_ANSWER_MS = 500L
        private const val STATE_INDEX = "index"
        private const val POLL_MS = 3_000L
        private const val SETTLE_MS = 500L
        private const val FAST_POLL_MS = 300L
        private const val PLAYER_GRACE_MS = 7_000L
        private const val USER_GRACE_MS = 3_000L
        private const val LOADING_LIMIT_MS = 18_000L

        /** Živé kanály: jen přehrávač, mezi kanály se přepíná v liště. */
        fun channels(
            context: Context,
            channels: List<LiveChannel>,
            index: Int,
            allowedDomains: (LiveChannel) -> List<String>,
            links: (LiveChannel) -> List<ProviderLink>,
        ): Intent = Intent(context, WebPlayerActivity::class.java)
            .putExtra(EXTRA_IDS, channels.map { it.id }.toTypedArray())
            .putExtra(EXTRA_NAMES, channels.map { it.name }.toTypedArray())
            .putExtra(EXTRA_URLS, channels.map { it.pageUrl }.toTypedArray())
            .putExtra(EXTRA_DOMAINS, channels.map { allowedDomains(it).joinToString(",") }.toTypedArray())
            .putExtra(EXTRA_LINKS, channels.map { pack(links(it)) }.toTypedArray())
            .putExtra(EXTRA_INDEX, index)

        /** Obyčejná stránka stanice (pořady, účet, TV program). */
        fun page(
            context: Context,
            url: String,
            allowedDomains: List<String>,
            links: List<ProviderLink> = emptyList(),
        ): Intent = Intent(context, WebPlayerActivity::class.java)
            .putExtra(EXTRA_URLS, arrayOf(url))
            .putExtra(EXTRA_DOMAINS, arrayOf(allowedDomains.joinToString(",")))
            .putExtra(EXTRA_LINKS, arrayOf(pack(links)))

        private fun pack(links: List<ProviderLink>) = links.joinToString("\n") { "${it.title}\t${it.url}" }
    }
}
