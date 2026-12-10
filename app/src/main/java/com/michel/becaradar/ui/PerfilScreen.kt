package com.michel.becaradar.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.michel.becaradar.data.Nivel
import com.michel.becaradar.data.Objetivo
import com.michel.becaradar.data.Perfil
import com.michel.becaradar.ui.theme.BecaRadarTheme

// Formulario del perfil (onboarding). Si "actual" no es null, se está editando.
@Composable
fun PerfilScreen(
    actual: Perfil?,
    onGuardar: (Perfil) -> Unit,
    modifier: Modifier = Modifier,
) {
    var carrera by rememberSaveable { mutableStateOf(actual?.carrera ?: "") }
    var nivel by rememberSaveable { mutableStateOf(actual?.nivel) }
    var objetivo by rememberSaveable { mutableStateOf(actual?.objetivo) }
    var pais by rememberSaveable { mutableStateOf(actual?.pais ?: "Colombia") }

    val completo = carrera.isNotBlank() && pais.isNotBlank() && nivel != null && objetivo != null

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Cuéntanos sobre ti", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Así te mostramos primero las becas que más te sirven. " +
                "Tu perfil se guarda solo en este celular.",
            style = MaterialTheme.typography.bodyMedium,
        )

        OutlinedTextField(
            value = carrera,
            onValueChange = { carrera = it },
            label = { Text("Carrera o área de estudio") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
        )

        Text("Nivel educativo", style = MaterialTheme.typography.titleMedium)
        Nivel.entries.forEach { opcion ->
            Opcion(texto = opcion.etiqueta, seleccionada = nivel == opcion) { nivel = opcion }
        }

        Text("Objetivo", style = MaterialTheme.typography.titleMedium)
        Objetivo.entries.forEach { opcion ->
            Opcion(texto = opcion.etiqueta, seleccionada = objetivo == opcion) { objetivo = opcion }
        }

        OutlinedTextField(
            value = pais,
            onValueChange = { pais = it },
            label = { Text("País donde vives") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                onGuardar(Perfil(carrera.trim(), nivel!!, objetivo!!, pais.trim()))
            },
            enabled = completo,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Guardar")
        }
    }
}

// Una fila con botón de opción (se puede tocar toda la fila).
@Composable
private fun Opcion(texto: String, seleccionada: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = seleccionada, onClick = onClick, role = Role.RadioButton),
    ) {
        RadioButton(selected = seleccionada, onClick = null)
        Text(texto, modifier = Modifier.padding(start = 8.dp))
    }
}

@Preview(showBackground = true)
@Composable
private fun PerfilScreenPreview() {
    BecaRadarTheme {
        PerfilScreen(actual = null, onGuardar = {})
    }
}
