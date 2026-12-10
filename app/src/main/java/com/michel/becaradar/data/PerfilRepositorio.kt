package com.michel.becaradar.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Archivo del celular donde se guarda el perfil.
private val Context.almacenPerfil: DataStore<Preferences> by preferencesDataStore(name = "perfil")

// Guarda y lee el perfil de la persona (solo en el celular).
class PerfilRepositorio(private val context: Context) {

    private object Claves {
        val CARRERA = stringPreferencesKey("carrera")
        val NIVEL = stringPreferencesKey("nivel")
        val OBJETIVO = stringPreferencesKey("objetivo")
        val PAIS = stringPreferencesKey("pais")
        val LOCALIDAD = stringPreferencesKey("localidad")
        val PUNTAJE_SABER = intPreferencesKey("puntaje_saber")
    }

    // Emite el perfil guardado, o null si todavía no hay uno.
    val perfil: Flow<Perfil?> = context.almacenPerfil.data.map { datos ->
        val carrera = datos[Claves.CARRERA]
        val nivel = Nivel.entries.find { it.clave == datos[Claves.NIVEL] }
        val objetivo = Objetivo.entries.find { it.clave == datos[Claves.OBJETIVO] }
        val pais = datos[Claves.PAIS]
        if (carrera == null || nivel == null || objetivo == null || pais == null) {
            null
        } else {
            Perfil(carrera, nivel, objetivo, pais, datos[Claves.LOCALIDAD] ?: "", datos[Claves.PUNTAJE_SABER] ?: 0)
        }
    }

    suspend fun guardar(perfil: Perfil) {
        context.almacenPerfil.edit { datos ->
            datos[Claves.CARRERA] = perfil.carrera
            datos[Claves.NIVEL] = perfil.nivel.clave
            datos[Claves.OBJETIVO] = perfil.objetivo.clave
            datos[Claves.PAIS] = perfil.pais
            datos[Claves.LOCALIDAD] = perfil.localidad
            datos[Claves.PUNTAJE_SABER] = perfil.puntajeSaber
        }
    }
}
