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
- Solo fuentes cuyos términos permitan lectura automática (ver tabla en `SPEC.md`).
- Perfil y favoritas: guardados solo en el celular (DataStore, previa aprobación).
- Navegación: Navigation Compose (previa aprobación, Fase 2)
- Cada beca muestra su enlace oficial y el aviso "Verifica fechas y requisitos en la página oficial antes de postularte."

## Plan por fases (una a la vez; esperar prueba en el emulador antes de seguir)
1. Perfil + lista de becas reales (una fuente): 1A recolector y JSON publicado · 1B pantalla de perfil · 1C lista ordenada por perfil
2. Detalle de beca (enlace oficial + aviso)
3. Búsqueda y filtros (+ segunda fuente: Erasmus Mundus, si se confirman sus términos)
4. Favoritas ("Mis becas")
5. Checklist de postulación con barra de progreso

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
- Fase actual: 1A (recolector)
- Hecho: proyecto creado en Android Studio; SPEC.md v2 aprobado (datos reales + perfil);
  `recolector/recolector.py` funciona en local con la fuente de Bogotá (genera `recolector/salida/becas.json`).
- Pendiente 1A: la fuente de Bogotá trae muy pocas becas vigentes (4 en dic-2026) → decidir si se adelanta otra fuente;
  luego GitHub (repo, Actions, Pages) con permiso del usuario.
