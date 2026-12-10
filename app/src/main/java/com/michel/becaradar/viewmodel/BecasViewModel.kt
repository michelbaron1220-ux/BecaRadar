package com.michel.becaradar.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.michel.becaradar.data.BecasRepositorio
import com.michel.becaradar.data.ListaBecas
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// Lo que muestra la pantalla de lista.
sealed interface EstadoBecas {
    data object Cargando : EstadoBecas
    data object SinDatos : EstadoBecas  // sin internet y sin copia guardada
    data class Listo(val lista: ListaBecas, val desdeCopia: Boolean) : EstadoBecas
}

class BecasViewModel(application: Application) : AndroidViewModel(application) {

    private val repositorio = BecasRepositorio(application)
    private val _estado = MutableStateFlow<EstadoBecas>(EstadoBecas.Cargando)
    val estado: StateFlow<EstadoBecas> = _estado

    init {
        cargar()
    }

    fun cargar() {
        _estado.value = EstadoBecas.Cargando
        viewModelScope.launch {
            _estado.value = try {
                val resultado = repositorio.cargar()
                EstadoBecas.Listo(resultado.lista, resultado.desdeCopia)
            } catch (e: Exception) {
                EstadoBecas.SinDatos
            }
        }
    }
}
