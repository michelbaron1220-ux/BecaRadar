# BecaRadar — instrucciones para Claude Code

## Qué es
App Android que ayuda a estudiantes a encontrar becas y organizar su postulación.
El plan completo está en `SPEC.md`. Léelo antes de cada tarea.

## Tecnología
- Kotlin + Jetpack Compose + Material 3
- Arquitectura sencilla: `ui/` (pantallas), `data/` (modelos y repositorio), `viewmodel/`
- Datos iniciales: archivo JSON local en `assets/becas.json` (sin servidor en el MVP)
- Guardado local: DataStore o Room solo cuando se necesite
- Navegación: Navigation Compose

## Reglas de trabajo
1. Haz SOLO la tarea que te pido. No agregues funciones que no estén en SPEC.md.
2. Antes de escribir código, muéstrame un plan corto (máx. 5 puntos).
3. No instales librerías nuevas sin preguntarme.
4. Después de cada cambio, compila con `./gradlew assembleDebug` y corrige los errores tú mismo.
5. Código simple y legible; comentarios y textos de la app en español.
6. Al terminar, dime en 3 líneas qué cambiaste y qué debo probar en el emulador.
7. Respuestas cortas: no me expliques el código línea por línea salvo que lo pida.

## Estado actual
(Actualiza esta sección al terminar cada fase)
- Fase actual: 1
- Hecho: proyecto creado en Android Studio
