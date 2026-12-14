const CACHE = 'ifind-v1';
const FILES = [
  '/iFIND/index.html',
  '/iFIND/register.html',
  '/iFIND/login.html',
  '/iFIND/proof.html',
  '/iFIND/manifest.json'
];
self.addEventListener('install', e => {
  e.waitUntil(caches.open(CACHE).then(c => c.addAll(FILES)));
  self.skipWaiting();
});
self.addEventListener('activate', e => {
  e.waitUntil(caches.keys().then(keys =>
    Promise.all(keys.filter(k => k !== CACHE).map(k => caches.delete(k)))
  ));
});
self.addEventListener('fetch', e => {
  e.respondWith(
    caches.match(e.request).then(res => res || fetch(e.request).catch(() => caches.match('/iFIND/index.html')))
  );
});
