package com.michel.becaradar.data

import java.text.Normalizer

// Ordena las becas: primero las que más coinciden con el perfil;
// si empatan, la que cierra antes (las que no tienen fecha van al final).
fun ordenarPorPerfil(becas: List<Beca>, perfil: Perfil): List<Beca> =
    becas.sortedWith(
        compareByDescending<Beca> { puntaje(it, perfil) }
            .thenBy { it.fechaCierre.isEmpty() }
            .thenBy { it.fechaCierre }
            .thenBy { it.nombre }
    )

// Puntos de coincidencia entre una beca y el perfil.
fun puntaje(beca: Beca, perfil: Perfil): Int {
    var puntos = 0
    if (perfil.nivel.clave in beca.niveles) puntos += 3
    if (perfil.objetivo.clave in beca.objetivos) puntos += 2
    // Carrera: alguna palabra de la carrera (de 4 letras o más) aparece en el nombre o la descripción.
    val texto = sinTildes(beca.nombre + " " + beca.descripcion)
    val palabras = sinTildes(perfil.carrera).split(" ", ",", "/").filter { it.length >= 4 }
    if (palabras.any { it in texto }) puntos += 2
    // Becas solo para una localidad: suben si es la tuya y bajan si no.
    if (beca.localidades.isNotEmpty() && perfil.localidad.isNotEmpty()) {
        puntos += if (perfil.localidad in beca.localidades) 3 else -5
    }
    // Puntaje mínimo de Saber 11: suben si lo cumples y bajan si no.
    if (beca.puntajeMinimo > 0 && perfil.puntajeSaber > 0) {
        puntos += if (perfil.puntajeSaber >= beca.puntajeMinimo) 2 else -5
    }
    return puntos
}

// "Ingeniería" -> "ingenieria" (para comparar sin tildes ni mayúsculas).
fun sinTildes(texto: String): String =
    Normalizer.normalize(texto, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .lowercase()
