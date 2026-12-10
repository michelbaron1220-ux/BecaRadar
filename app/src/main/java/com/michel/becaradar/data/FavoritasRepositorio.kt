package com.michel.becaradar.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Archivo del celular donde se guardan las favoritas.
private val Context.almacenFavoritas: DataStore<Preferences> by preferencesDataStore(name = "favoritas")

// Guarda los identificadores de las becas favoritas (solo en el celular).
class FavoritasRepositorio(private val context: Context) {

    private val IDS = stringSetPreferencesKey("ids")

    val favoritas: Flow<Set<String>> = context.almacenFavoritas.data.map { it[IDS] ?: emptySet() }

    // Si la beca estaba guardada la quita; si no, la guarda.
    suspend fun alternar(id: String) {
        context.almacenFavoritas.edit { datos ->
            val actuales = datos[IDS] ?: emptySet()
            datos[IDS] = if (id in actuales) actuales - id else actuales + id
        }
    }

    suspend fun quitar(ids: Set<String>) {
        context.almacenFavoritas.edit { datos ->
            datos[IDS] = (datos[IDS] ?: emptySet()) - ids
        }
    }
}
