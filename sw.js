// iFIND V5.9.3 - Service Worker - Alive / Offline / Push Ready
// LIVE - No localStorage - Management is Supreme Authority
var CACHE_NAME = 'ifind-v5-9-3';
var CORE_FILES = [
  'index.html',
  'register.html',
  'login.html',
  'home.html',
  'agent-home.html',
  'dashboard.html',
  'find.html',
  'locate.html',
  'keyshop.html',
  'agent-keys.html',
  'settings.html',
  'legal.html',
  'chairman.html',
  'gm.html',
  'subadmin.html',
  'manifest.json'
];

self.addEventListener('install', function(e){
  e.waitUntil(
    caches.open(CACHE_NAME).then(function(cache){
      return cache.addAll(CORE_FILES);
    }).then(function(){ return self.skipWaiting(); })
  );
});

self.addEventListener('activate', function(e){
  e.waitUntil(
    caches.keys().then(function(keys){
      return Promise.all(keys.map(function(k){
        if(k !== CACHE_NAME) return caches.delete(k);
      }));
    }).then(function(){ return self.clients.claim(); })
  );
});self.addEventListener('fetch', function(e){
  // Only handle GET - Let Supabase LIVE calls pass through
  if(e.request.method !== 'GET') return;
  var url = new URL(e.request.url);
  // Never cache Supabase - Always LIVE
  if(url.hostname.indexOf('supabase.co') !== -1) return;
  if(url.hostname.indexOf('cdn.jsdelivr.net') !== -1) return;
  e.respondWith(
    caches.match(e.request).then(function(cached){
      if(cached) return cached;
      return fetch(e.request).then(function(res){
        var copy = res.clone();
        if(res.status === 200 && url.origin === location.origin){
          caches.open(CACHE_NAME).then(function(cache){ cache.put(e.request, copy); });
        }
        return res;
      }).catch(function(){
        return caches.match('index.html');
      });
    })
  );
});

// Push Ready - iFIND Signal Alert
self.addEventListener('push', function(e){
  var data = { title: 'iFIND Signal', body: 'iFIND Signal Received - Open iFIND to view location.' };
  try{ if(e.data) data = e.data.json(); }catch(err){}
  e.waitUntil(
    self.registration.showNotification(data.title || 'iFIND Signal', {
      body: data.body || 'iFIND Signal Received.',
      icon: 'https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f4cd.png',
      badge: 'https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f4cd.png'
    })
  );
});

self.addEventListener('notificationclick', function(e){
  e.notification.close();
  e.waitUntil(clients.openWindow('index.html'));
});
