package com.michel.becaradar.data

import org.json.JSONArray
import org.json.JSONObject

// Una beca tal como viene en becas.json (ver "Modelo de datos" en SPEC.md).
data class Beca(
    val id: String,
    val tipo: String = "beca",     // "beca" o "curso"
    val nombre: String,
    val descripcion: String,
    val paises: List<String>,
    val niveles: List<String>,     // claves: bachiller, pregrado, posgrado
    val areas: List<String> = emptyList(), // ej. "Ingeniería y tecnología"
    val objetivos: List<String>,   // claves: estudiar_exterior, financiar_matricula, investigacion
    val fechaCierre: String,       // AAAA-MM-DD o vacía
    val fechaCierreTexto: String,  // texto original de la fuente
    val requisitos: List<String> = emptyList(),
    val beneficios: String = "",
    val enlace: String,
    val fuente: String,
    // Condiciones del perfil que dice la convocatoria (vacío o 0 = no dice nada).
    val localidades: List<String> = emptyList(), // ej. "Bosa": solo para quienes viven ahí
    val puntajeMinimo: Int = 0,                  // puntaje mínimo en Saber 11
    val edadMaxima: Int = 0,
    val estratos: List<Int> = emptyList(),
) {
    val esCurso: Boolean get() = tipo == "curso"
    val esPregrado: Boolean get() = !esCurso && ("pregrado" in niveles || "bachiller" in niveles)
}

// Una fuente de datos y su licencia (para mostrar los créditos).
data class Fuente(val nombre: String, val licencia: String)

// Todo el contenido del archivo becas.json.
data class ListaBecas(
    val fechaActualizacion: String,
    val fuentes: List<Fuente>,
    val becas: List<Beca>,
)

// Convierte el texto de becas.json en una ListaBecas. Lanza un error si el texto no es válido.
fun leerBecasJson(texto: String): ListaBecas {
    val raiz = JSONObject(texto)
    val becas = raiz.getJSONArray("becas")
    val fuentes = raiz.optJSONArray("fuentes") ?: JSONArray()
    return ListaBecas(
        fechaActualizacion = raiz.optString("fechaActualizacion"),
        fuentes = List(fuentes.length()) { i ->
            val f = fuentes.getJSONObject(i)
            Fuente(f.optString("nombre"), f.optString("licencia"))
        },
        becas = List(becas.length()) { i ->
            val b = becas.getJSONObject(i)
            Beca(
                id = b.getString("id"),
                tipo = b.optString("tipo", "beca"),
                nombre = b.getString("nombre"),
                descripcion = b.optString("descripcion"),
                paises = b.optJSONArray("pais").aLista(),
                niveles = b.optJSONArray("nivel").aLista(),
                areas = b.optJSONArray("area").aLista(),
                objetivos = b.optJSONArray("objetivo").aLista(),
                fechaCierre = b.optString("fechaCierre"),
                fechaCierreTexto = b.optString("fechaCierreTexto"),
                requisitos = b.optJSONArray("requisitos").aLista(),
                beneficios = b.optString("beneficios"),
                enlace = b.optString("enlace"),
                fuente = b.optString("fuente"),
                localidades = b.optJSONArray("localidades").aLista(),
                puntajeMinimo = b.optInt("puntajeMinimo"),
                edadMaxima = b.optInt("edadMaxima"),
                estratos = b.optJSONArray("estratos").let { e -> List(e?.length() ?: 0) { e!!.getInt(it) } },
            )
        },
    )
}

private fun JSONArray?.aLista(): List<String> =
    if (this == null) emptyList() else List(length()) { getString(it) }
