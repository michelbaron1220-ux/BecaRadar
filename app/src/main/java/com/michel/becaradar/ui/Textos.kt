package com.michel.becaradar.ui

import com.michel.becaradar.data.Beca
import com.michel.becaradar.data.Nivel

// Ayudas para mostrar textos en las pantallas.

// Aviso obligatorio en cada beca (ver SPEC.md).
const val AVISO_VERIFICAR = "Verifica fechas y requisitos en la página oficial antes de postularte."

private val MESES = listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic")

// "2026-12-10" -> "10 dic 2026". Si no se puede, devuelve el texto tal cual.
fun fechaLegible(fecha: String): String {
    val partes = fecha.split("-")
    val mes = partes.getOrNull(1)?.toIntOrNull()
    if (partes.size != 3 || mes == null || mes !in 1..12) return fecha
    return "${partes[2].trimStart('0')} ${MESES[mes - 1]} ${partes[0]}"
}

fun textoFecha(beca: Beca): String = when {
    beca.fechaCierre.isNotEmpty() -> "Cierra: ${fechaLegible(beca.fechaCierre)}"
    beca.fechaCierreTexto.isNotBlank() -> "Fecha: ${beca.fechaCierreTexto}"
    else -> "Fecha: ver página oficial"
}

fun textoPaises(beca: Beca): String = beca.paises.joinToString().ifEmpty { "No indicado" }

fun textoNiveles(beca: Beca): String =
    Nivel.entries.filter { it.clave in beca.niveles }.joinToString { it.etiqueta }.ifEmpty { "No indicado" }
