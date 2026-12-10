"""
Recolector de BecaRadar.

Descarga las fuentes oficiales permitidas, se queda solo con las becas,
las convierte al formato "Beca" de SPEC.md y escribe salida/becas.json.

Usa solo la librería estándar de Python (no hay que instalar nada).
Uso:  python recolector.py
"""

import datetime
import email.utils
import hashlib
import io
import json
import re
import time
import unicodedata
import urllib.error
import urllib.request
import zipfile
import xml.etree.ElementTree as ET
from pathlib import Path

CARPETA_SALIDA = Path(__file__).parent / "salida"
AGENTE = "BecaRadar-recolector/0.1"  # nombre con el que nos identificamos ante las fuentes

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


# ---------------------------------------------------------------- utilidades

def descargar(url, intentos=3):
    """Descarga una dirección web y devuelve los bytes.

    Si el servidor pide que esperemos (error 429 o 503), espera y vuelve a intentar."""
    peticion = urllib.request.Request(url, headers={"User-Agent": AGENTE})
    for intento in range(1, intentos + 1):
        try:
            with urllib.request.urlopen(peticion, timeout=60) as respuesta:
                return respuesta.read()
        except urllib.error.HTTPError as e:
            if e.code not in (429, 503) or intento == intentos:
                raise
            espera = int(float(e.headers.get("Retry-After") or 0)) or 30 * intento
            print(f"El servidor pidió esperar ({e.code}); reintento en {espera} s…")
            time.sleep(min(espera, 120))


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
    "pregrado": ["pregrado", "licenciatura", "grado universitario", "carrera universitaria", "undergraduate"],
    "posgrado": ["posgrado", "postgrado", "maestria", "master", "doctorado", "phd",
                 "especializacion", "postdoc", "posdoc"],
}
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
    niveles = [n for n, palabras in NIVELES.items() if buscar(texto, palabras)]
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


# ---------------------------------------------------------------- programa principal

def main():
    hoy = datetime.date.today().isoformat()
    becas_bogota, archivo_bogota = recolectar_bogota()
    becas_erasmus = recolectar_erasmus()
    becas = becas_bogota + becas_erasmus
    total_leidas = len(becas)

    # Quitar las vencidas (si sabemos su fecha de cierre) y las repetidas.
    becas = [b for b in becas if not b["fechaCierre"] or b["fechaCierre"] >= hoy]
    unicas = {}
    for b in becas:
        unicas.setdefault(b["id"], b)
    becas = list(unicas.values())

    # Ordenar: primero las que tienen fecha (la más próxima primero), luego las demás.
    becas.sort(key=lambda b: (b["fechaCierre"] == "", b["fechaCierre"], b["nombre"]))

    resultado = {
        "version": 1,
        "fechaActualizacion": datetime.datetime.now(datetime.timezone.utc).isoformat(timespec="seconds"),
        "fuentes": [
            {"nombre": BOGOTA_NOMBRE, "licencia": BOGOTA_LICENCIA, "archivo": archivo_bogota},
            {"nombre": ERASMUS_NOMBRE, "licencia": ERASMUS_LICENCIA,
             "archivo": "https://www.eacea.ec.europa.eu/scholarships/erasmus-mundus-catalogue_en"},
        ],
        "aviso": "Verifica fechas y requisitos en la página oficial antes de postularte.",
        "becas": becas,
    }
    CARPETA_SALIDA.mkdir(exist_ok=True)
    salida = CARPETA_SALIDA / "becas.json"
    salida.write_text(json.dumps(resultado, ensure_ascii=False, indent=2), encoding="utf-8")

    print(f"Leídas: Bogotá {len(becas_bogota)}, Erasmus Mundus {len(becas_erasmus)}")
    print(f"Becas vigentes o sin fecha (sin repetidas): {len(becas)}")
    print(f"Archivo escrito: {salida}")


if __name__ == "__main__":
    main()
