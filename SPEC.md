# BecaRadar — Especificación del MVP

## Objetivo
Que un estudiante encuentre becas que le sirven y no se le pase ninguna fecha de cierre.

## Usuario
Estudiante universitario o recién graduado en Colombia/Latinoamérica, con poco tiempo.

## Fases (en este orden, una a la vez)

### Fase 1 — Lista de becas
- Pantalla principal con tarjetas: nombre, país, nivel (pregrado/maestría/etc.), fecha de cierre.
- Datos leídos de `assets/becas.json` (10–20 becas de ejemplo).
- Ordenadas por fecha de cierre más próxima.

### Fase 2 — Detalle
- Al tocar una tarjeta: descripción, requisitos, beneficios, enlace oficial (abre el navegador).

### Fase 3 — Filtros y búsqueda
- Buscar por nombre.
- Filtrar por país, nivel y área de estudio.

### Fase 4 — Favoritas
- Botón de corazón para guardar becas.
- Pestaña "Mis becas" con las guardadas (se conservan al cerrar la app).

### Fase 5 — Checklist de postulación
- En cada beca guardada, lista de requisitos para marcar como hechos (ej. "Certificado de notas ✔").
- Barra de progreso.

## Fuera del MVP (después)
- Notificaciones de fecha de cierre
- Inicio de sesión / cuentas
- Servidor o base de datos en la nube
- Ayuda con IA para redactar ensayos

## Modelo de datos (Beca)
id, nombre, pais, nivel, area, fechaCierre, descripcion, requisitos (lista), beneficios, enlace

## Diseño
Limpio, colores claros, tarjetas redondeadas, fácil de leer en celular.
