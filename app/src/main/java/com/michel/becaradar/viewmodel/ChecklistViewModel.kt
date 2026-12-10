package com.michel.becaradar.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.michel.becaradar.data.Beca
import com.michel.becaradar.data.ChecklistRepositorio
import com.michel.becaradar.data.Tarea
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class ChecklistViewModel(application: Application) : AndroidViewModel(application) {

    private val repositorio = ChecklistRepositorio(application)

    fun tareas(beca: Beca): Flow<List<Tarea>> = repositorio.tareas(beca.id, beca.requisitos)

    // Marca o desmarca la tarea número "indice".
    fun alternar(beca: Beca, indice: Int) = modificar(beca) { tareas ->
        tareas.mapIndexed { i, t -> if (i == indice) t.copy(hecha = !t.hecha) else t }
    }

    fun agregar(beca: Beca, texto: String) {
        if (texto.isBlank()) return
        modificar(beca) { tareas -> tareas + Tarea(texto.trim(), hecha = false) }
    }

    fun borrar(beca: Beca, indice: Int) = modificar(beca) { tareas ->
        tareas.filterIndexed { i, _ -> i != indice }
    }

    private fun modificar(beca: Beca, cambio: (List<Tarea>) -> List<Tarea>) {
        viewModelScope.launch { repositorio.modificar(beca.id, beca.requisitos, cambio) }
    }
}
