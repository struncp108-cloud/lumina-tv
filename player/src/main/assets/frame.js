/* Běží v každém rámci stránky, i v přehrávači z jiné domény: ovládá video jako tlačítka dálkového ovladače. */
(function () {
  if (window.__vistioFrame) return;
  window.__vistioFrame = true;
  var top = parent === window;

  function video() {
    return Array.prototype.filter.call(document.querySelectorAll('video'), function (v) { return v.clientWidth > 200; })
      .sort(function (a, b) { return b.clientWidth * b.clientHeight - a.clientWidth * a.clientHeight; })[0];
  }

  /* Zprávy o stavu putují nahoru k hlavní stránce. */
  function up(message, child) {
    if (!top) { parent.postMessage(message, '*'); return; }
    if (message.vistio === 'playing') window.__vistioPlaying = true;
    if (message.vistio === 'state') window.__vistioState = message.value;
    if (message.vistio === 'has' && child) {
      Array.prototype.forEach.call(document.querySelectorAll('iframe'), function (f) {
        if (f.contentWindow === child) f.__vistioVideo = true;
      });
    }
  }

  /* Rámec s přehrávačem: obraz na celou plochu a na střed, video se rovnou spustí. */
  function fill() {
    if (top) return;
    if (!document.getElementById('vistio-frame-style')) {
      var css = document.createElement('style');
      css.id = 'vistio-frame-style';
      css.textContent = 'html,body{margin:0!important;padding:0!important;width:100%!important;height:100%!important;' +
        'overflow:hidden!important}video{width:100%!important;height:100%!important;object-fit:contain!important}';
      (document.head || document.documentElement).appendChild(css);
    }
    var v = video();
    if (!v) {
      /* Video ještě není: zmáčkneme tlačítko „Přehrát“, pokud přehrávač čeká na klepnutí. */
      var button = document.querySelector('.vjs-big-play-button,[class*="big-play"],[class*="play-button"],' +
        '[class*="playButton"],button[aria-label^="Přehrát"],button[aria-label^="Play"],button[title^="Přehrát"]');
      if (button && !button.__vistioPressed && button.getBoundingClientRect().width > 4) {
        button.__vistioPressed = true;
        button.click();
      }
      return;
    }
    if (v.paused) {
      if (!v.played.length) {
        var result = v.play();
        if (result && result.catch) result.catch(function () {});
      }
      return;
    }
    if (!v.__vistioSound && v.muted) {
      v.muted = false;
      setTimeout(function () {
        if (!v.paused) return;
        v.muted = true;
        var again = v.play();
        if (again && again.catch) again.catch(function () {});
      }, 400);
    }
    v.__vistioSound = true;
    /* Stav hlásíme opakovaně, aby se jedna ztracená zpráva neprojevila. */
    if (v.__vistioSeen !== undefined && v.currentTime > v.__vistioSeen) {
      up({ vistio: 'has' });
      up({ vistio: 'playing' });
    }
    v.__vistioSeen = v.currentTime;
  }

  function command(name) {
    if (name === 'fill') fill();
    var v = name === 'fill' ? null : video();
    if (v) {
      if (name === 'toggle') {
        if (v.paused) v.play(); else v.pause();
      } else if (name === 'back') {
        v.currentTime = Math.max(0, v.currentTime - 15);
      } else if (name === 'forward') {
        /* Dopředu jen po místo, které už se přehrálo, aby se nedala přeskočit reklama. */
        v.currentTime = Math.min(v.currentTime + 15, Math.max(v.__vistioMax || 0, v.currentTime));
      }
      setTimeout(function () {
        up({ vistio: 'state', value: [v.paused ? 1 : 0, Math.floor(v.currentTime),
          isFinite(v.duration) ? Math.floor(v.duration) : 0].join('/') });
      }, 150);
    }
    Array.prototype.forEach.call(document.querySelectorAll('iframe'), function (f) {
      if (f.contentWindow) f.contentWindow.postMessage({ vistio: 'cmd', name: name }, '*');
    });
  }

  addEventListener('message', function (e) {
    var d = e.data;
    if (!d || typeof d !== 'object' || !d.vistio) return;
    if (d.vistio === 'cmd') { if (e.source === parent) command(d.name); return; }
    if (e.source !== window) up(d, e.source);
  });

  document.addEventListener('timeupdate', function (e) {
    var v = e.target;
    if (!v.seeking) v.__vistioMax = Math.max(v.__vistioMax || 0, v.currentTime);
    /* Hlásíme až skutečný pohyb obrazu, se zvukem nebo v rámci přehrávače. */
    if (top || v.__vistioSent || v.paused || v.clientWidth <= 200) return;
    if (v.muted && !document.getElementById('vistio-frame-style')) return;
    if (v.__vistioFrom === undefined) v.__vistioFrom = v.currentTime;
    else if (v.currentTime > v.__vistioFrom + 0.2) {
      v.__vistioSent = true;
      up({ vistio: 'has' });
      up({ vistio: 'playing' });
    }
  }, true);
  document.addEventListener('emptied', function (e) {
    e.target.__vistioMax = 0;
    e.target.__vistioSent = false;
    delete e.target.__vistioFrom;
    delete e.target.__vistioSeen;
  }, true);
  ['loadedmetadata', 'playing'].forEach(function (type) {
    document.addEventListener(type, function (e) {
      var v = e.target;
      if (!top && v.tagName === 'VIDEO' && v.clientWidth > 200) up({ vistio: 'has' });
    }, true);
  });

  /* Uvnitř přehrávače Novy obraz vždy vyplní celý jeho rámec. */
  if (location.hostname === 'media.cms.nova.cz') {
    var css = document.createElement('style');
    css.textContent = 'html,body{margin:0!important;padding:0!important;width:100%!important;height:100%!important;' +
      'overflow:hidden!important}video{width:100%!important;height:100%!important;object-fit:contain!important}';
    var add = function () { (document.head || document.documentElement).appendChild(css); };
    if (document.documentElement) add(); else document.addEventListener('DOMContentLoaded', add);
  }
})();
