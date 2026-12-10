// "Service worker": guarda los archivos de la página para que abra rápido y funcione sin internet.
const CACHE = "becaradar-v1";
const ARCHIVOS = [
  "./", "index.html", "estilos.css", "app.js", "manifest.webmanifest",
  "img/logo_cabeza.png", "img/logo_completo.png",
  "iconos/icono-192.png", "iconos/apple-touch-icon.png", "iconos/favicon-32.png",
  "fuentes/nunito_regular.ttf", "fuentes/nunito_semibold.ttf", "fuentes/nunito_extrabold.ttf",
];

self.addEventListener("install", (evento) => {
  evento.waitUntil(caches.open(CACHE).then((c) => c.addAll(ARCHIVOS)).then(() => self.skipWaiting()));
});

self.addEventListener("activate", (evento) => {
  // Borra copias de versiones anteriores.
  evento.waitUntil(
    caches.keys()
      .then((nombres) => Promise.all(nombres.filter((n) => n !== CACHE).map((n) => caches.delete(n))))
      .then(() => self.clients.claim())
  );
});

self.addEventListener("fetch", (evento) => {
  const url = new URL(evento.request.url);
  if (evento.request.method !== "GET" || url.origin !== location.origin) return;
  // becas.json lo maneja app.js (descarga y copia propia): aquí no se toca.
  if (url.pathname.endsWith("becas.json")) return;
  // Resto: responde con la copia guardada y la actualiza en segundo plano.
  evento.respondWith(
    caches.open(CACHE).then((cache) =>
      cache.match(evento.request).then((guardada) => {
        const deRed = fetch(evento.request)
          .then((respuesta) => {
            if (respuesta.ok) cache.put(evento.request, respuesta.clone());
            return respuesta;
          })
          .catch(() => guardada);
        return guardada || deRed;
      })
    )
  );
});
