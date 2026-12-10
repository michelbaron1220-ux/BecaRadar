# BecaRadar — Especificación del MVP (versión 2: datos reales y perfil)

## Objetivo
Que un estudiante encuentre becas **reales y vigentes** que encajen con su perfil, y no se le pase ninguna fecha de cierre.

## Usuario
Estudiante (bachiller, pregrado o posgrado) en Colombia o Latinoamérica, con poco tiempo.

## Principios
- Nada de datos de ejemplo: todas las becas y cursos son convocatorias reales.
- La app **no visita páginas web** por su cuenta: solo descarga un archivo JSON ya preparado.
- Fuentes: además de las de datos abiertos, el usuario decidió (dic. 2026) leer también páginas web públicas
  de convocatorias. Reglas: respetar su robots.txt, 1 visita al día con pausas, mostrar un resumen corto y
  siempre el enlace a la fuente u oficial. Fase de prueba (sin revisión legal todavía).
- El perfil de la persona se guarda **solo en el celular** (no hay cuentas ni servidor propio).
- Cada beca muestra su enlace oficial y el aviso:
  > "Verifica fechas y requisitos en la página oficial antes de postularte."

---

## Arquitectura

```
Fuentes ──► Recolector (GitHub Actions, 1 vez al día) ──► becas.json + página web (GitHub Pages) ──► App Android y PWA
```

1. **Recolector**: un programa corto en Python (solo con la librería estándar) dentro de la carpeta
   `recolector/` de este mismo repositorio. Descarga cada fuente, la convierte al formato de "Beca",
   quita duplicadas y vencidas, y escribe `becas.json`.
2. **Automatización**: GitHub Actions lo ejecuta todos los días a una hora fija (cron).
3. **Publicación**: el `becas.json` se publica en GitHub Pages (una dirección web fija).
4. **App**: al abrirse, descarga `becas.json`, guarda una copia en el celular y la usa si no hay internet.

**Costo:** 0 USD si el repositorio es público (GitHub Actions y GitHub Pages son gratis para repos públicos).
**Requiere:** una cuenta de GitHub (pedir permiso antes de crear/usar el repositorio y Pages).

**Ventajas:** gratis; sin servidor que mantener; la app es simple y rápida; las fuentes reciben
1 visita al día (no 1 por cada usuario); si una fuente falla, la app sigue con el último archivo bueno.
**Desventajas:** los datos se actualizan una vez al día (no al instante); si una fuente cambia su
formato, el recolector falla hasta que se ajuste; el repositorio y el JSON son públicos; la
clasificación por nivel/área se hace con palabras clave y puede equivocarse.

---

## Fuentes

| # | Fuente | Tipo de acceso | ¿Permite lectura automática? | Decisión |
|---|--------|----------------|------------------------------|----------|
| 1 | **Boletín de Oferta Internacional – Bogotá** (Datos Abiertos Bogotá, Alcaldía Mayor) | API de datos abiertos (CKAN) + archivo Excel mensual | Sí: licencia CC BY-SA 4.0 (hay que citar la fuente y compartir igual) | **Fuente inicial (Fase 1)** |
| 2 | **Catálogo Erasmus Mundus** (EACEA, Unión Europea) | RSS (solo los 30 programas más recientes, sin más páginas) | Sí: la página del catálogo remite al aviso legal de la Comisión Europea, CC BY 4.0 (citar y señalar cambios) | **En uso desde la Fase 3** (1 visita al día) |
| 3 | **datos.gov.co** (portal nacional de datos abiertos) | API (Socrata) | Sí (CC BY-SA 4.0) | Revisada: los conjuntos de ICETEX son estadísticas de beneficiarios pasados, no convocatorias abiertas. No sirve por ahora |
| 4 | **Becas OEA** | Solo página web | Dudoso: permite uso educativo no comercial citando a la OEA, pero se reserva negar permiso | No usar sin permiso escrito |
| 5 | **ICETEX** | Solo página web | **No**: sus términos prohíben reproducir o copiar contenidos sin autorización | No usar automáticamente (sí se puede mostrar su enlace si aparece en otra fuente) |

| 6 | **Boletín de Oferta Internacional – página web** (bogota.gov.co, sección Educación) | Página web con listado (≈14 páginas) y una página por convocatoria (trae fecha de cierre, categoría, requisitos y URL oficial) | robots.txt lo permite | En uso: becas de muchos países y cursos (Santander, British Council, CAF, FAO…) |
| 7 | **Noticias de la Alcaldía de Bogotá** (bogota.gov.co, etiquetas "becas", "jovenes-la-e", "cursos-gratuitos", "cursos") | Páginas web de noticias (texto libre) | robots.txt lo permite | En uso: pregrado (Jóvenes a la E, becas por localidad o puntaje) y cursos locales (SENA, etc.). Sin fecha clara → se muestra 45 días |
| 8 | colombia.com (sección becas) | Página web | robots.txt lo permite | Descartada: casi no publica desde mayo de 2026 |

Créditos obligatorios en la app (pantalla "Acerca de" o pie de la lista): nombre de cada fuente y su licencia.

**Limitaciones de la fuente 1:** mezcla becas con otras convocatorias (subvenciones, premios, cursos), se actualiza
aprox. una vez al mes, y su columna "Fecha" puede no ser la fecha de cierre. El recolector filtra por tipo
"Becas" y, si no hay fecha de cierre clara, la app muestra "Fecha: ver página oficial".

---

## Modelo de datos

### Beca (lo que trae `becas.json`)
id, tipo ("beca" o "curso"), nombre, descripcion, pais (lista; "Virtual" para cursos en línea), nivel (lista: bachiller/pregrado/posgrado), area (lista), objetivo (lista),
fechaCierre (AAAA-MM-DD, puede estar vacía), fechaCierreTexto (texto original de la fuente, ej. "Según programa"), fechaPublicacion, requisitos (lista, puede estar vacía), beneficios,
enlace (oficial), fuente, licenciaFuente; y solo en fuentes web: articulo (página de donde salió),
localidades (lista; vacía = toda la ciudad), puntajeMinimo (Saber 11; 0 = no dice), edadMaxima (0 = no dice),
estratos (lista). Estas condiciones se detectan con palabras clave y pueden equivocarse.

Encabezado del archivo: fechaActualizacion, version, lista de fuentes usadas.

### Perfil (guardado solo en el celular)
carrera (texto), nivelEducativo (bachiller | pregrado | posgrado), objetivo (estudiar en el exterior |
financiar la matrícula | investigación | otro), pais; opcionales: localidad de Bogotá y puntaje Saber 11
(sirven para ordenar: suben las que cumples y bajan las que no).

---

## Fases (en este orden, una a la vez; cada una se prueba en el emulador antes de seguir)

### Fase 1 — Perfil y lista de becas reales (una sola fuente)
Se divide en pasos pequeños:
- **1A Recolector:** script que lee la fuente 1 y genera `becas.json`; GitHub Actions lo ejecuta a diario y lo publica en GitHub Pages.
- **1B Perfil (onboarding):** la primera vez que se abre la app, una pantalla pide carrera, nivel, objetivo y país. Se guarda en el celular y no vuelve a aparecer (se puede editar desde la lista).
- **1C Lista:** la app descarga `becas.json`, guarda copia local y muestra tarjetas (nombre, país, nivel, fecha de cierre o "ver página oficial"). Primero las que más coinciden con el perfil; luego por fecha de cierre más próxima. Muestra la fecha de la última actualización y un mensaje claro si no hay internet.

### Fase 2 — Detalle
- Al tocar una tarjeta: descripción, requisitos, beneficios, fuente, **botón al enlace oficial** (abre el navegador) y el **aviso de verificar fechas y requisitos**.

### Fase 3 — Búsqueda y filtros (+ segunda fuente)
- Buscar por nombre; filtrar por país, nivel y área.
- Agregar la fuente 2 (Erasmus Mundus) al recolector si se confirman sus términos.

### Fase 4 — Favoritas
- Botón de corazón; pestaña "Mis becas" con las guardadas (se conservan al cerrar la app).

### Fase 5 — Checklist de postulación
- En cada beca guardada, requisitos para marcar como hechos y una barra de progreso.
- Si la beca no trae requisitos, la persona puede escribir los suyos.

### Fase 6 — Pregrado y cursos (más fuentes)
- Fuentes 6 y 7 en el recolector; cada convocatoria dice si es beca o curso.
- Pestañas abajo: Becas, Pregrado, Cursos y Mis becas.
- Perfil con localidad y puntaje Saber 11 opcionales; el detalle muestra las condiciones detectadas.

### Fase 7 — PWA (versión web instalable)
- Carpeta `web/` (HTML, CSS y JavaScript sin librerías): mismas pantallas que la app (perfil, Becas, Pregrado,
  Cursos, Mis becas, detalle, checklist). Perfil, favoritas y checklist se guardan solo en el navegador (localStorage).
- Se publica en GitHub Pages junto a becas.json: https://michelbaron1220-ux.github.io/BecaRadar/
- Instalar: iPhone → Safari, Compartir, "Agregar a pantalla de inicio"; Android → botón "Instalar".
- Funciona sin internet con la última copia (service worker `sw.js` + copia de becas.json).

---

## Fuera del MVP (después)
- Notificaciones de fecha de cierre
- Inicio de sesión / cuentas
- Servidor o base de datos en la nube propios
- Ayuda con IA para redactar ensayos

## Diseño
Limpio, colores claros, tarjetas redondeadas, fácil de leer en celular.
- Logo: robot naranja con pantalla morada y antena de radar (archivo original del usuario: `BecaRadar_Logo_B.png`).
  En la app: `logo_completo` (encabezado), `logo_cabeza` (bienvenida y mensajes vacíos) e ícono adaptable con fondo crema.
- Colores: naranja #FF5A1F (principal), morado #5425A8 (acento), lavanda #A78BFA, durazno #FFE9DB, lila #EFE7FC,
  crema #FFF9F4 (fondo), tinta #2A1B47 (texto). Modo oscuro incluido. Sin colores automáticos de Android 12+.
- Letra: Nunito (licencia OFL, en `licencias/`). Íconos: Material Icons (core).
- Estilo: tarjetas blancas muy redondeadas, etiquetas de color (nivel morado, país naranja), filtros en píldora,
  resumen "Becas para ti / Guardadas" arriba de la lista.

## Permisos y librerías (pedir aprobación antes)
- Permiso de Internet en la app (Fase 1C).
- Cuenta/repositorio de GitHub, GitHub Actions y GitHub Pages (Fase 1A).
- Librerías: Navigation Compose (Fase 2) y DataStore para el perfil/favoritas (Fase 1B). Para descargar y leer el JSON se usarán herramientas que ya vienen con Android, sin librerías nuevas.
