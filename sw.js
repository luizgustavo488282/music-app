const CACHE_NAME = 'metrolist-pro-cache';

self.addEventListener('install', (e) => self.skipWaiting());
self.addEventListener('activate', (e) => e.waitUntil(clients.claim()));

self.addEventListener('fetch', (event) => {
    // Intercepta e toca as faixas de cache mesmo em modo avião total
    if (event.request.url.includes('stream_id') || event.request.url.includes('action=list')) {
        event.respondWith(
            caches.match(event.request).then((response) => {
                return response || fetch(event.request);
            })
        );
    }
});