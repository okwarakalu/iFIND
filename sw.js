const CACHE = 'ifind-v8';
const FILES = [
  '/iFIND/index.html',
  '/iFIND/home.html',
  '/iFIND/locate.html',
  '/iFIND/agent-home.html',
  '/iFIND/register.html',
  '/iFIND/login.html',
  '/iFIND/keyshop.html',
  '/iFIND/proof.html',
  '/iFIND/manifest.json',
  '/iFIND/icon-192.png'
];
self.addEventListener('install', e => {
  e.waitUntil(
    caches.open(CACHE).then(async c => {
      for (const f of FILES) {
        try { await c.add(f); } catch (err) { console.log('iFIND SW skip missing:', f); }
      }
    })
  );
  self.skipWaiting();
});
self.addEventListener('activate', e => {
  e.waitUntil(
    caches.keys().then(keys =>
      Promise.all(keys.filter(k => k !== CACHE).map(k => caches.delete(k)))
    ).then(() => self.clients.claim())
  );
});// iFIND V8 Self-Aware: Never cache Supabase API, always fresh live location
self.addEventListener('fetch', e => {
  const url = e.request.url;
  if (url.includes('supabase.co') || url.includes('nominatim.openstreetmap') || url.includes('bigdatacloud') || url.includes('tile.openstreetmap')) {
    e.respondWith(fetch(e.request).catch(() => caches.match(e.request)));
    return;
  }
  if (e.request.mode === 'navigate') {
    e.respondWith(
      fetch(e.request).catch(() => caches.match(e.request).then(r => r || caches.match('/iFIND/index.html')))
    );
    return;
  }
  e.respondWith(
    caches.match(e.request).then(res => res || fetch(e.request).then(resp => {
      const copy = resp.clone();
      caches.open(CACHE).then(c => c.put(e.request, copy));
      return resp;
    }).catch(() => caches.match('/iFIND/index.html')))
  );
});
// Background Sync: Flush offline GPS queue + wake requests when network returns
self.addEventListener('sync', e => {
  if (e.tag === 'ifind-flush') {
    e.waitUntil(
      self.clients.matchAll().then(clients => {
        clients.forEach(cl => cl.postMessage({ type: 'IFIND_FLUSH_QUEUE' }));
      })
    );
  }
});
// Push: Wake signal from Agent / Track List search
self.addEventListener('push', e => {
  const data = e.data ? e.data.text() : 'iFIND Wake — Someone searched your iCode';
  e.waitUntil(
    self.registration.showNotification('iFIND — Wake', {
      body: data + ' — Sending live location now. No permission needed (Name + iCode = Permission).',
      icon: '/iFIND/icon-192.png'
    })
  );
});
self.addEventListener('notificationclick', e => {
  e.notification.close();
  e.waitUntil(clients.openWindow('/iFIND/locate.html'));
});
// Message: Allow pages to ask SW to flush
self.addEventListener('message', e => {
  if (e.data && e.data.type === 'IFIND_SKIP_WAITING') self.skipWaiting();
});
