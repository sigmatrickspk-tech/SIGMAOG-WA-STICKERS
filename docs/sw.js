const STATIC_CACHE = "sigmaog-static-v2";
const RUNTIME_CACHE = "sigmaog-runtime-v2";

const PRECACHE_ASSETS = [
  "./",
  "./index.html",
  "./styles.css",
  "./app.js",
  "./assets/ic_sigmaog_icon_art_1795769901077.jpg",
  "./assets/img_hero_banner_1795769905108.jpg",
  "./assets/img_pack_chai_vibes_1795769906084.jpg",
  "./assets/img_pack_sigma_roast_1795769907118.jpg",
  "./assets/img_pack_street_hype_1795769905113.jpg",
  "./assets/meme_biryani_boss_1795778997048.jpg",
  "./assets/meme_chai_uncle_1795778960553.jpg",
  "./assets/meme_cricket_hype_1795778964339.jpg",
  "./assets/meme_laughing_roast_1795778959721.jpg",
  "./assets/meme_paisa_barbaad_1795779026934.jpg",
  "./assets/meme_sad_moye_1795778958472.jpg",
  "./assets/meme_shocked_bro_1795778955452.jpg",
  "./assets/meme_smug_sigma_1795778957265.jpg",
  "./assets/sigmaog_creator_avatar.jpg"
];

self.addEventListener("install", (event) => {
  event.waitUntil(
    caches.open(STATIC_CACHE).then((cache) =>
      Promise.allSettled(
        PRECACHE_ASSETS.map((url) =>
          cache.add(new Request(url, { cache: "reload" }))
        )
      )
    ).then(() => self.skipWaiting())
  );
});

self.addEventListener("activate", (event) => {
  event.waitUntil(
    caches.keys().then((keys) =>
      Promise.all(
        keys
          .filter((key) => key !== STATIC_CACHE && key !== RUNTIME_CACHE)
          .map((key) => caches.delete(key))
      )
    ).then(() => self.clients.claim())
  );
});

self.addEventListener("fetch", (event) => {
  const req = event.request;
  if (req.method !== "GET") return;

  const url = new URL(req.url);

  // Never intercept direct .apk binary downloads
  if (url.pathname.toLowerCase().endsWith(".apk")) return;

  // Network-first with Cache fallback for HTML navigations
  if (req.mode === "navigate" || req.destination === "document") {
    event.respondWith(
      fetch(req)
        .then((res) => {
          if (res && res.ok) {
            const copy = res.clone();
            caches.open(STATIC_CACHE).then((cache) => cache.put("./index.html", copy));
          }
          return res;
        })
        .catch(() =>
          caches.match(req).then((hit) => hit || caches.match("./index.html"))
        )
    );
    return;
  }

  // Network-first with runtime cache fallback for GitHub Release metadata
  if (url.hostname === "api.github.com") {
    event.respondWith(
      fetch(req)
        .then((res) => {
          if (res && res.ok) {
            const copy = res.clone();
            caches.open(RUNTIME_CACHE).then((cache) => cache.put(req, copy));
          }
          return res;
        })
        .catch(() => caches.match(req))
    );
    return;
  }

  // Stale-while-revalidate for same-origin static assets & offline sticker gallery images
  if (url.origin === self.location.origin) {
    event.respondWith(
      caches.match(req).then((cached) => {
        const networkFetch = fetch(req)
          .then((res) => {
            if (res && res.ok) {
              const copy = res.clone();
              caches.open(STATIC_CACHE).then((cache) => cache.put(req, copy));
            }
            return res;
          })
          .catch(() => cached);

        return cached || networkFetch;
      })
    );
  }
});
