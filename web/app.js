// BecaRadar web (PWA). Hace lo mismo que la app Android, sin librerías:
// perfil, pestañas Becas/Pregrado/Cursos/Mis becas, búsqueda, filtros, detalle y checklist.
// Todo lo de la persona (perfil, favoritas, checklist) se guarda solo en este navegador (localStorage).
"use strict";

// ------------------------------------------------------------------ textos y listas fijas

const AVISO_VERIFICAR = "Verifica fechas y requisitos en la página oficial antes de postularte.";

const NIVELES = [
  { clave: "bachiller", etiqueta: "Bachiller" },
  { clave: "pregrado", etiqueta: "Pregrado" },
  { clave: "posgrado", etiqueta: "Posgrado" },
];
const OBJETIVOS = [
  { clave: "estudiar_exterior", etiqueta: "Estudiar en el exterior" },
  { clave: "financiar_matricula", etiqueta: "Financiar la matrícula" },
  { clave: "investigacion", etiqueta: "Investigación" },
  { clave: "otro", etiqueta: "Otro" },
];
const LOCALIDADES = [
  "Usaquén", "Chapinero", "Santa Fe", "San Cristóbal", "Usme", "Tunjuelito", "Bosa", "Kennedy",
  "Fontibón", "Engativá", "Suba", "Barrios Unidos", "Teusaquillo", "Los Mártires", "Antonio Nariño",
  "Puente Aranda", "La Candelaria", "Rafael Uribe Uribe", "Ciudad Bolívar", "Sumapaz",
];

// Pestañas de la lista (igual que "Seccion" en la app Android).
const SECCIONES = {
  becas: {
    titulo: "Becas", saludo: "¡Hola! Estas becas son para ti", contador: "Becas para ti",
    vacio: "Por ahora no hay becas vigentes. Vuelve a revisar pronto.",
    incluye: (b) => !esCurso(b) && (!esPregrado(b) || b.nivel.includes("posgrado")),
  },
  pregrado: {
    titulo: "Pregrado", saludo: "Becas para estudiar tu carrera", contador: "De pregrado",
    vacio: "Por ahora no hay becas de pregrado abiertas. Suelen abrir varias veces al año (ej. Jóvenes a la E).",
    incluye: (b) => esPregrado(b),
  },
  cursos: {
    titulo: "Cursos", saludo: "Cursos gratis para aprender algo nuevo", contador: "Cursos",
    vacio: "Por ahora no hay cursos abiertos. Vuelve a revisar pronto.",
    incluye: (b) => esCurso(b),
  },
};

// Íconos (Material Icons, licencia Apache 2.0) dibujados con SVG.
const ICONOS = {
  becas: "M10 20v-6h4v6h5v-8h3L12 3 2 12h3v8z",
  pregrado: "M12 17.27L18.18 21l-1.64-7.03L22 9.24l-7.19-.61L12 2 9.19 8.63 2 9.24l5.46 4.73L5.82 21z",
  cursos: "M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25zM20.71 7.04a1 1 0 000-1.41l-2.34-2.34a1 1 0 00-1.41 0l-1.83 1.83 3.75 3.75 1.83-1.83z",
  corazon: "M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5 2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09C13.09 3.81 14.76 3 16.5 3 19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54L12 21.35z",
  corazonVacio: "M16.5 3c-1.74 0-3.41.81-4.5 2.09C10.91 3.81 9.24 3 7.5 3 4.42 3 2 5.42 2 8.5c0 3.78 3.4 6.86 8.55 11.54L12 21.35l1.45-1.32C18.6 15.36 22 12.28 22 8.5 22 5.42 19.58 3 16.5 3zm-4.4 15.55l-.1.1-.1-.1C7.14 14.24 4 11.39 4 8.5 4 6.5 5.5 5 7.5 5c1.54 0 3.04.99 3.57 2.36h1.87C13.46 5.99 14.96 5 16.5 5c2 0 3.5 1.5 3.5 3.5 0 2.89-3.14 5.74-7.9 10.05z",
  persona: "M12 12c2.21 0 4-1.79 4-4s-1.79-4-4-4-4 1.79-4 4 1.79 4 4 4zm0 2c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z",
  atras: "M20 11H7.83l5.59-5.59L12 4l-8 8 8 8 1.41-1.41L7.83 13H20v-2z",
  adelante: "M12 4l-1.41 1.41L16.17 11H4v2h12.17l-5.58 5.59L12 20l8-8z",
  calendario: "M9 11H7v2h2v-2zm4 0h-2v2h2v-2zm4 0h-2v2h2v-2zm2-7h-1V2h-2v2H8V2H6v2H5c-1.11 0-2 .9-2 2v14a2 2 0 002 2h14c1.1 0 2-.9 2-2V6c0-1.1-.9-2-2-2zm0 16H5V9h14v11z",
  info: "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm1 15h-2v-6h2v6zm0-8h-2V7h2v2z",
  buscar: "M15.5 14h-.79l-.28-.27A6.47 6.47 0 0016 9.5 6.5 6.5 0 109.5 16c1.61 0 3.09-.59 4.23-1.57l.27.28v.79l5 4.99L20.49 19l-4.99-5zm-6 0C7.01 14 5 11.99 5 9.5S7.01 5 9.5 5 14 7.01 14 9.5 11.99 14 9.5 14z",
  borrar: "M6 19c0 1.1.9 2 2 2h8c1.1 0 2-.9 2-2V7H6v12zM19 4h-3.5l-1-1h-5l-1 1H5v2h14V4z",
  mas: "M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z",
  listo: "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm-2 15l-5-5 1.41-1.41L10 14.17l7.59-7.59L19 8l-9 9z",
};

function icono(nombre, clase = "icono") {
  return `<svg class="${clase}" viewBox="0 0 24 24" aria-hidden="true"><path d="${ICONOS[nombre]}"/></svg>`;
}

// ------------------------------------------------------------------ ayudas

// Evita que el texto de una beca se interprete como HTML.
function seguro(texto) {
  return String(texto ?? "").replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
}

// "Ingeniería" -> "ingenieria"
function sinTildes(texto) {
  return String(texto ?? "").normalize("NFD").replace(/\p{Mn}+/gu, "").toLowerCase();
}

const MESES = ["ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic"];

// "2026-12-10" -> "10 dic 2026"
function fechaLegible(fecha) {
  const [a, m, d] = String(fecha).split("-");
  const mes = Number(m);
  if (!a || !d || !(mes >= 1 && mes <= 12)) return fecha;
  return `${Number(d)} ${MESES[mes - 1]} ${a}`;
}

function textoFecha(b) {
  if (b.fechaCierre) return `Cierra: ${fechaLegible(b.fechaCierre)}`;
  if (b.fechaCierreTexto) return `Fecha: ${b.fechaCierreTexto}`;
  return "Fecha: ver página oficial";
}

const esCurso = (b) => b.tipo === "curso";
const esPregrado = (b) => !esCurso(b) && (b.nivel.includes("pregrado") || b.nivel.includes("bachiller"));

// ------------------------------------------------------------------ datos guardados en el navegador

const guardado = {
  leer(clave, siNo) {
    try {
      const valor = localStorage.getItem(clave);
      return valor === null ? siNo : JSON.parse(valor);
    } catch {
      return siNo;
    }
  },
  escribir(clave, valor) {
    try {
      localStorage.setItem(clave, JSON.stringify(valor));
    } catch {
      /* sin espacio o modo privado: se sigue sin guardar */
    }
  },
};

let perfil = guardado.leer("perfil", null);
let favoritas = new Set(guardado.leer("favoritas", []));
let datos = null;          // contenido de becas.json
let desdeCopia = false;    // true si no hubo internet y se usa la copia guardada
let estadoCarga = "cargando"; // cargando | listo | sindatos
const filtros = {};         // búsqueda y filtros de cada pestaña (se conservan al volver)

function alternarFavorita(id) {
  if (favoritas.has(id)) favoritas.delete(id);
  else favoritas.add(id);
  guardado.escribir("favoritas", [...favoritas]);
}

// Checklist de una beca: si no existe, se arma con sus requisitos.
function tareasDe(beca) {
  return guardado.leer("checklist_" + beca.id, null) ?? (beca.requisitos || []).map((texto) => ({ texto, hecha: false }));
}
function guardarTareas(beca, tareas) {
  guardado.escribir("checklist_" + beca.id, tareas);
}

// ------------------------------------------------------------------ descargar becas.json

async function cargarBecas() {
  estadoCarga = "cargando";
  mostrar();
  try {
    const respuesta = await fetch("becas.json", { cache: "no-cache" });
    if (!respuesta.ok) throw new Error("HTTP " + respuesta.status);
    const texto = await respuesta.text();
    datos = normalizar(JSON.parse(texto));
    desdeCopia = false;
    try { localStorage.setItem("becas_copia", texto); } catch { /* sin espacio */ }
  } catch {
    // Sin internet: usar la última copia guardada.
    const copia = localStorage.getItem("becas_copia");
    datos = copia ? normalizar(JSON.parse(copia)) : null;
    desdeCopia = true;
  }
  estadoCarga = datos ? "listo" : "sindatos";
  mostrar();
}

// Rellena los campos que falten (archivos viejos) para no tener que revisarlos en todas partes.
function normalizar(json) {
  json.becas = (json.becas || []).map((b) => ({
    tipo: "beca", pais: [], nivel: [], area: [], objetivo: [], requisitos: [], localidades: [],
    estratos: [], puntajeMinimo: 0, edadMaxima: 0, ...b,
  }));
  json.fuentes = json.fuentes || [];
  return json;
}

// ------------------------------------------------------------------ orden y filtros

// Puntos de coincidencia entre una beca y el perfil (igual que en la app Android).
function puntaje(b) {
  let puntos = 0;
  if (b.nivel.includes(perfil.nivel)) puntos += 3;
  if (b.objetivo.includes(perfil.objetivo)) puntos += 2;
  const texto = sinTildes(b.nombre + " " + b.descripcion);
  const palabras = sinTildes(perfil.carrera).split(/[ ,/]/).filter((p) => p.length >= 4);
  if (palabras.some((p) => texto.includes(p))) puntos += 2;
  if (b.localidades.length && perfil.localidad) puntos += b.localidades.includes(perfil.localidad) ? 3 : -5;
  if (b.puntajeMinimo > 0 && perfil.puntajeSaber > 0) puntos += perfil.puntajeSaber >= b.puntajeMinimo ? 2 : -5;
  return puntos;
}

function ordenarPorPerfil(becas) {
  return becas
    .map((b) => ({ b, p: puntaje(b) }))
    .sort((x, y) =>
      y.p - x.p ||
      (x.b.fechaCierre === "") - (y.b.fechaCierre === "") ||
      x.b.fechaCierre.localeCompare(y.b.fechaCierre) ||
      x.b.nombre.localeCompare(y.b.nombre))
    .map((x) => x.b);
}

function filtrar(becas, f) {
  const buscado = sinTildes(f.texto.trim());
  return becas.filter((b) =>
    (!buscado || sinTildes(b.nombre).includes(buscado)) &&
    (!f.pais || b.pais.includes(f.pais)) &&
    (!f.nivel || b.nivel.includes(f.nivel)) &&
    (!f.area || b.area.includes(f.area)));
}

const unicos = (lista) => [...new Set(lista)].sort((a, b) => a.localeCompare(b));

// ------------------------------------------------------------------ piezas de pantalla

function etiquetas(b) {
  const niveles = NIVELES.filter((n) => b.nivel.includes(n.clave))
    .map((n) => `<span class="etiqueta lila">${n.etiqueta}</span>`);
  const paises = b.pais.map((p) => `<span class="etiqueta durazno">${seguro(p)}</span>`);
  return `<div class="etiquetas">${niveles.join("")}${paises.join("")}</div>`;
}

function filaFecha(b) {
  return `<div class="fila mini suave"><span style="color:var(--naranja)">${icono("calendario", "icono chico")}</span>${seguro(textoFecha(b))}</div>`;
}

function botonFavorita(b) {
  const es = favoritas.has(b.id);
  return `<button class="boton-icono ${es ? "activo" : ""}" data-accion="favorita" data-id="${seguro(b.id)}"
    aria-label="${es ? "Quitar de Mis becas" : "Guardar en Mis becas"}">${icono(es ? "corazon" : "corazonVacio")}</button>`;
}

function tarjetaBeca(b) {
  return `<article class="tarjeta tarjeta-beca" data-accion="abrir" data-id="${seguro(b.id)}">
    <div class="crece pila" style="--g:10px">
      <h3>${seguro(b.nombre)}</h3>
      ${etiquetas(b)}
      ${filaFecha(b)}
    </div>
    ${botonFavorita(b)}
  </article>`;
}

function mensajeMascota(texto, boton = "", accion = "") {
  return `<div class="mensaje">
    <img src="img/logo_cabeza.png" alt="">
    <p>${texto}</p>
    ${boton ? `<button class="boton" data-accion="${accion}">${boton}</button>` : ""}
  </div>`;
}

// Ayuda para instalar: en iPhone no hay botón automático, hay que usar "Compartir".
let avisoInstalar = null;
window.addEventListener("beforeinstallprompt", (e) => {
  e.preventDefault();
  avisoInstalar = e;
  mostrar();
});
function ayudaInstalar() {
  const instalada = window.matchMedia("(display-mode: standalone)").matches || navigator.standalone;
  if (instalada || guardado.leer("ocultarInstalar", false)) return "";
  const iphone = /iphone|ipad|ipod/i.test(navigator.userAgent);
  if (!iphone && !avisoInstalar) return "";
  const texto = iphone
    ? "Instala BecaRadar: toca <b>Compartir</b> (el cuadro con la flecha) y luego <b>“Agregar a pantalla de inicio”</b>."
    : "Instala BecaRadar en tu celular para abrirla como una app.";
  return `<div class="aviso-lila fila" style="font-weight:600">
    <span class="crece">${texto}</span>
    ${avisoInstalar ? `<button class="boton-texto" data-accion="instalar">Instalar</button>` : ""}
    <button class="boton-texto" data-accion="ocultar-instalar" aria-label="Ocultar">✕</button>
  </div>`;
}

// ------------------------------------------------------------------ pantallas

function pantallaPerfil() {
  const actual = perfil || { carrera: "", nivel: "", objetivo: "", pais: "Colombia", localidad: "", puntajeSaber: 0 };
  const opciones = (lista, nombre, elegida) => lista.map((o) =>
    `<button type="button" class="opcion ${o.clave === elegida ? "elegida" : ""}" data-accion="opcion"
      data-campo="${nombre}" data-valor="${o.clave}" role="radio" aria-checked="${o.clave === elegida}">
      ${o.etiqueta}${o.clave === elegida ? icono("listo") : ""}</button>`).join("");
  return `<form id="formPerfil" class="pila">
    <div class="centro pila" style="margin-top:0">
      <img class="mascota" src="img/logo_cabeza.png" alt="">
      <h1>${perfil ? "Edita tu perfil" : "Te damos la bienvenida a BecaRadar"}</h1>
      <p class="suave">Cuéntanos sobre ti y te mostramos primero las becas que más te sirven.
        Tu perfil se guarda solo en este celular.</p>
    </div>
    ${ayudaInstalar()}
    <label class="campo"><span>Carrera o área de estudio</span>
      <input name="carrera" value="${seguro(actual.carrera)}" autocomplete="off" autocapitalize="sentences"></label>
    <h3>Nivel educativo</h3>
    <div>${opciones(NIVELES, "nivel", actual.nivel)}</div>
    <h3>¿Qué buscas?</h3>
    <div>${opciones(OBJETIVOS, "objetivo", actual.objetivo)}</div>
    <label class="campo"><span>País donde vives</span>
      <input name="pais" value="${seguro(actual.pais)}" autocomplete="country-name"></label>
    <h3>Opcional (para becas de Bogotá)</h3>
    <label class="campo"><span>Localidad de Bogotá donde vives</span>
      <select name="localidad">
        <option value="">No vivo en Bogotá / prefiero no decir</option>
        ${LOCALIDADES.map((l) => `<option ${l === actual.localidad ? "selected" : ""}>${l}</option>`).join("")}
      </select></label>
    <label class="campo"><span>Puntaje Saber 11 (si ya lo tienes)</span>
      <input name="puntajeSaber" inputmode="numeric" maxlength="3" value="${actual.puntajeSaber || ""}"></label>
    <input type="hidden" name="nivel" value="${actual.nivel}">
    <input type="hidden" name="objetivo" value="${actual.objetivo}">
    <button class="boton" type="submit" id="guardarPerfil">${perfil ? "Guardar cambios" : "Ver mis becas"}</button>
  </form>`;
}

function pantallaCargando() {
  return `<div class="mensaje"><div class="cargando" role="status" aria-label="Cargando"></div></div>`;
}

function pantallaLista(clave) {
  const seccion = SECCIONES[clave];
  const todas = datos.becas.filter(seccion.incluye);
  const f = (filtros[clave] ||= { texto: "", pais: "", nivel: "", area: "" });
  const selector = (nombre, etiqueta, opciones) => `
    <select data-filtro="${nombre}" class="${f[nombre] ? "elegido" : ""}" aria-label="${etiqueta}">
      <option value="">${etiqueta}</option>
      ${opciones.map(([valor, texto]) => `<option value="${seguro(valor)}" ${valor === f[nombre] ? "selected" : ""}>${seguro(texto)}</option>`).join("")}
    </select>`;
  const nivelEtiqueta = Object.fromEntries(NIVELES.map((n) => [n.clave, n.etiqueta]));
  return `<div class="pila">
    <div class="fila">
      <img class="logo" src="img/logo_completo.png" alt="BecaRadar">
      <span class="crece"></span>
      <button class="boton-redondo" data-accion="editar-perfil" aria-label="Editar perfil">${icono("persona")}</button>
    </div>
    <div>
      <h1>${seccion.saludo}</h1>
      <p class="suave">${seguro(perfil.carrera)} · ${seguro(nivelEtiqueta[perfil.nivel])} ·
        ${seguro(OBJETIVOS.find((o) => o.clave === perfil.objetivo)?.etiqueta)}</p>
    </div>
    ${ayudaInstalar()}
    <div class="resumen">
      <div class="tarjeta durazno"><div class="mini">${seccion.contador}</div><div class="numero">${todas.length}</div></div>
      <div class="tarjeta lila"><div class="mini">Guardadas</div><div class="numero">${favoritas.size}</div></div>
    </div>
    ${desdeCopia ? `<div class="aviso-error fila chico"><span class="crece">Sin conexión: estás viendo la última copia guardada.</span>
      <button class="boton-texto" data-accion="reintentar">Reintentar</button></div>` : ""}
    <label class="buscador">${icono("buscar")}
      <input id="buscar" type="search" placeholder="Buscar por nombre" value="${seguro(f.texto)}" aria-label="Buscar por nombre"></label>
    <div class="filtros">
      ${selector("pais", "País", unicos(todas.flatMap((b) => b.pais)).map((p) => [p, p]))}
      ${selector("nivel", "Nivel", NIVELES.filter((n) => todas.some((b) => b.nivel.includes(n.clave))).map((n) => [n.clave, n.etiqueta]))}
      ${selector("area", "Área", unicos(todas.flatMap((b) => b.area)).map((a) => [a, a]))}
    </div>
    <div id="resultados" class="pila"></div>
  </div>`;
}

// Solo la parte de resultados (para no perder el cursor al escribir en el buscador).
function resultadosLista(clave) {
  const seccion = SECCIONES[clave];
  const f = filtros[clave];
  const todas = datos.becas.filter(seccion.incluye);
  const becas = ordenarPorPerfil(filtrar(todas, f));
  const activos = f.texto.trim() || f.pais || f.nivel || f.area;
  return `
    <div class="fila"><h2 class="crece">${seccion.titulo}</h2>
      ${activos ? `<button class="boton-texto" data-accion="quitar-filtros">Quitar filtros</button>` : ""}
      <span class="mini suave">${becas.length} de ${todas.length}</span></div>
    ${becas.length ? "" : `<p class="suave">${activos ? "Nada coincide con tu búsqueda o filtros." : seccion.vacio}</p>`}
    ${becas.map(tarjetaBeca).join("")}
    ${piePagina()}`;
}

function piePagina() {
  return `<div class="pila" style="margin-top:8px">
    <div class="fila mini"><span style="color:var(--morado)">${icono("info", "icono chico")}</span>${AVISO_VERIFICAR}</div>
    <p class="mini suave">Actualizado: ${fechaLegible(String(datos.fechaActualizacion).slice(0, 10))}</p>
    <p class="mini suave">Fuentes: ${datos.fuentes.map((f) => `${seguro(f.nombre)} (${seguro(f.licencia)})`).join(", ")}</p>
  </div>`;
}

function pantallaMisBecas() {
  const guardadas = datos.becas.filter((b) => favoritas.has(b.id));
  const ids = new Set(datos.becas.map((b) => b.id));
  const noDisponibles = [...favoritas].filter((id) => !ids.has(id));
  if (!guardadas.length && !noDisponibles.length) {
    return mensajeMascota("Aún no tienes becas guardadas.<br>Toca el corazón en una beca o curso para guardarlo aquí.");
  }
  return `<div class="pila">
    <div><h1>Mis becas</h1><p class="suave">Arma tu checklist dentro de cada beca.</p></div>
    ${noDisponibles.length ? `<div class="aviso-error chico">
      ${noDisponibles.length === 1 ? "1 guardada ya no está disponible (puede haber cerrado)." : `${noDisponibles.length} guardadas ya no están disponibles (pueden haber cerrado).`}
      <button class="boton-texto" data-accion="quitar-no-disponibles">Quitar de Mis becas</button></div>` : ""}
    ${guardadas.map(tarjetaBeca).join("")}
    <p class="mini suave">${AVISO_VERIFICAR}</p>
  </div>`;
}

function pantallaDetalle(id) {
  const b = datos.becas.find((x) => x.id === id);
  const volver = `<div class="fila" style="margin:-8px -8px 0">
    <button class="boton-icono" data-accion="volver" aria-label="Volver">${icono("atras")}</button>
    <span class="crece"></span>${b ? botonFavorita(b) : ""}</div>`;
  if (!b) return volver + mensajeMascota("Esta beca ya no está disponible.");

  const condiciones = [];
  if (b.localidades.length) condiciones.push("Solo para quienes viven en: " + b.localidades.join(", "));
  if (b.puntajeMinimo > 0) condiciones.push(`Puntaje Saber 11 mínimo: ${b.puntajeMinimo}`);
  if (b.edadMaxima > 0) condiciones.push(`Edad máxima: ${b.edadMaxima} años`);
  if (b.estratos.length) condiciones.push("Estratos: " + b.estratos.join(", "));
  const seccion = (titulo, contenido) => `<section class="tarjeta pila" style="--g:6px"><h3>${titulo}</h3>${contenido}</section>`;
  const licencia = datos.fuentes.find((f) => f.nombre === b.fuente)?.licencia || "";
  const enlaceValido = /^https?:\/\//.test(b.enlace || "");

  return `${volver}<div class="pila">
    <h1>${seguro(b.nombre)}</h1>
    ${etiquetas(b)}
    ${filaFecha(b)}
    ${condiciones.length ? seccion("Condiciones", condiciones.map((c) => `<p>• ${seguro(c)}</p>`).join("") +
      `<p class="mini suave">Detectadas automáticamente en el texto: confírmalas en la página oficial.</p>`) : ""}
    <div class="aviso-lila fila">${icono("info")}<span>${AVISO_VERIFICAR}</span></div>
    ${enlaceValido ? `<a class="boton" href="${seguro(b.enlace)}" target="_blank" rel="noopener">Ver página oficial ${icono("adelante", "icono chico")}</a>` : ""}
    ${b.descripcion ? seccion("Descripción", `<p>${seguro(b.descripcion)}</p>`) : ""}
    ${b.requisitos.length ? seccion("Requisitos", b.requisitos.map((r) => `<p>• ${seguro(r)}</p>`).join("")) : ""}
    ${b.beneficios ? seccion("Beneficios", `<p>${seguro(b.beneficios)}</p>`) : ""}
    ${favoritas.has(b.id) ? checklist(b)
      : `<p class="chico suave">Guarda ${esCurso(b) ? "este curso" : "esta beca"} con el corazón para armar tu checklist.</p>`}
    <p class="mini suave">Fuente: ${seguro(b.fuente)}${licencia ? ` (${seguro(licencia)})` : ""}</p>
  </div>`;
}

function checklist(b) {
  const tareas = tareasDe(b);
  const hechas = tareas.filter((t) => t.hecha).length;
  return `<section class="tarjeta pila" id="checklist">
    <div class="fila"><h3 class="crece">Mi checklist</h3>
      ${tareas.length ? `<span class="etiqueta durazno">${hechas} de ${tareas.length} listos</span>` : ""}</div>
    ${tareas.length ? `<div class="progreso"><div style="width:${(100 * hechas) / tareas.length}%"></div></div>`
      : `<p class="chico suave">Escribe los requisitos que pide la página oficial (ej. "Certificado de notas").</p>`}
    ${tareas.map((t, i) => `<div class="tarea ${t.hecha ? "hecha" : ""}">
      <input type="checkbox" data-tarea="${i}" ${t.hecha ? "checked" : ""} aria-label="${seguro(t.texto)}">
      <span class="crece">${seguro(t.texto)}</span>
      <button class="boton-icono" data-accion="borrar-tarea" data-tarea="${i}" aria-label="Borrar ${seguro(t.texto)}">${icono("borrar")}</button>
    </div>`).join("")}
    <form class="agregar" id="formTarea">
      <input id="nuevaTarea" placeholder="Nueva tarea" autocapitalize="sentences" aria-label="Nueva tarea">
      <button type="submit" aria-label="Agregar tarea">${icono("mas")}</button>
    </form>
  </section>`;
}

// ------------------------------------------------------------------ navegación (#/becas, #/detalle/id, …)

function rutaActual() {
  const [, nombre = "", id = ""] = location.hash.split("/");
  return { nombre: nombre || "becas", id: decodeURIComponent(id) };
}

function ir(ruta) {
  location.hash = "#/" + ruta;
}

const pantalla = document.getElementById("pantalla");
const barra = document.getElementById("barra");

function mostrar() {
  const ruta = rutaActual();
  let html;
  if (!perfil || ruta.nombre === "perfil") html = pantallaPerfil();
  else if (estadoCarga === "cargando") html = pantallaCargando();
  else if (estadoCarga === "sindatos") html = mensajeMascota("No pudimos descargar las becas. Revisa tu conexión a internet.", "Reintentar", "reintentar");
  else if (ruta.nombre === "detalle") html = pantallaDetalle(ruta.id);
  else if (ruta.nombre === "misbecas") html = pantallaMisBecas();
  else html = pantallaLista(SECCIONES[ruta.nombre] ? ruta.nombre : "becas");
  pantalla.innerHTML = html;

  const resultados = document.getElementById("resultados");
  if (resultados) resultados.innerHTML = resultadosLista(SECCIONES[ruta.nombre] ? ruta.nombre : "becas");
  actualizarBotonPerfil();
  mostrarBarra(ruta.nombre);
}

function mostrarBarra(nombre) {
  const conBarra = perfil && estadoCarga === "listo" && nombre !== "perfil" && nombre !== "detalle";
  barra.hidden = !conBarra;
  if (!conBarra) return;
  const activa = SECCIONES[nombre] || nombre === "misbecas" ? nombre : "becas";
  const pestana = (ruta, texto, ic) => `<a href="#/${ruta}" class="${activa === ruta ? "activa" : ""}"
    ${activa === ruta ? 'aria-current="page"' : ""}><span class="pildora">${icono(ic)}</span>${texto}</a>`;
  barra.innerHTML = pestana("becas", "Becas", "becas") + pestana("pregrado", "Pregrado", "pregrado") +
    pestana("cursos", "Cursos", "cursos") + pestana("misbecas", `Mis becas (${favoritas.size})`, "corazon");
}

// El botón "Ver mis becas" solo se activa con el perfil completo.
function actualizarBotonPerfil() {
  const form = document.getElementById("formPerfil");
  if (!form) return;
  const d = new FormData(form);
  const completo = ["carrera", "pais", "nivel", "objetivo"].every((c) => String(d.get(c)).trim());
  document.getElementById("guardarPerfil").disabled = !completo;
}

// ------------------------------------------------------------------ toques y escritura

let posicionLista = {}; // para volver a la misma altura de la lista después del detalle

document.addEventListener("click", (e) => {
  const el = e.target.closest("[data-accion]");
  if (!el) return;
  const { accion, id } = el.dataset;
  const ruta = rutaActual();
  if (accion === "favorita") {
    e.stopPropagation();
    alternarFavorita(id);
    const y = window.scrollY;
    mostrar();
    window.scrollTo(0, y);
  } else if (accion === "abrir") {
    posicionLista[ruta.nombre] = window.scrollY;
    ir("detalle/" + encodeURIComponent(id));
  } else if (accion === "volver") {
    history.length > 1 ? history.back() : ir("becas");
  } else if (accion === "editar-perfil") {
    ir("perfil");
  } else if (accion === "reintentar") {
    cargarBecas();
  } else if (accion === "quitar-filtros") {
    filtros[ruta.nombre] = { texto: "", pais: "", nivel: "", area: "" };
    mostrar();
  } else if (accion === "quitar-no-disponibles") {
    const ids = new Set(datos.becas.map((b) => b.id));
    favoritas = new Set([...favoritas].filter((x) => ids.has(x)));
    guardado.escribir("favoritas", [...favoritas]);
    mostrar();
  } else if (accion === "opcion") {
    const form = document.getElementById("formPerfil");
    form.elements[el.dataset.campo].value = el.dataset.valor;
    form.querySelectorAll(`[data-campo="${el.dataset.campo}"]`).forEach((b) => {
      const elegida = b === el;
      b.classList.toggle("elegida", elegida);
      b.setAttribute("aria-checked", elegida);
      b.querySelector("svg")?.remove();
      if (elegida) b.insertAdjacentHTML("beforeend", icono("listo"));
    });
    actualizarBotonPerfil();
  } else if (accion === "borrar-tarea") {
    const b = datos.becas.find((x) => x.id === ruta.id);
    const tareas = tareasDe(b);
    tareas.splice(Number(el.dataset.tarea), 1);
    guardarTareas(b, tareas);
    redibujarChecklist(b);
  } else if (accion === "instalar" && avisoInstalar) {
    avisoInstalar.prompt();
    avisoInstalar = null;
  } else if (accion === "ocultar-instalar") {
    guardado.escribir("ocultarInstalar", true);
    mostrar();
  }
});

document.addEventListener("input", (e) => {
  const ruta = rutaActual();
  if (e.target.id === "buscar") {
    filtros[ruta.nombre === "detalle" ? "becas" : ruta.nombre].texto = e.target.value;
    document.getElementById("resultados").innerHTML = resultadosLista(SECCIONES[ruta.nombre] ? ruta.nombre : "becas");
  } else if (e.target.closest("#formPerfil")) {
    if (e.target.name === "puntajeSaber") e.target.value = e.target.value.replace(/\D/g, "").slice(0, 3);
    actualizarBotonPerfil();
  }
});

document.addEventListener("change", (e) => {
  const ruta = rutaActual();
  if (e.target.dataset.filtro) {
    filtros[SECCIONES[ruta.nombre] ? ruta.nombre : "becas"][e.target.dataset.filtro] = e.target.value;
    mostrar();
  } else if (e.target.dataset.tarea !== undefined && e.target.type === "checkbox") {
    const b = datos.becas.find((x) => x.id === ruta.id);
    const tareas = tareasDe(b);
    tareas[Number(e.target.dataset.tarea)].hecha = e.target.checked;
    guardarTareas(b, tareas);
    redibujarChecklist(b);
  }
});

document.addEventListener("submit", (e) => {
  e.preventDefault();
  if (e.target.id === "formPerfil") {
    const d = new FormData(e.target);
    const saber = Number(d.get("puntajeSaber"));
    perfil = {
      carrera: String(d.get("carrera")).trim(),
      nivel: d.get("nivel"),
      objetivo: d.get("objetivo"),
      pais: String(d.get("pais")).trim(),
      localidad: d.get("localidad") || "",
      puntajeSaber: saber >= 1 && saber <= 500 ? saber : 0,
    };
    guardado.escribir("perfil", perfil);
    if (rutaActual().nombre === "perfil") history.length > 1 ? history.back() : ir("becas");
    else mostrar();
    window.scrollTo(0, 0);
  } else if (e.target.id === "formTarea") {
    const texto = document.getElementById("nuevaTarea").value.trim();
    if (!texto) return;
    const b = datos.becas.find((x) => x.id === rutaActual().id);
    guardarTareas(b, [...tareasDe(b), { texto, hecha: false }]);
    redibujarChecklist(b);
    document.getElementById("nuevaTarea").focus();
  }
});

function redibujarChecklist(b) {
  document.getElementById("checklist").outerHTML = checklist(b);
}

window.addEventListener("hashchange", () => {
  const ruta = rutaActual();
  mostrar();
  window.scrollTo(0, ruta.nombre === "detalle" ? 0 : posicionLista[ruta.nombre] || 0);
});

// ------------------------------------------------------------------ arranque

if ("serviceWorker" in navigator) {
  navigator.serviceWorker.register("sw.js").catch(() => { /* sin modo sin internet, la página igual funciona */ });
}
mostrar();
cargarBecas();
