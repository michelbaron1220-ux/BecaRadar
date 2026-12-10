"""
Recolector de BecaRadar.

Descarga las fuentes, se queda con las becas y los cursos,
los convierte al formato "Beca" de SPEC.md y escribe salida/becas.json.
Visita cada fuente una vez al día, con pausas, y respeta su robots.txt.

Usa solo la librería estándar de Python (no hay que instalar nada).
Uso:  python recolector.py
"""

import datetime
import email.utils
import gzip
import html as html_lib
import hashlib
import io
import json
import re
import time
import unicodedata
import urllib.error
import urllib.request
import urllib.robotparser
import zipfile
import xml.etree.ElementTree as ET
from pathlib import Path
from urllib.parse import urlparse

CARPETA_SALIDA = Path(__file__).parent / "salida"
AGENTE = "BecaRadar-recolector/0.1"  # nombre con el que nos identificamos ante las fuentes
# Archivo publicado ayer: sirve de "historial" (las noticias viejas salen del RSS y de las etiquetas).
URL_PUBLICADO = "https://michelbaron1220-ux.github.io/BecaRadar/becas.json"
PAUSA = 1.0          # segundos de espera entre visitas a una misma página web
DIAS_SIN_FECHA = 45  # una noticia sin fecha de cierre se muestra hasta 45 días después de publicada
# Súbelo en 1 cada vez que cambien las reglas de clasificación: así se vuelven a leer todas las páginas
# (si no, se reutilizaría lo que se clasificó ayer con las reglas viejas).
VERSION_CLASIFICACION = 2

# --- Fuente 1: Boletín de Oferta Internacional de Bogotá (Datos Abiertos Bogotá) ---
BOGOTA_ID = "c701bd63-4b5d-4b50-b475-4a10b0efd331"
BOGOTA_API = f"https://datosabiertos.bogota.gov.co/api/3/action/package_show?id={BOGOTA_ID}"
BOGOTA_NOMBRE = "Boletín de Oferta Internacional – Alcaldía Mayor de Bogotá (Datos Abiertos Bogotá)"
BOGOTA_LICENCIA = "CC BY-SA 4.0"

# --- Fuente 2: Catálogo Erasmus Mundus (EACEA, Unión Europea), por RSS ---
# El RSS trae los 30 programas publicados o actualizados más recientemente (no tiene más páginas).
ERASMUS_RSS = "https://www.eacea.ec.europa.eu/node/253/rss_en"
ERASMUS_NOMBRE = "Catálogo Erasmus Mundus – Agencia Ejecutiva Europea de Educación y Cultura (EACEA)"
ERASMUS_LICENCIA = "CC BY 4.0 (adaptado: traducido y resumido)"
# Categorías que tienen todos los programas: no sirven para saber el área.
ERASMUS_CATEGORIAS_GENERALES = {"european education and culture executive agency", "education grant",
                                "student mobility", "educational exchange", "eramus mundus catalogue",
                                "erasmus mundus catalogue"}


# --- Fuente 3: Boletín de Oferta Internacional en la página web de la Alcaldía (sección Educación) ---
# Trae becas de muchos países y cursos (ej. Santander Open Academy, British Council, CAF).
BOLETIN_LISTADO = "https://bogota.gov.co/boletin-de-oferta-internacional/?categoria=educacion&page={}"
BOLETIN_NOMBRE = "Boletín de Oferta Internacional – Alcaldía de Bogotá (bogota.gov.co)"

# --- Fuente 4: noticias de la Alcaldía por etiquetas (pregrado, Jóvenes a la E, cursos gratis) ---
NOTICIAS_ETIQUETAS = ["becas", "jovenes-la-e", "cursos-gratuitos", "cursos"]
NOTICIAS_NOMBRE = "Noticias de la Alcaldía de Bogotá (bogota.gov.co)"
LICENCIA_WEB = "Contenido público de bogota.gov.co (resumido, con enlace a la fuente)"

# Las 20 localidades de Bogotá (para becas que solo son para quienes viven en una localidad).
LOCALIDADES = ["Usaquén", "Chapinero", "Santa Fe", "San Cristóbal", "Usme", "Tunjuelito", "Bosa",
               "Kennedy", "Fontibón", "Engativá", "Suba", "Barrios Unidos", "Teusaquillo", "Los Mártires",
               "Antonio Nariño", "Puente Aranda", "La Candelaria", "Rafael Uribe Uribe", "Ciudad Bolívar",
               "Sumapaz"]
# Palabras que indican que algo es un curso (y no una beca).
CURSO_PALABRAS = ["curso", "mooc", "diplomado", "taller", "formacion", "capacitacion", "bootcamp",
                  "certificacion", "clases de"]
# Palabras de noticias que NO son convocatorias abiertas (resultados, entregas, ceremonias).
NO_CONVOCATORIA = ["otorgo", "entrego", "entregaron", "entregara", "ganador", "resultado", "exaltad",
                   "impacto", "gala", "celebr", "recibieron", "graduad"]


# ---------------------------------------------------------------- utilidades

def descargar(url, intentos=3):
    """Descarga una dirección web y devuelve los bytes.

    Si el servidor pide que esperemos (error 429 o 503), espera y vuelve a intentar."""
    peticion = urllib.request.Request(url, headers={"User-Agent": AGENTE})
    for intento in range(1, intentos + 1):
        try:
            with urllib.request.urlopen(peticion, timeout=60) as respuesta:
                datos = respuesta.read()
                # Algunos servidores mandan la página comprimida aunque no se la pidamos así.
                return gzip.decompress(datos) if datos[:2] == b"\x1f\x8b" else datos
        except urllib.error.HTTPError as e:
            if e.code not in (429, 503) or intento == intentos:
                raise
            espera = int(float(e.headers.get("Retry-After") or 0)) or 30 * intento
            print(f"El servidor pidió esperar ({e.code}); reintento en {espera} s…")
            time.sleep(min(espera, 120))
        except (urllib.error.URLError, TimeoutError, ConnectionError) as e:
            # El servidor tardó mucho o se cortó la conexión: esperar un poco y reintentar.
            if intento == intentos:
                raise
            print(f"Falla de conexión ({e}); reintento en {10 * intento} s…")
            time.sleep(10 * intento)


def sin_tildes(texto):
    """'Maestría' -> 'maestria' (para comparar palabras fácilmente)."""
    texto = unicodedata.normalize("NFD", texto or "")
    return "".join(c for c in texto if unicodedata.category(c) != "Mn").lower()


def leer_excel(datos):
    """Lee la primera hoja de un archivo .xlsx y devuelve una lista de filas (listas de texto)."""
    ns = {"m": "http://schemas.openxmlformats.org/spreadsheetml/2006/main"}
    t = "{%s}t" % ns["m"]
    libro = zipfile.ZipFile(io.BytesIO(datos))

    textos = []
    if "xl/sharedStrings.xml" in libro.namelist():
        raiz = ET.fromstring(libro.read("xl/sharedStrings.xml"))
        textos = ["".join(x.text or "" for x in si.iter(t)) for si in raiz.findall("m:si", ns)]

    filas = []
    hoja = ET.fromstring(libro.read("xl/worksheets/sheet1.xml"))
    for fila in hoja.iter("{%s}row" % ns["m"]):
        celdas = {}
        for c in fila.findall("m:c", ns):
            columna = re.match(r"[A-Z]+", c.get("r")).group()
            v = c.find("m:v", ns)
            if c.get("t") == "s" and v is not None:
                valor = textos[int(v.text)]
            elif c.get("t") == "inlineStr":
                valor = "".join(x.text or "" for x in c.iter(t))
            else:
                valor = v.text if v is not None else ""
            celdas[columna] = (valor or "").strip()
        filas.append(celdas)
    return filas


MESES = ["enero", "febrero", "marzo", "abril", "mayo", "junio", "julio", "agosto",
         "septiembre", "octubre", "noviembre", "diciembre"]


def convertir_fecha(texto):
    """Busca fechas en el texto y devuelve la más tardía (AAAA-MM-DD), o '' si no hay ninguna.

    Entiende: número de fecha de Excel (46052), 31/01/2026 y 'Enero de 2026'
    (en este último caso usa el último día del mes)."""
    texto = (texto or "").strip()
    if re.fullmatch(r"\d{5}(\.0+)?", texto):  # número de fecha de Excel
        return (datetime.date(1899, 12, 30) + datetime.timedelta(days=int(float(texto)))).isoformat()

    fechas = []
    for d, m, a in re.findall(r"(\d{1,2})/(\d{1,2})/(\d{4})", texto):
        try:
            fechas.append(datetime.date(int(a), int(m), int(d)))
        except ValueError:
            pass
    for mes, a in re.findall(r"(" + "|".join(MESES) + r")\s+(?:de\s+)?(\d{4})", sin_tildes(texto)):
        n = MESES.index(mes) + 1
        siguiente = datetime.date(int(a) + 1, 1, 1) if n == 12 else datetime.date(int(a), n + 1, 1)
        fechas.append(siguiente - datetime.timedelta(days=1))
    return max(fechas).isoformat() if fechas else ""


def arreglar_enlace(enlace):
    """Corrige enlaces mal escritos (sin https, o con 'http://https://')."""
    enlace = (enlace or "").strip().rstrip(".")
    enlace = re.sub(r"^https?://(https?://)", r"\1", enlace)
    if enlace and not enlace.startswith("http"):
        enlace = "https://" + enlace
    return enlace


# Palabras clave para adivinar nivel, objetivo y país (puede equivocarse).
NIVELES = {
    "bachiller": ["bachiller", "secundaria", "colegio", "escolar"],
    "pregrado": ["pregrado", "licenciatura", "grado universitario", "carrera universitaria", "undergraduate",
                 "jovenes a la e", "tecnico profesional", "tecnologo"],
    "posgrado": ["posgrado", "postgrado", "maestria", "master", "doctorado", "phd",
                 "especializacion", "postdoc", "posdoc"],
}
# Palabras generales de pregrado: solo cuentan si no se encontró otro nivel.
PREGRADO_GENERAL = ["educacion superior", "universitari", "estudiar una carrera"]
OBJETIVOS = {
    "investigacion": ["investigacion", "investigador", "doctorado", "research"],
    "financiar_matricula": ["matricula", "exencion", "credito educativo"],
}
PAISES = ["Alemania", "Argentina", "Australia", "Austria", "Bélgica", "Brasil", "Canadá", "Chile",
          "China", "Colombia", "Corea", "Costa Rica", "Dinamarca", "Ecuador", "España",
          "Estados Unidos", "Finlandia", "Francia", "Hungría", "India", "Irlanda", "Israel",
          "Italia", "Japón", "México", "Noruega", "Nueva Zelanda", "Países Bajos", "Panamá",
          "Perú", "Polonia", "Portugal", "Reino Unido", "Rusia", "Singapur", "Suecia", "Suiza",
          "Taiwán", "Turquía", "Uruguay"]


# Áreas de estudio y palabras clave (en español e inglés, sin tildes).
AREAS = {
    "Ingeniería y tecnología": ["ingenier", "tecnolog", "software", "informatic", "computa", "datos", "data",
                                "inteligencia artificial", "robot", "engineering", "(eng)", "information science",
                                "hard science", "electr", "energy", "energia"],
    "Ciencias naturales": ["biolog", "quimic", "fisica", "matematic", "life science", "physics", "chemistry",
                           "mathemat", "(bio", "(phy", "(mat", "natural science", "astro"],
    "Salud": ["salud", "medic", "enfermer", "health", "(med", "nutri", "psicolog", "psycholog"],
    "Ciencias sociales y humanidades": ["social", "humanidad", "humanities", "derecho", "law", "politic",
                                        "relaciones internacionales", "historia", "history", "idioma",
                                        "language", "lingu", "filosof", "philosoph", "periodismo", "cultura"],
    "Economía y negocios": ["econom", "negocio", "business", "administracion", "management", "finanz",
                            "financ", "emprend", "comercio"],
    "Artes": ["arte", "arts", "artist", "musica", "music", "cine", "film", "diseno", "design", "escenic"],
    "Educación": ["educacion", "education", "docente", "teacher", "pedagog"],
    "Ambiente": ["ambient", "environment", "clima", "climate", "sostenib", "sustainab", "agricult", "agro",
                 "water", "agua", "geoscience", "marine", "marin", "forest", "bosque"],
}


def areas(texto):
    """Devuelve las áreas de estudio cuyas palabras clave aparecen en el texto."""
    texto = sin_tildes(texto)
    return [area for area, palabras in AREAS.items() if buscar(texto, palabras)]


def id_estable(prefijo, texto):
    """Identificador que no cambia entre días (se usará para guardar favoritas)."""
    return prefijo + "-" + hashlib.sha1(sin_tildes(texto).encode("utf-8")).hexdigest()[:10]


def buscar(texto, palabras):
    return any(p in texto for p in palabras)


def clasificar(nombre, descripcion):
    """Devuelve (paises, niveles, objetivos) adivinados con palabras clave."""
    texto = sin_tildes(nombre + " " + descripcion)
    paises = [p for p in PAISES if sin_tildes(p) in texto]
    # "Tener título de pregrado" es un requisito de posgrado: no cuenta como beca de pregrado.
    texto_niveles = re.sub(r"(titulo|graduad\w*|egresad\w*|diploma|estudios|terminad\w*|culminad\w*|"
                           r"finalizad\w*|completad\w*|cursad\w*|ultimo ano)[^.]{0,45}(pregrado|bachiller)",
                           "", texto)
    niveles = [n for n, palabras in NIVELES.items() if buscar(texto_niveles, palabras)]
    if not niveles and buscar(texto_niveles, PREGRADO_GENERAL):
        niveles = ["pregrado"]
    objetivos = [o for o, palabras in OBJETIVOS.items() if buscar(texto, palabras)]
    if any(p != "Colombia" for p in paises) or buscar(texto, ["exterior", "extranjero", "internacional"]):
        objetivos.insert(0, "estudiar_exterior")
    return paises, niveles, objetivos


# ---------------------------------------------------------------- fuente 1

def recolectar_bogota():
    """Lee el boletín de Bogotá y devuelve la lista de becas."""
    paquete = json.loads(descargar(BOGOTA_API))["result"]
    excels = [r for r in paquete["resources"] if (r.get("format") or "").upper() == "XLSX"]
    recurso = max(excels, key=lambda r: r.get("last_modified") or r.get("created") or "")
    filas = leer_excel(descargar(recurso["url"]))

    encabezado = {sin_tildes(v): k for k, v in filas[0].items()}
    col = {campo: encabezado[campo] for campo in ["nombre", "descripcion", "tipo", "fecha", "link"]}

    becas = []
    for fila in filas[1:]:
        nombre = fila.get(col["nombre"], "").strip('" ')
        tipo = fila.get(col["tipo"], "")
        # Solo becas: la palabra "beca" debe estar en el nombre o en el tipo.
        if "beca" not in sin_tildes(nombre + " " + tipo) or "duplicada" in sin_tildes(nombre):
            continue
        descripcion = fila.get(col["descripcion"], "")
        fecha_texto = fila.get(col["fecha"], "")
        paises, niveles, objetivos = clasificar(nombre, descripcion)
        becas.append({
            "id": id_estable("bog", nombre),
            "nombre": nombre,
            "descripcion": descripcion,
            "pais": paises,
            "nivel": niveles,
            "area": areas(nombre + " " + descripcion),
            "objetivo": objetivos,
            "fechaCierre": convertir_fecha(fecha_texto),
            "fechaCierreTexto": fecha_texto,
            "fechaPublicacion": "",
            "requisitos": [],
            "beneficios": "",
            "enlace": arreglar_enlace(fila.get(col["link"], "")),
            "fuente": BOGOTA_NOMBRE,
            "licenciaFuente": BOGOTA_LICENCIA,
        })
    return becas, recurso["url"]


# ---------------------------------------------------------------- fuente 2

def recolectar_erasmus():
    """Lee el RSS del catálogo Erasmus Mundus (una sola visita) y devuelve la lista de becas."""
    canal = ET.fromstring(descargar(ERASMUS_RSS))
    return [convertir_erasmus(item) for item in canal.findall("./channel/item")]


def convertir_erasmus(item):
    """Convierte un programa del RSS de Erasmus Mundus en una beca."""
    nombre = (item.findtext("title") or "").strip()
    nodo = item.findtext("{http://www.w3.org/2005/Atom}id") or nombre
    categorias = [(c.text or "").strip() for c in item.findall("category")]
    duracion = next((c for c in categorias if "months" in c.lower()), "")
    # Las universidades vienen en MAYÚSCULAS y con espacios (ej. "UNIVERSIDAD NACIONAL DE COLOMBIA").
    universidades = [c for c in categorias if c.isupper() and " " in c]

    descripcion = "Maestría conjunta Erasmus Mundus en Europa, con becas para estudiantes de todo el mundo."
    if duracion:
        descripcion += " Duración: " + duracion.replace("months", "meses") + "."
    if universidades:
        descripcion += " Universidades: " + ", ".join(u.title() for u in universidades) + "."

    fecha = item.findtext("pubDate")
    publicacion = email.utils.parsedate_to_datetime(fecha).date().isoformat() if fecha else ""

    return {
        "id": id_estable("em", nodo),
        "nombre": nombre,
        "descripcion": descripcion,
        "pais": ["Europa"],
        "nivel": ["posgrado"],
        "area": areas(nombre + " " + " ".join(
            c for c in categorias if c.lower() not in ERASMUS_CATEGORIAS_GENERALES)),
        "objetivo": ["estudiar_exterior"],
        "fechaCierre": "",
        "fechaCierreTexto": "Según el programa (ver su página oficial)",
        "fechaPublicacion": publicacion,
        "requisitos": [],
        "beneficios": "",
        "enlace": arreglar_enlace(item.findtext("link") or nodo),
        "fuente": ERASMUS_NOMBRE,
        "licenciaFuente": ERASMUS_LICENCIA,
    }


# ---------------------------------------------------------------- utilidades para páginas web

_robots = {}


def permitido(url):
    """True si el robots.txt del sitio deja que un programa lea esa dirección."""
    sitio = "{0.scheme}://{0.netloc}".format(urlparse(url))
    if sitio not in _robots:
        lector = urllib.robotparser.RobotFileParser()
        try:
            lector.parse(descargar(sitio + "/robots.txt").decode("utf-8", "replace").splitlines())
        except Exception:
            lector.parse([])  # sin robots.txt: no hay restricciones
        _robots[sitio] = lector
    return _robots[sitio].can_fetch(AGENTE, url)


def pagina_web(url):
    """Descarga una página web (con pausa y respetando robots.txt). Devuelve '' si no se permite."""
    if not permitido(url):
        print("robots.txt no permite leer:", url)
        return ""
    time.sleep(PAUSA)
    return descargar(url).decode("utf-8", "replace")


def texto_plano(fragmento):
    """Quita las etiquetas HTML y deja solo el texto."""
    texto = re.sub(r"<[^>]+>", " ", fragmento or "")
    return re.sub(r"\s+", " ", html_lib.unescape(texto)).strip()


def limpiar_enlace(enlace):
    """Quita los parámetros de seguimiento (utm_...) de un enlace."""
    enlace = html_lib.unescape(enlace or "").strip()
    enlace = re.sub(r"[?&]utm_[^&#]*", "", enlace)
    if "?" not in enlace and "&" in enlace:
        enlace = enlace.replace("&", "?", 1)
    return arreglar_enlace(enlace)


def fechas_en_texto(texto, publicacion):
    """Fechas tipo '15 de diciembre (de 2026)' en un texto. Sin año, usa el de la publicación."""
    base = datetime.date.fromisoformat(publicacion)
    fechas = []
    patron = r"(\d{1,2})(?:\s+de)?\s+(" + "|".join(MESES) + r")(?:\s+del?\s+(\d{4}))?"
    for dia, mes, anio in re.findall(patron, sin_tildes(texto)):
        try:
            fecha = datetime.date(int(anio or base.year), MESES.index(mes) + 1, int(dia))
        except ValueError:
            continue
        if not anio and fecha < base - datetime.timedelta(days=60):
            fecha = fecha.replace(year=fecha.year + 1)  # ej. noticia de diciembre que habla de enero
        fechas.append(fecha)
    return fechas


def requisitos_perfil(texto):
    """Busca en el texto condiciones del perfil: localidad, puntaje Saber 11, edad y estrato."""
    t = sin_tildes(texto)
    localidades = [l for l in LOCALIDADES if re.search(r"\b" + sin_tildes(l) + r"\b", t)]
    if len(localidades) > 4:  # si nombra muchas, es para toda la ciudad
        localidades = []

    puntaje = 0
    for m in re.finditer(r"(?:puntaje|puntos|saber 11)[^.]{0,60}?(?:minimo|igual o superior a|superior a|mayor a)"
                         r"[^.\d]{0,25}(\d{3})|minimo de (\d{3}) puntos", t):
        valor = int(m.group(1) or m.group(2))
        if 100 <= valor <= 500:
            puntaje = valor
            break

    edad = 0
    m = re.search(r"(?:hasta|menores de|entre (?:los )?\d{1,2} y)\s+(?:los\s+)?(\d{2})\s+anos", t)
    if m and 14 <= int(m.group(1)) <= 60:
        edad = int(m.group(1))

    estratos = []
    m = re.search(r"estratos?\s+(\d(?:\s*(?:,|y|a|al|-)\s*\d)*)", t)
    if m:
        numeros = [int(n) for n in re.findall(r"\d", m.group(1))]
        if re.search(r"\d\s*(?:a|al|-)\s*\d", m.group(1)) and len(numeros) == 2:
            numeros = list(range(numeros[0], numeros[1] + 1))
        estratos = sorted({n for n in numeros if 1 <= n <= 6})

    return {"localidades": localidades, "puntajeMinimo": puntaje, "edadMaxima": edad, "estratos": estratos}


def tipo_de(*textos):
    """'beca', 'curso' o None según las palabras del texto (se revisan en orden)."""
    for texto in textos:
        t = sin_tildes(texto)
        if "beca" in t or "credito" in t:
            return "beca"
        if buscar(t, CURSO_PALABRAS):
            return "curso"
    return None


def oraciones(texto, maximo=8):
    """Parte un texto en oraciones cortas (para la lista de requisitos)."""
    partes = re.split(r"(?<=[.;])\s+", texto or "")
    return [p.strip(" .;") for p in partes if len(p.strip(" .;")) > 3][:maximo]


# ---------------------------------------------------------------- fuente 3

def recolectar_boletin_web(conocidas):
    """Lee el listado de la sección Educación del boletín y cada convocatoria vigente."""
    hoy = datetime.date.today().isoformat()
    becas, vistas, paginas_sin_nuevas = [], set(), 0
    for pagina in range(40):
        tarjetas = pagina_web(BOLETIN_LISTADO.format(pagina)).split('class="listing-section"')[1:]
        nuevas = []
        for tarjeta in tarjetas:
            m = re.search(r'href="(https://bogota\.gov\.co/boletin-oferta-internacional/[^"]+)"', tarjeta)
            if not m or m.group(1) in vistas:
                continue
            vistas.add(m.group(1))
            fechas = re.findall(r"\b(20\d\d-\d\d-\d\d)\b", tarjeta)
            nuevas.append((m.group(1), fechas[-1] if fechas else ""))
        # Las páginas 0 y 1 son iguales; si dos páginas seguidas no traen nada nuevo, se acabaron.
        paginas_sin_nuevas = 0 if nuevas else paginas_sin_nuevas + 1
        if paginas_sin_nuevas == 2:
            break
        for url, cierre in nuevas:
            if cierre and cierre < hoy:
                continue  # ya cerró
            beca = conocidas.get(url)
            if beca is None:
                try:
                    beca = leer_boletin(url, cierre)
                except Exception as e:
                    print("No se pudo leer", url, e)
                    continue
            if beca:
                becas.append(beca)
    return becas


def leer_boletin(url, cierre):
    """Convierte una página del boletín en una beca o curso (o None si no es ninguno de los dos)."""
    pagina = pagina_web(url)
    titulo = texto_plano((re.findall(r"<h1[^>]*>(.*?)</h1>", pagina, re.S) or [""])[0])
    inicio = pagina.find('class="descripcion-boletininternal"')
    fin = pagina.find("<!-- Fuente Disclaimer", inicio)
    cuerpo = pagina[inicio:fin if fin > 0 else None] if inicio > 0 else ""

    campos, intro = {}, []
    for parrafo in re.findall(r"<p>(.*?)</p>", cuerpo, re.S):
        texto = texto_plano(parrafo)
        m = re.match(r"([^:]{3,40}):\s*(.*)", texto)
        if m and sin_tildes(m.group(1)) in ("nombre de la oferta", "institucion responsable", "fecha de cierre",
                                            "categoria", "publico", "detalles", "beneficios", "requisitos",
                                            "url oficial de la oferta"):
            campos[sin_tildes(m.group(1))] = (m.group(2), parrafo)
        elif not campos:
            intro.append(texto)

    def campo(nombre):
        return campos.get(nombre, ("", ""))[0]

    tipo = tipo_de(campo("categoria"), titulo + " " + campo("nombre de la oferta"))
    if not titulo or not tipo:
        return None
    enlaces = re.findall(r'href="([^"]+)"', campos.get("url oficial de la oferta", ("", ""))[1])
    if not cierre:
        m = re.search(r'Fecha de fin:</strong><time datetime="(\d{4}-\d\d-\d\d)', pagina)
        cierre = m.group(1) if m else ""
    publicado = re.search(r'"datePublished"\s*:\s*"(\d{4}-\d\d-\d\d)', pagina)

    resumen = " ".join(intro + [campo("publico"), campo("detalles")]).strip()
    institucion = campo("institucion responsable")
    if institucion:
        resumen = f"Ofrece: {institucion.rstrip('.')}. " + resumen
    paises, niveles, objetivos = clasificar(titulo + " " + campo("nombre de la oferta"),
                                            resumen + " " + campo("requisitos"))
    if tipo == "curso":
        objetivos = []
        if buscar(sin_tildes(resumen), ["virtual", "en linea", "online", "a distancia"]):
            paises = paises + ["Virtual"]

    return {
        "id": id_estable("bow", url),
        "tipo": tipo,
        "nombre": titulo,
        "descripcion": resumen[:1200],
        "pais": paises,
        "nivel": niveles,
        "area": areas(titulo + " " + resumen),
        "objetivo": objetivos,
        "fechaCierre": cierre,
        "fechaCierreTexto": campo("fecha de cierre") or "Ver página oficial",
        "fechaPublicacion": publicado.group(1) if publicado else "",
        "requisitos": oraciones(campo("requisitos")),
        "beneficios": campo("beneficios"),
        "enlace": limpiar_enlace(enlaces[0]) if enlaces else url,
        "articulo": url,
        **requisitos_perfil(titulo + " " + resumen + " " + campo("requisitos")),
        "fuente": BOLETIN_NOMBRE,
        "licenciaFuente": LICENCIA_WEB,
    }


# ---------------------------------------------------------------- fuente 4

def recolectar_noticias(conocidas):
    """Lee las noticias recientes de las etiquetas de becas y cursos de bogota.gov.co."""
    hoy = datetime.date.today()
    mes_limite = (hoy - datetime.timedelta(days=75)).strftime("%Y-%m")
    rutas = set()
    for etiqueta in NOTICIAS_ETIQUETAS:
        for pagina in range(2):
            listado = pagina_web(f"https://bogota.gov.co/tag/{etiqueta}?page={pagina}")
            rutas |= set(re.findall(r"(/mi-ciudad/[a-z0-9-]+/(\d{4}-\d\d)/[a-z0-9-]+)", listado))
    becas = []
    for ruta, mes in sorted(rutas):
        if mes < mes_limite:
            continue
        url = "https://bogota.gov.co" + ruta
        if url in conocidas:
            becas.append(conocidas[url])
            continue
        try:
            beca = leer_noticia(url, mes)
        except Exception as e:
            print("No se pudo leer", url, e)
            continue
        if beca:
            becas.append(beca)
    return becas


def leer_noticia(url, mes):
    """Convierte una noticia en beca o curso, solo si anuncia una convocatoria abierta."""
    pagina = pagina_web(url)
    titulo = texto_plano((re.findall(r"<h1[^>]*>(.*?)</h1>", pagina, re.S) or [""])[0])
    m = re.search(r'<meta name="description" content="([^"]*)"', pagina)
    resumen = html_lib.unescape(m.group(1)) if m else ""
    inicio = pagina.find("field--name-body")
    fin = pagina.find("COMPARTE", inicio)
    cuerpo = pagina[inicio:fin if fin > 0 else None] if inicio > 0 else ""
    # Quitar los recuadros "Te puede interesar" (enlazan a otras noticias).
    cuerpo = re.sub(r"<p>(?:(?!</p>).)*Te puede interesar.*?</p>", "", cuerpo, flags=re.S)
    texto = texto_plano(cuerpo)

    if not titulo or buscar(sin_tildes(titulo + " " + resumen), NO_CONVOCATORIA):
        return None
    if not buscar(sin_tildes(texto), ["inscripci", "postul", "convocatoria", "aplicar"]):
        return None
    tipo = tipo_de(titulo, resumen)
    if not tipo:
        return None

    m = re.search(r'"datePublished"\s*:\s*"(\d{4}-\d\d-\d\d)', pagina)
    publicacion = m.group(1) if m else mes + "-01"
    # Fecha de cierre: la más tardía que aparezca en frases sobre inscripciones o plazos.
    fechas = []
    for frase in re.split(r"(?<=[.!?])\s+", texto):
        if buscar(sin_tildes(frase), ["hasta", "cierre", "inscripci", "postula", "plazo", "cierra"]):
            fechas += fechas_en_texto(frase, publicacion)
    fechas = [f for f in fechas if f.isoformat() >= publicacion]
    cierre = max(fechas).isoformat() if fechas else ""

    # Enlace oficial: el primero de una entidad pública, educativa u organización (no bogota.gov.co).
    # Si no hay, se usa la noticia misma.
    externos = [e for e in re.findall(r'href="(https?://[^"]+)"', cuerpo)
                if "bogota.gov.co" not in e
                and re.search(r"\.gov\.co|\.edu\.co|\.gov\b|\.edu\b|\.org\b|\.int\b", urlparse(e).netloc)]

    paises, niveles, objetivos = clasificar(titulo, resumen + " " + texto)
    if "Colombia" not in paises and not (set(paises) - {"Colombia"}):
        paises = ["Colombia"]  # noticias de la Alcaldía: oportunidades en Bogotá
    if tipo == "curso":
        objetivos = []
        if buscar(sin_tildes(texto), ["virtual", "en linea", "online"]):
            paises = paises + ["Virtual"]

    return {
        "id": id_estable("bon", url),
        "tipo": tipo,
        "nombre": titulo,
        "descripcion": (resumen + " " + texto[:900]).strip(),
        "pais": paises,
        "nivel": niveles,
        "area": areas(titulo + " " + resumen),
        "objetivo": objetivos,
        "fechaCierre": cierre,
        "fechaCierreTexto": "" if cierre else "Sin fecha clara (ver la página oficial)",
        "fechaPublicacion": publicacion,
        "requisitos": [],
        "beneficios": "",
        "enlace": limpiar_enlace(externos[0]) if externos else url,
        "articulo": url,
        **requisitos_perfil(titulo + " " + resumen + " " + texto),
        "fuente": NOTICIAS_NOMBRE,
        "licenciaFuente": LICENCIA_WEB,
    }


def leer_publicado():
    """Lee el becas.json publicado ayer (historial). Devuelve {} si no se puede."""
    try:
        publicado = json.loads(descargar(URL_PUBLICADO))
    except Exception as e:
        print("No se pudo leer el archivo publicado:", e)
        return {}
    if publicado.get("versionClasificacion") != VERSION_CLASIFICACION:
        print("Reglas de clasificación nuevas: se vuelven a leer todas las páginas.")
        return {}
    return {b["articulo"]: b for b in publicado["becas"] if b.get("articulo")}


# ---------------------------------------------------------------- programa principal

def main():
    hoy = datetime.date.today().isoformat()
    limite_sin_fecha = (datetime.date.today() - datetime.timedelta(days=DIAS_SIN_FECHA)).isoformat()
    conocidas = leer_publicado()
    becas_bogota, archivo_bogota = recolectar_bogota()
    becas_erasmus = recolectar_erasmus()
    becas_boletin = recolectar_boletin_web(conocidas)
    becas_noticias = recolectar_noticias(conocidas)
    # Historial: noticias de días anteriores que ya no salen en las etiquetas pero siguen vigentes.
    vistas = {b["articulo"] for b in becas_boletin + becas_noticias}
    historial = [b for url, b in conocidas.items() if url not in vistas and b["fuente"] == NOTICIAS_NOMBRE]
    becas = becas_bogota + becas_erasmus + becas_boletin + becas_noticias + historial

    # Quitar las vencidas: las que ya cerraron, y las noticias sin fecha publicadas hace mucho.
    def vigente(b):
        if b["fechaCierre"]:
            return b["fechaCierre"] >= hoy
        return b.get("fuente") != NOTICIAS_NOMBRE or b.get("fechaPublicacion", "") >= limite_sin_fecha

    becas = [b for b in becas if vigente(b)]
    # Quitar repetidas (mismo id o mismo enlace oficial).
    unicas, enlaces = {}, set()
    for b in becas:
        b.setdefault("tipo", "beca")
        enlace = b["enlace"].rstrip("/").lower()
        if b["id"] in unicas or (enlace and enlace in enlaces):
            continue
        unicas[b["id"]] = b
        enlaces.add(enlace)
    becas = list(unicas.values())

    # Ordenar: primero las que tienen fecha (la más próxima primero), luego las demás.
    becas.sort(key=lambda b: (b["fechaCierre"] == "", b["fechaCierre"], b["nombre"]))

    resultado = {
        "version": 1,
        "versionClasificacion": VERSION_CLASIFICACION,
        "fechaActualizacion": datetime.datetime.now(datetime.timezone.utc).isoformat(timespec="seconds"),
        "fuentes": [
            {"nombre": BOGOTA_NOMBRE, "licencia": BOGOTA_LICENCIA, "archivo": archivo_bogota},
            {"nombre": ERASMUS_NOMBRE, "licencia": ERASMUS_LICENCIA,
             "archivo": "https://www.eacea.ec.europa.eu/scholarships/erasmus-mundus-catalogue_en"},
            {"nombre": BOLETIN_NOMBRE, "licencia": LICENCIA_WEB,
             "archivo": "https://bogota.gov.co/boletin-de-oferta-internacional/"},
            {"nombre": NOTICIAS_NOMBRE, "licencia": LICENCIA_WEB, "archivo": "https://bogota.gov.co/tag/becas"},
        ],
        "aviso": "Verifica fechas y requisitos en la página oficial antes de postularte.",
        "becas": becas,
    }
    CARPETA_SALIDA.mkdir(exist_ok=True)
    salida = CARPETA_SALIDA / "becas.json"
    salida.write_text(json.dumps(resultado, ensure_ascii=False, indent=2), encoding="utf-8")

    print(f"Leídas: Bogotá datos abiertos {len(becas_bogota)}, Erasmus Mundus {len(becas_erasmus)}, "
          f"boletín web {len(becas_boletin)}, noticias {len(becas_noticias)}, historial {len(historial)}")
    cursos = sum(b["tipo"] == "curso" for b in becas)
    print(f"Vigentes (sin repetidas): {len(becas)} ({len(becas) - cursos} becas, {cursos} cursos)")
    print(f"Archivo escrito: {salida}")


if __name__ == "__main__":
    main()
