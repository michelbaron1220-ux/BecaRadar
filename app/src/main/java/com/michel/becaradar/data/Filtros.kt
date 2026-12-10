package com.michel.becaradar.data

// Búsqueda y filtros elegidos en la lista. null = "todos".
data class Filtros(
    val texto: String = "",
    val pais: String? = null,
    val nivel: Nivel? = null,
    val area: String? = null,
) {
    val activos: Boolean get() = texto.isNotBlank() || pais != null || nivel != null || area != null
}

// Deja solo las becas que cumplen la búsqueda (por nombre) y los filtros.
fun filtrar(becas: List<Beca>, filtros: Filtros): List<Beca> {
    val buscado = sinTildes(filtros.texto.trim())
    return becas.filter { beca ->
        (buscado.isEmpty() || buscado in sinTildes(beca.nombre)) &&
            (filtros.pais == null || filtros.pais in beca.paises) &&
            (filtros.nivel == null || filtros.nivel.clave in beca.niveles) &&
            (filtros.area == null || filtros.area in beca.areas)
    }
}

// Opciones de cada filtro, sacadas de las becas que existen (así nunca hay un filtro sin resultados).
fun paisesDisponibles(becas: List<Beca>): List<String> = becas.flatMap { it.paises }.distinct().sorted()

fun nivelesDisponibles(becas: List<Beca>): List<Nivel> =
    Nivel.entries.filter { nivel -> becas.any { nivel.clave in it.niveles } }

fun areasDisponibles(becas: List<Beca>): List<String> = becas.flatMap { it.areas }.distinct().sorted()
