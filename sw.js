// Copie hors ligne de l'appli. La page vient du réseau quand il répond, pour avoir toujours la dernière version.
const CACHE = 'coach-echecs-v1';
const FILES = ['./', './chess.js', './openings.json', './stockfish-18-lite-single.js', './stockfish-18-lite-single.wasm', './qrcode.js', './manifest.webmanifest', './icon-192.png'];
self.addEventListener('install', e => e.waitUntil(caches.open(CACHE).then(c => c.addAll(FILES)).then(() => self.skipWaiting())));
self.addEventListener('activate', e => e.waitUntil(caches.keys().then(ks => Promise.all(ks.filter(k => k.startsWith('coach-echecs-') && k !== CACHE).map(k => caches.delete(k)))).then(() => self.clients.claim())));
const keep = async (req, r) => { if (r.ok || r.type === 'opaque') { const c = await caches.open(CACHE); await c.put(req, r); } };
self.addEventListener('fetch', e => {
  const u = new URL(e.request.url);
  if (e.request.method !== 'GET') return;
  if (e.request.mode === 'navigate' && (u.origin + u.pathname).replace(/index\.html$/, '') === self.registration.scope) {
    // Les paramètres (retour de Google) ne sont jamais mis en cache.
    e.respondWith((async () => {
      const net = fetch('./', { cache: 'no-cache' }).then(async r => { if (r.ok) await keep('./', r.clone()); return r; });
      net.catch(() => {});
      const slow = new Promise(res => setTimeout(res, 4000));
      try { const r = await Promise.race([net, slow]); if (r && r.ok) return r; } catch (err) { /* hors ligne */ }
      return (await caches.match('./')) || net;
    })());
    return;
  }
  const fonts = u.hostname === 'fonts.googleapis.com' || u.hostname === 'fonts.gstatic.com';
  if (u.origin !== location.origin && !fonts) return;
  if (u.origin === location.origin && !u.href.startsWith(self.registration.scope)) return;
  e.respondWith((async () => {
    const hit = await caches.match(e.request);
    const heavy = u.pathname.endsWith('.wasm') || fonts;
    if (hit && heavy) return hit;
    const net = fetch(e.request).then(async r => { await keep(e.request, r.clone()); return r; });
    if (hit) { e.waitUntil(net.catch(() => {})); return hit; }
    return net;
  })());
});
