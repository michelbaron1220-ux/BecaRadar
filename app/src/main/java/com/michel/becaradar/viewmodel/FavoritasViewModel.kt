package com.michel.becaradar.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.michel.becaradar.data.FavoritasRepositorio
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FavoritasViewModel(application: Application) : AndroidViewModel(application) {

    private val repositorio = FavoritasRepositorio(application)

    // Identificadores de las becas guardadas.
    val favoritas: StateFlow<Set<String>> =
        repositorio.favoritas.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    fun alternar(id: String) {
        viewModelScope.launch { repositorio.alternar(id) }
    }

    fun quitar(ids: Set<String>) {
        viewModelScope.launch { repositorio.quitar(ids) }
    }
}
