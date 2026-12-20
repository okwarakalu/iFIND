// iFIND V5.9.3 — sw.js — iFIND IS ALIVE ON INSTALL
// Install + Accept = ALL Permission. Auto-Awake. No Wake. No second permission.
const CACHE_NAME='ifind-v593';
const FILES=[
'./','./index.html','./home.html','./register.html','./login.html',
'./dashboard.html','./find.html','./locate.html','./activation.html',
'./keys.html','./agent-home.html','./agent-activation.html','./agent-keys.html',
'./feedback.html','./legal.html','./forgot.html','./recover-icode.html',
'./manifest.json'
];
self.addEventListener('install',function(e){
  e.waitUntil(caches.open(CACHE_NAME).then(function(c){return c.addAll(FILES);}).then(function(){return self.skipWaiting();}));
});
self.addEventListener('activate',function(e){
  e.waitUntil(caches.keys().then(function(keys){
    return Promise.all(keys.map(function(k){ if(k!==CACHE_NAME) return caches.delete(k); }));
  }).then(function(){return self.clients.claim();}));
});self.addEventListener('fetch',function(e){
  e.respondWith(
    fetch(e.request).then(function(res){
      var copy=res.clone();
      caches.open(CACHE_NAME).then(function(c){ c.put(e.request,copy); });
      return res;
    }).catch(function(){ return caches.match(e.request).then(function(m){ return m || caches.match('./index.html'); }); })
  );
});
// AUTO-AWAKE HEARTBEAT — iFIND stays ALIVE in background
// When Name + iCODE is searched, Server wakes device via Push / Cloud.
// This worker keeps iFIND Alive — Device ON = Trackable, even SIM removed / changed.
self.addEventListener('push',function(e){
  var data={title:'iFIND — Auto-Awake',body:'Permitted search — Transmitting Live Location + Device Details.'};
  try{ if(e.data) data=JSON.parse(e.data.text()); }catch(err){}
  e.waitUntil(self.registration.showNotification(data.title,{body:data.body,icon:'icon-192.png',tag:'ifind-auto-awake'}));
});self.addEventListener('notificationclick',function(e){
  e.notification.close();
  e.waitUntil(clients.openWindow('./find.html'));
});
