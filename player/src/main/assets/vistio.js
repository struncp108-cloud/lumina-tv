(function () {
  if (window.__vistio) return;
  var filled = null, changed = [], current = null, started = false, lostSince = 0, fits = 0, quiet = 0, hadPlayer = false;
  var ONLY = 'vistio-only', FILL = 'vistio-fill';

  /* Dokud hraje přehrávač, z webu není vidět nic jiného, ani to, co stránka přidá později. */
  function dark(on) {
    if (on && !document.getElementById('vistio-style')) {
      var css = document.createElement('style');
      css.id = 'vistio-style';
      css.textContent = 'html.vistio-only,html.vistio-only body{background:#000!important;overflow:hidden!important}' +
        'html.vistio-only body *:not(.vistio-fill,.vistio-fill *){visibility:hidden!important;' +
        'animation:none!important;transition:none!important}' +
        'html.vistio-only body .vistio-fill{visibility:visible!important}';
      (document.head || document.documentElement).appendChild(css);
    }
    document.documentElement.classList.toggle(ONLY, on);
  }

  function visible(el) {
    var r = el.getBoundingClientRect(), s = getComputedStyle(el);
    return r.width > 4 && r.height > 4 && s.display !== 'none' && s.opacity !== '0';
  }

  /* Souhlas s cookies a přihlášení nikdy nezakrýváme: uživatel je musí vidět. */
  function needsUser() {
    var q = '[id*="didomi-popup"],[id*="didomi-notice"],#onetrust-banner-sdk,[id^="CybotCookiebot"],' +
      '[id^="sp_message_container"],[class*="cmp-container"],[class*="consent-modal"],' +
      '[aria-modal="true"],input[type="password"]';
    var wasDark = document.documentElement.classList.contains(ONLY);
    if (wasDark) document.documentElement.classList.remove(ONLY);
    var result = Array.prototype.some.call(document.querySelectorAll(q), function (el) {
      var r = el.getBoundingClientRect();
      var s = getComputedStyle(el);
      if (filled && filled.contains(el)) return false;
      /* Jiná okna než souhlas a přihlášení (soutěže, novinky) zůstanou zakrytá. */
      if (el.getAttribute('aria-modal') === 'true' && !el.querySelector('input[type="password"]') &&
        !/(cookie|souhlas|consent|p[řr]ihl[áa]|heslo)/i.test(el.textContent || '')) return false;
      return r.width > 100 && r.height > 20 && s.display !== 'none' && s.opacity !== '0' && s.visibility !== 'hidden';
    });
    if (wasDark) document.documentElement.classList.add(ONLY);
    return result;
  }

  /* ---- Automatické odbavení oken ---- */
  var REJECT = /(odm[ií]tnout|zam[ií]tnout|nesouhlas[ií]m|(pouze|jen) (nezbytn|nutn)|reject|decline)/i;
  var ACCEPT = /(p[řr]ijmout|souhlas[ií]m|povolit v[šs]e|accept|agree)/i;
  var UNSUPPORTED = /(nen[ií] (pln[ěe] )?podporov|nepodporovan|not supported|unsupported)/i;
  var CONTINUE = /^\s*(pokra[čc]ovat|p[řr]esto|continue|rozum[ií]m|zav[řr][ií]t|ok)/i;
  var CONSENT = '[id*="didomi"],#onetrust-banner-sdk,[id^="CybotCookiebot"],[class*="cmp"],[class*="consent"],' +
    '[class*="cookie"],[id*="consent"],[id*="cookie"],[role="dialog"],[aria-modal="true"]';

  function buttons(root) {
    return root.querySelectorAll('button,a,[role="button"],input[type="button"]');
  }

  function label(el) { return (el.textContent || el.value || '').trim(); }

  /* Každé tlačítko zmáčkneme nejvýš jednou. */
  function press(el) {
    if (el.__vistioPressed || !visible(el)) return false;
    el.__vistioPressed = true;
    el.click();
    return true;
  }

  function consent(mode) {
    if (mode !== 'reject' && mode !== 'accept') return;
    var boxes = Array.prototype.filter.call(document.querySelectorAll(CONSENT), function (box) {
      return box !== document.body && box !== document.documentElement && visible(box) &&
        /(cookie|souhlas|osobn[ií]ch [úu]daj|consent)/i.test(box.textContent || '');
    });
    if (!boxes.length) return;
    var wanted = mode === 'accept' ? ACCEPT : REJECT;
    boxes.some(function (box) {
      return Array.prototype.some.call(buttons(box), function (el) {
        var text = label(el);
        return text.length < 60 && wanted.test(text) && press(el);
      });
    });
  }

  function unsupported() {
    Array.prototype.forEach.call(buttons(document), function (el) {
      var text = label(el);
      if (text.length > 40 || !CONTINUE.test(text)) return;
      var node = el.parentElement;
      for (var i = 0; node && node !== document.body && i < 4; i++, node = node.parentElement) {
        var around = node.textContent || '';
        if (around.length < 600 && UNSUPPORTED.test(around)) { press(el); return; }
      }
    });
  }

  var PLAY = '.vjs-big-play-button,[class*="big-play"],[class*="play-button"],[class*="playButton"],' +
    'button[aria-label^="Přehrát"],button[aria-label^="Play"],button[title^="Přehrát"]';

  /* Když by prohlížeč video se zvukem zastavil, vrátíme ho ztlumené, ať aspoň běží. */
  function unmute(v) {
    if (!v.muted) return;
    v.muted = false;
    setTimeout(function () {
      if (!v.paused) return;
      v.muted = true;
      var result = v.play();
      if (result && result.catch) result.catch(function () {});
    }, 400);
  }

  function ownVideos() {
    if (!filled) return [];
    return filled.tagName === 'VIDEO' ? [filled] : Array.prototype.slice.call(filled.querySelectorAll('video'));
  }

  /* Hraje = obraz se opravdu hýbe. Samotné načtení přehrávače nestačí. */
  function playing() {
    var own = ownVideos(), active = false;
    Array.prototype.forEach.call(document.querySelectorAll('video'), function (v) {
      var mine = own.indexOf(v) >= 0;
      if (v.paused || v.readyState < 3 || (!mine && (v.muted || v.offsetWidth <= 200))) return;
      /* Kanál jste otevřeli sami, takže se zapne i zvuk. Jen jednou, pozdější ztlumení platí. */
      if (mine && !v.__vistioSound) {
        v.__vistioSound = true;
        unmute(v);
      }
      if (v.__vistioFrom === undefined) v.__vistioFrom = v.currentTime;
      else if (v.currentTime > v.__vistioFrom + 0.2) active = true;
    });
    if (!active && own.length && !started && own[0].paused) {
      var result = own[0].play();
      if (result && result.catch) result.catch(function () {});
    }
    /* Přehrávač v rámci z jiné domény hlásí přehrávání přes frame.js. */
    if (!own.length) active = !!(filled && window.__vistioPlaying);
    if (active && !started) {
      started = true;
      /* Ozdobné smyčky mimo přehrávač jen zatěžují procesor. */
      Array.prototype.forEach.call(document.querySelectorAll('video[loop]'), function (v) {
        if (v.muted && own.indexOf(v) < 0) v.pause();
      });
    }
    return active;
  }

  /* Velké tlačítko „Přehrát“ v přehrávači zmáčkneme, když se nic nehraje. */
  function pressPlay(root) {
    if (Array.prototype.some.call(root.querySelectorAll('video'), function (v) { return !v.paused; })) return;
    Array.prototype.some.call(root.querySelectorAll(PLAY), press);
  }

  /* Když už hraje, stránku dál neprohledáváme. */
  function running() {
    if (!started || !filled || !document.contains(filled)) return false;
    var own = ownVideos();
    if (own.length) return own.some(function (v) { return !v.paused; });
    return ++quiet % 5 !== 0;
  }

  function findPlayer() {
    var best = null, score = 0;
    Array.prototype.forEach.call(document.querySelectorAll('video,iframe'), function (el) {
      var r = el.getBoundingClientRect();
      if (r.width < 240 || r.height < 135) return;
      var ratio = r.width / r.height;
      var named = /play|embed|video|live/i.test((el.src || '') + ' ' + el.id + ' ' + el.className);
      var known = !!el.__vistioVideo;
      if (el.tagName === 'IFRAME' && !known && (!named || ratio < 1.2 || ratio > 2.6)) return;
      var value = r.width * r.height * (el.tagName === 'VIDEO' ? 4 : known ? 3 : 1);
      if (value > score) { best = el; score = value; }
    });
    if (!best) return null;
    /* U videa vezmeme i obal stejné velikosti, kde bývají ovládací prvky. */
    if (best.tagName === 'VIDEO') {
      var box = best.getBoundingClientRect();
      while (best.parentElement && best.parentElement !== document.body) {
        var p = best.parentElement.getBoundingClientRect();
        if (Math.abs(p.width - box.width) > box.width * 0.08 || Math.abs(p.height - box.height) > box.height * 0.12) break;
        best = best.parentElement;
      }
    }
    return best;
  }

  function style(el, css) {
    changed.push([el, el.getAttribute('style')]);
    for (var k in css) el.style.setProperty(k, css[k], 'important');
  }

  function restore() {
    changed.reverse().forEach(function (c) {
      if (c[1] === null) c[0].removeAttribute('style'); else c[0].setAttribute('style', c[1]);
    });
    changed = [];
    started = false;
    if (filled) filled.classList.remove(FILL);
    filled = null;
  }

  function fill(el) {
    style(el, { position: 'fixed', top: '0', left: '0', right: 'auto', bottom: 'auto', width: '100vw', height: '100vh',
      'min-width': '0', 'min-height': '0', 'max-width': 'none', 'max-height': 'none', margin: '0', padding: '0', border: '0',
      transform: 'none', translate: 'none', scale: 'none', 'z-index': '2147483647', background: '#000' });
    Array.prototype.forEach.call(el.querySelectorAll('video'), function (v) {
      style(v, { position: 'absolute', top: '0', left: '0', width: '100%', height: '100%', 'object-fit': 'contain',
        transform: 'none', margin: '0' });
    });
    var node = el;
    while (node.parentElement) {
      var parent = node.parentElement;
      style(parent, { transform: 'none', translate: 'none', scale: 'none', filter: 'none', perspective: 'none',
        contain: 'none', opacity: '1', 'z-index': 'auto' });
      node = parent;
    }
    el.classList.add(FILL);
    dark(true);
    Array.prototype.forEach.call(el.tagName === 'VIDEO' ? [el] : el.querySelectorAll('video'), function (v) {
      delete v.__vistioFrom;
    });
    filled = el;
    fits = 0;
  }

  /* Kdyby stránka přehrávač posunula nebo zmenšila, změříme ho a srovnáme na střed. */
  function fitted() {
    var r = filled.getBoundingClientRect();
    var off = Math.abs(r.left) > 2 || Math.abs(r.top) > 2 ||
      Math.abs(r.width - innerWidth) > 2 || Math.abs(r.height - innerHeight) > 2;
    if (!off || fits >= 3 || !r.width || !r.height) return true;
    fits++;
    var set = function (k, v) { filled.style.setProperty(k, v + 'px', 'important'); };
    set('width', (parseFloat(filled.style.width) || innerWidth) * innerWidth / r.width);
    set('height', (parseFloat(filled.style.height) || innerHeight) * innerHeight / r.height);
    set('left', (parseFloat(filled.style.left) || 0) - r.left);
    set('top', (parseFloat(filled.style.top) || 0) - r.top);
    return false;
  }

  function targets() {
    var q = 'a[href],button,input:not([type="hidden"]),select,textarea,[role="button"],[role="link"],[tabindex]:not([tabindex="-1"]),video';
    return Array.prototype.filter.call(document.querySelectorAll(q), visible);
  }

  function mark(el) {
    if (current) current.style.removeProperty('outline');
    current = el;
    if (!el) return;
    el.style.setProperty('outline', '4px solid #2DD4BF', 'important');
    el.scrollIntoView({ block: 'center', inline: 'nearest' });
  }

  function center(el) {
    var r = el.getBoundingClientRect();
    return { x: r.left + r.width / 2, y: r.top + r.height / 2 };
  }

  window.__vistio = {
    /*
     * "ready"  přehrávač vyplňuje obrazovku a hraje
     * "player" vyplňuje obrazovku, ale ještě nehraje
     * "user"   stránka potřebuje uživatele (přihlášení, souhlas)
     * "page"   přehrávač zatím není
     */
    tick: function (wantPlayer, force, cookies) {
      if (wantPlayer && !force && running()) return 'ready';
      consent(cookies);
      unsupported();
      if (!wantPlayer) { restore(); dark(false); return 'page'; }
      if (!force && needsUser()) { restore(); dark(false); return 'user'; }
      if (!filled || !document.contains(filled)) {
        restore();
        var el = findPlayer();
        if (!el) {
          /* Po ztrátě přehrávače (výměna po reklamě) chvíli necháme černo. Při hledání stránku neskrýváme,
             některé přehrávače by se pak samy nespustily. */
          if (!lostSince) lostSince = Date.now();
          dark(hadPlayer && Date.now() - lostSince <= 8000);
          return 'page';
        }
        mark(null);
        fill(el);
      }
      lostSince = 0;
      hadPlayer = true;
      if (!started) pressPlay(filled);
      /* Přehrávači v rámci řekneme, ať obraz vyplní a vycentruje. */
      if (filled.tagName === 'IFRAME' && filled.contentWindow) {
        filled.contentWindow.postMessage({ vistio: 'cmd', name: 'fill' }, '*');
      }
      var play = playing();
      if (!fitted()) return 'fitting';
      return play ? 'ready' : 'player';
    },
    /* Skok na nejbližší prvek ve směru šipky. */
    move: function (direction) {
      var list = targets();
      if (!current || !document.contains(current) || !visible(current)) {
        mark(list.filter(function (el) { var c = center(el); return c.y >= 0 && c.y <= innerHeight; })[0] || list[0]);
        return;
      }
      var from = center(current), best = null, bestScore = Infinity;
      var horizontal = direction === 'left' || direction === 'right';
      var sign = direction === 'left' || direction === 'up' ? -1 : 1;
      list.forEach(function (el) {
        if (el === current) return;
        var to = center(el);
        var main = sign * (horizontal ? to.x - from.x : to.y - from.y);
        if (main <= 4) return;
        var cross = Math.abs(horizontal ? to.y - from.y : to.x - from.x);
        var value = main + cross * 3;
        if (value < bestScore) { bestScore = value; best = el; }
      });
      if (best) mark(best);
      else if (!horizontal) window.scrollBy(0, sign * innerHeight * 0.4);
    },
    /* Poloha vybraného prvku jako podíl obrazovky; Vistio na ni klepne. */
    point: function () {
      if (!current || !document.contains(current)) return '';
      var c = center(current);
      return (c.x / innerWidth) + ',' + (c.y / innerHeight);
    }
  };
})();
