var CACHE = 'ifind-v3';
var CORE = ['index.html','login.html','signup.html','dashboard.html','locate.html','find.html','forgot.html','reset.html','legal.html','manifest.json'];
self.addEventListener('install', function(e) {
  e.waitUntil(caches.open(CACHE).then(function(c) { return c.addAll(CORE); }));
  self.skipWaiting();
});self.addEventListener('activate', function(e) {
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
  if (url.indexOf('unpkg') > -1) return;
  if (url.indexOf('jsdelivr') > -1) return;  e.respondWith(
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
