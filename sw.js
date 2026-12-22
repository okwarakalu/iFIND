// iFIND sw.js - NO CACHE FOR HTML - ALWAYS FRESH - V2026
var CACHE_NAME = 'ifind-v2026-12-23';
self.addEventListener('install', function(e){
  self.skipWaiting();
});
self.addEventListener('activate', function(e){
  e.waitUntil(
    caches.keys().then(function(keys){
      return Promise.all(keys.map(function(k){
        if(k !== CACHE_NAME) return caches.delete(k);
      }));
    }).then(function(){ return self.clients.claim(); })
  );
});
self.addEventListener('fetch', function(e){
  if(e.request.method !== 'GET') return;
  var url = new URL(e.request.url);
  if(url.hostname.indexOf('supabase.co') !== -1) return;
  if(url.hostname.indexOf('cdn.jsdelivr.net') !== -1) return;
  // NEVER serve HTML from cache - always fresh from network
  if(e.request.mode === 'navigate' || url.pathname.indexOf('.html') !== -1){
    e.respondWith(fetch(e.request).catch(function(){ return caches.match('index.html'); }));
    return;
  }
  e.respondWith(fetch(e.request).catch(function(){ return caches.match(e.request); }));
});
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
  e.waitUntil(clients.openWindow('index.html?v=2026'));
});
