// iFIND — Service Worker — V5.9.3 — Track Your Device. Track Your Paper.
var CACHE = 'ifind-v593';
var CORE = [
  'index.html',
  'login.html',
  'register.html',
  'activate.html',
  'proof.html',
  'home.html',
  'agent-home.html',
  'locate.html',
  'keyshop.html',
  'superadmin.html',
  'subadmin.html',
  'manifest.json',
  'icon-192.png',
  'icon-512.png'
];
self.addEventListener('install', function(e) {
  e.waitUntil(
    caches.open(CACHE).then(function(c) { return c.addAll(CORE); }).catch(function() {})
  );
  self.skipWaiting();
});
self.addEventListener('activate', function(e) {
  e.waitUntil(
    caches.keys().then(function(keys) {
      return Promise.all(keys.map(function(k) {
        if (k !== CACHE) return caches.delete(k);
      }));
    })
  );
  self.clients.claim();
});
self.addEventListener('fetch', function(e) {
  if (e.request.method !== 'GET') return;
  var url = e.request.url;
  if (url.indexOf('supabase') > -1) return;
  if (url.indexOf('openstreetmap') > -1) return;
  if (url.indexOf('nominatim') > -1) return;
  if (url.indexOf('overpass') > -1) return;
  if (url.indexOf('bigdatacloud') > -1) return;
  e.respondWith(
    fetch(e.request).then(function(res) {
      var copy = res.clone();
      caches.open(CACHE).then(function(c) { c.put(e.request, copy); });
      return res;
    }).catch(function() {
      return caches.match(e.request).then(function(cached) {
        return cached || caches.match('index.html');
      });
    })
  );
});
