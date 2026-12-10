# BecaRadar — instrucciones para Claude Code

## Qué es
App Android que ayuda a estudiantes (bachiller, pregrado, posgrado) de Colombia y Latinoamérica a encontrar
**becas reales** según su perfil y a organizar su postulación. Sin datos de ejemplo.
El plan completo (fuentes, modelo de datos, fases) está en `SPEC.md`. Léelo antes de cada tarea.

## Tecnología
- Kotlin + Jetpack Compose + Material 3
- Arquitectura sencilla: `ui/` (pantallas), `data/` (modelos y repositorio), `viewmodel/`
- Datos: la app descarga `becas.json` publicado en GitHub Pages y guarda una copia local. La app **nunca** visita páginas web de las fuentes.
- Recolector: script Python (solo librería estándar) en `recolector/`, ejecutado a diario por GitHub Actions.
- Fuentes: datos abiertos y, por decisión del usuario, páginas web públicas respetando robots.txt (ver tabla en `SPEC.md`).
- Perfil y favoritas: guardados solo en el celular (DataStore, previa aprobación).
- Navegación: Navigation Compose (previa aprobación, Fase 2)
- Cada beca muestra su enlace oficial y el aviso "Verifica fechas y requisitos en la página oficial antes de postularte."

## Plan por fases (una a la vez; esperar prueba en el emulador antes de seguir)
1. Perfil + lista de becas reales (una fuente): 1A recolector y JSON publicado · 1B pantalla de perfil · 1C lista ordenada por perfil
2. Detalle de beca (enlace oficial + aviso)
3. Búsqueda y filtros (+ segunda fuente: Erasmus Mundus, si se confirman sus términos)
4. Favoritas ("Mis becas")
5. Checklist de postulación con barra de progreso
6. Pregrado y cursos (fuentes web de bogota.gov.co, pestañas nuevas, localidad y puntaje en el perfil)
7. PWA en GitHub Pages

## Reglas de trabajo
1. Haz SOLO la tarea que te pido. No agregues funciones que no estén en SPEC.md.
2. Antes de escribir código, muéstrame un plan corto (máx. 5 puntos).
3. No instales librerías nuevas ni crees cuentas o servicios sin preguntarme.
4. Después de cada cambio, compila con `./gradlew assembleDebug` y corrige los errores tú mismo.
5. Código simple y legible; comentarios y textos de la app en español.
6. Al terminar, dime en 3 líneas qué cambiaste y qué debo probar en el emulador.
7. Respuestas cortas y en lenguaje sencillo (soy principiante): no me expliques el código línea por línea salvo que lo pida.

## Estado actual
(Actualiza esta sección al terminar cada fase)
- Fase actual: Fases 6 (pregrado y cursos) y 7 (PWA) hechas; falta que el usuario las pruebe (tiene iPhone: usa la PWA).
- Hecho: proyecto creado; SPEC.md v2 aprobado; Fase 1A terminada: el recolector corre a diario en GitHub Actions
  y publica https://michelbaron1220-ux.github.io/BecaRadar/becas.json (repo público michelbaron1220-ux/BecaRadar, rama main).
- Fase 1B terminada y probada en el emulador: formulario de perfil guardado con DataStore + PerfilViewModel;
  `PerfilGuardadoScreen` es temporal (la reemplaza la lista en 1C).
- Fase 1C terminada y probada: `ListaBecasScreen` descarga becas.json (HttpURLConnection + org.json, sin librerías),
  guarda copia en filesDir y ordena con `ordenarPorPerfil`. Pendiente menor: varias becas salen con país "No indicado"
  (la fuente no trae columna de país; el recolector lo adivina por palabras clave).
- Fase 2 terminada y probada: `DetalleBecaScreen` (aviso, enlace oficial con LocalUriHandler, fuente y licencia);
  navegación con Navigation Compose 2.9.0, rutas "lista" y "detalle/{id}" en `MainActivity.NavegacionBecas`.
  Textos compartidos en `ui/Textos.kt`.
- Fase 3 terminada y probada: búsqueda por nombre y filtros país/nivel/área (`data/Filtros.kt`, `MenuFiltro` en
  ListaBecasScreen). Recolector con 2 fuentes: Bogotá (4 vigentes) + Erasmus Mundus RSS (solo los 30 más recientes,
  1 visita/día; el servidor responde 429 si se le pide mucho → el recolector reintenta). Ids estables ("bog-"/"em-" + hash),
  necesarios para guardar favoritas.
- Fase 4 terminada y probada: favoritas (set de ids en DataStore "favoritas", `FavoritasViewModel`), corazón ♡/♥
  (`ui/Componentes.kt`: TarjetaBeca + BotonFavorita), pestañas abajo "Becas"/"Mis becas" (rutas "lista"/"misbecas"),
  aviso y botón para quitar favoritas que ya no vienen en becas.json. Íconos con símbolos de texto (sin librería de íconos).
- Fase 5 terminada y probada: checklist por beca guardada (DataStore "checklist", clave "beca_<id>" con JSON de tareas;
  si no existe, usa los requisitos de la beca), `ChecklistViewModel`, `ui/ChecklistSeccion.kt` con barra de progreso,
  mostrado en el detalle solo si la beca es favorita. Al quitar una favorita su checklist se conserva.
- Estética terminada y aprobada en el emulador: tema de marca en `ui/theme/` (Color.kt, Theme.kt, Type.kt con Nunito y Formas), logo e ícono
  desde el PNG del usuario, Material Icons core 1.7.8, piezas compartidas en `ui/Componentes.kt`. Ver "Diseño" en SPEC.md.
- Fase 6: recolector con 4 fuentes (+ boletín web y noticias de bogota.gov.co; historial = becas.json publicado ayer),
  campo "tipo" y condiciones (localidades, puntajeMinimo, edadMaxima, estratos); `Seccion` en data/Filtros.kt.
- Fase 7: PWA en `web/` (index.html, estilos.css, app.js, sw.js, manifest), copiada a GitHub Pages por el workflow.
  Al cambiar reglas del recolector, subir VERSION_CLASIFICACION (si no, reutiliza lo clasificado ayer).
- Pendiente conocido: países "No indicado" en becas de Bogotá (mejorar palabras clave del recolector).
