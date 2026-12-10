package com.michel.becaradar.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.michel.becaradar.data.Perfil
import com.michel.becaradar.data.PerfilRepositorio
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// Lo que la app debe mostrar según el perfil.
sealed interface EstadoPerfil {
    data object Cargando : EstadoPerfil                       // leyendo el celular
    data class Formulario(val actual: Perfil?) : EstadoPerfil  // falta perfil o se está editando
    data class Listo(val perfil: Perfil) : EstadoPerfil        // perfil guardado
}

class PerfilViewModel(application: Application) : AndroidViewModel(application) {

    private val repositorio = PerfilRepositorio(application)
    private val editando = MutableStateFlow(false)

    val estado: StateFlow<EstadoPerfil> =
        combine(repositorio.perfil, editando) { perfil, editar ->
            when {
                perfil == null || editar -> EstadoPerfil.Formulario(perfil)
                else -> EstadoPerfil.Listo(perfil)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadoPerfil.Cargando)

    fun guardar(perfil: Perfil) {
        viewModelScope.launch {
            repositorio.guardar(perfil)
            editando.value = false
        }
    }

    fun editar() {
        editando.value = true
    }
}
