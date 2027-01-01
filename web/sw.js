const CACHE = 'bu-mega-catalog-photo-v1';
const ASSETS = ['./index.html', './app.js', './style.css', './menu.json', './manifest.webmanifest', './icon.svg'];
const URLS = ASSETS.map(path => new URL(path, self.location.href).href);
const MENU = new URL('./menu.json', self.location.href).href;

self.addEventListener('install', event => {
  event.waitUntil(caches.open(CACHE).then(cache => cache.addAll(ASSETS)));
});
self.addEventListener('activate', event => {
  event.waitUntil((async () => {
    const keys = await caches.keys();
    await Promise.all(keys.filter(key => key.startsWith('bu-mega-') && key !== CACHE)
      .map(key => caches.delete(key)));
    await self.clients.claim();
  })());
});
self.addEventListener('fetch', event => {
  const request = event.request;
  if (request.method !== 'GET' || new URL(request.url).origin !== self.location.origin) return;
  if (request.mode === 'navigate' || request.url === MENU) {
    event.respondWith((async () => {
      const cache = await caches.open(CACHE);
      try {
        const response = await fetch(request);
        if (!response.ok) throw new Error('Network response unavailable');
        if (request.url === MENU) await cache.put(request, response.clone());
        return response;
      } catch {
        return await cache.match(request.url === MENU ? MENU : './index.html') || Response.error();
      }
    })());
  } else if (URLS.includes(request.url)) {
    event.respondWith(caches.match(request).then(response => response || fetch(request)));
  }
});
