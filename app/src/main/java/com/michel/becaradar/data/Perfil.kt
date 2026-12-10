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

// Perfil de la persona. Se guarda solo en el celular.
data class Perfil(
    val carrera: String,
    val nivel: Nivel,
    val objetivo: Objetivo,
    val pais: String,
)
