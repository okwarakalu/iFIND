// iFIND sw.js — LIVE auto-update guardian
var CACHE = 'ifind-v3';
var CORE = [
  './',
  './dashboard.html',
  './login.html',
  './home.html',
  './agent-home.html',
  './native-bridge.js',
  './manifest.json'
];

self.addEventListener('install', function(e){
  e.waitUntil(
    caches.open(CACHE)
      .then(function(c){ return c.addAll(CORE); })
      .then(function(){ return self.skipWaiting(); })
      .catch(function(){ return self.skipWaiting(); })
  );
});

self.addEventListener('activate', function(e){
  e.waitUntil(
    caches.keys().then(function(keys){
      return Promise.all(keys.map(function(k){
        return k === CACHE ? null : caches.delete(k);
      }));
    }).then(function(){ return self.clients.claim(); })
  );
});self.addEventListener('fetch', function(e){
  var req = e.request;
  if(req.method !== 'GET') return;

  var url = new URL(req.url);

  // LIVE data never cached: Supabase, version check
  if(url.hostname.indexOf('supabase.co') !== -1) return;
  if(url.pathname.endsWith('version.json')) return;

  // Pages/code: network first = auto-update, cache fallback offline
  var isPageOrCode =
    req.mode === 'navigate' ||
    /\.(html|js|css|json)$/.test(url.pathname);

  if(isPageOrCode){
    e.respondWith(
      fetch(req).then(function(res){
        var copy = res.clone();
        caches.open(CACHE).then(function(c){ c.put(req, copy); });
        return res;
      }).catch(function(){
        return caches.match(req).then(function(hit){
          return hit || caches.match('./dashboard.html');
        });
      })
    );
    return;
  }  // Images/icons: cache first for speed, update in background
  e.respondWith(
    caches.match(req).then(function(hit){
      var net = fetch(req).then(function(res){
        var copy = res.clone();
        caches.open(CACHE).then(function(c){ c.put(req, copy); });
        return res;
      }).catch(function(){ return hit; });
      return hit || net;
    })
  );
});

self.addEventListener('message', function(e){
  if(e.data && e.data.type === 'SKIP_WAITING') self.skipWaiting();
});

self.addEventListener('notificationclick', function(e){
  e.notification.close();
  e.waitUntil(
    clients.matchAll({ type:'window', includeUncontrolled:true })
      .then(function(list){
        for(var i=0;i<list.length;i++){
          if('focus' in list[i]) return list[i].focus();
        }
        return clients.openWindow('./dashboard.html');
      })
  );
});
