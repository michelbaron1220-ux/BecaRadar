package com.michel.becaradar.data

// Nivel educativo. "clave" es la misma palabra que usa becas.json.
enum class Nivel(val clave: String, val etiqueta: String) {
    BACHILLER("bachiller", "Bachiller"),
    PREGRADO("pregrado", "Pregrado"),
    POSGRADO("posgrado", "Posgrado"),
}

// Objetivo de la persona. "clave" es la misma palabra que usa becas.json.
enum class Objetivo(val clave: String, val etiqueta: String) {
    ESTUDIAR_EXTERIOR("estudiar_exterior", "Estudiar en el exterior"),
    FINANCIAR_MATRICULA("financiar_matricula", "Financiar la matrícula"),
    INVESTIGACION("investigacion", "Investigación"),
    OTRO("otro", "Otro"),
}

// Las 20 localidades de Bogotá (algunas becas son solo para quienes viven en una localidad).
val LOCALIDADES = listOf(
    "Usaquén", "Chapinero", "Santa Fe", "San Cristóbal", "Usme", "Tunjuelito", "Bosa", "Kennedy",
    "Fontibón", "Engativá", "Suba", "Barrios Unidos", "Teusaquillo", "Los Mártires", "Antonio Nariño",
    "Puente Aranda", "La Candelaria", "Rafael Uribe Uribe", "Ciudad Bolívar", "Sumapaz",
)

// Perfil de la persona. Se guarda solo en el celular.
data class Perfil(
    val carrera: String,
    val nivel: Nivel,
    val objetivo: Objetivo,
    val pais: String,
    val localidad: String = "",  // opcional: localidad de Bogotá donde vive ("" = no dijo)
    val puntajeSaber: Int = 0,   // opcional: puntaje global Saber 11 (0 = no dijo)
)
