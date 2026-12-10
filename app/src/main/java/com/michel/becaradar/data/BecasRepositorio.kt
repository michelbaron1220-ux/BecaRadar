package com.michel.becaradar.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

// Dirección del archivo que publica el recolector (GitHub Pages).
private const val URL_BECAS = "https://michelbaron1220-ux.github.io/BecaRadar/becas.json"

// Resultado de cargar las becas. "desdeCopia" = true si no hubo internet y se usó la copia guardada.
data class ResultadoBecas(val lista: ListaBecas, val desdeCopia: Boolean)

// Descarga becas.json y guarda una copia en el celular para usarla sin internet.
class BecasRepositorio(context: Context) {

    private val copia = File(context.filesDir, "becas.json")

    // Lanza un error solo si no hay internet Y tampoco hay copia guardada.
    suspend fun cargar(): ResultadoBecas = withContext(Dispatchers.IO) {
        try {
            val texto = descargar()
            val lista = leerBecasJson(texto) // si el archivo viene dañado, no se guarda
            copia.writeText(texto)
            ResultadoBecas(lista, desdeCopia = false)
        } catch (e: Exception) {
            if (!copia.exists()) throw e
            ResultadoBecas(leerBecasJson(copia.readText()), desdeCopia = true)
        }
    }

    private fun descargar(): String {
        val conexion = URL(URL_BECAS).openConnection() as HttpURLConnection
        try {
            conexion.connectTimeout = 10_000
            conexion.readTimeout = 15_000
            conexion.useCaches = false
            if (conexion.responseCode != HttpURLConnection.HTTP_OK) {
                error("Respuesta del servidor: ${conexion.responseCode}")
            }
            return conexion.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conexion.disconnect()
        }
    }
}
