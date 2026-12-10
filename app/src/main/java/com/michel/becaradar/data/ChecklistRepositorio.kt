package com.michel.becaradar.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

// Una tarea del checklist de postulación (ej. "Certificado de notas").
data class Tarea(val texto: String, val hecha: Boolean)

// Archivo del celular donde se guardan los checklists.
private val Context.almacenChecklist: DataStore<Preferences> by preferencesDataStore(name = "checklist")

// Guarda el checklist de cada beca (solo en el celular).
// Si una beca todavía no tiene checklist guardado, se usan sus requisitos como tareas iniciales.
class ChecklistRepositorio(private val context: Context) {

    private fun clave(idBeca: String) = stringPreferencesKey("beca_$idBeca")

    fun tareas(idBeca: String, requisitos: List<String>): Flow<List<Tarea>> =
        context.almacenChecklist.data.map { datos -> leer(datos, idBeca, requisitos) }

    // Cambia la lista de tareas de una beca con la función "cambio" y la guarda.
    suspend fun modificar(idBeca: String, requisitos: List<String>, cambio: (List<Tarea>) -> List<Tarea>) {
        context.almacenChecklist.edit { datos: MutablePreferences ->
            val nuevas = cambio(leer(datos, idBeca, requisitos))
            datos[clave(idBeca)] = aJson(nuevas)
        }
    }

    private fun leer(datos: Preferences, idBeca: String, requisitos: List<String>): List<Tarea> {
        val texto = datos[clave(idBeca)] ?: return requisitos.map { Tarea(it, hecha = false) }
        val arreglo = JSONArray(texto)
        return List(arreglo.length()) { i ->
            val t = arreglo.getJSONObject(i)
            Tarea(t.getString("texto"), t.getBoolean("hecha"))
        }
    }

    private fun aJson(tareas: List<Tarea>): String {
        val arreglo = JSONArray()
        tareas.forEach { arreglo.put(JSONObject().put("texto", it.texto).put("hecha", it.hecha)) }
        return arreglo.toString()
    }
}
