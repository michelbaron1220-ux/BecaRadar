package com.michel.becaradar.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.michel.becaradar.data.Tarea
import com.michel.becaradar.ui.theme.BecaRadarTheme

// Checklist de postulación: tareas para marcar, agregar y borrar, con barra de progreso.
@Composable
fun ChecklistSeccion(
    tareas: List<Tarea>,
    onAlternar: (Int) -> Unit,
    onAgregar: (String) -> Unit,
    onBorrar: (Int) -> Unit,
) {
    var nueva by rememberSaveable { mutableStateOf("") }
    val hechas = tareas.count { it.hecha }
    val agregar = {
        onAgregar(nueva)
        nueva = ""
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Mi checklist", style = MaterialTheme.typography.titleMedium)

            if (tareas.isEmpty()) {
                Text(
                    "Escribe los requisitos que pide la página oficial (ej. \"Certificado de notas\").",
                    style = MaterialTheme.typography.bodySmall,
                )
            } else {
                LinearProgressIndicator(
                    progress = { hechas.toFloat() / tareas.size },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("$hechas de ${tareas.size} listos", style = MaterialTheme.typography.bodySmall)
            }

            tareas.forEachIndexed { i, tarea ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = tarea.hecha, onCheckedChange = { onAlternar(i) })
                    Text(
                        tarea.texto,
                        textDecoration = if (tarea.hecha) TextDecoration.LineThrough else null,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = { onBorrar(i) },
                        modifier = Modifier.semantics { contentDescription = "Borrar ${tarea.texto}" },
                    ) { Text("✕") }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = nueva,
                    onValueChange = { nueva = it },
                    placeholder = { Text("Nueva tarea") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { agregar() }),
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = agregar, enabled = nueva.isNotBlank()) { Text("Agregar") }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ChecklistSeccionPreview() {
    BecaRadarTheme {
        ChecklistSeccion(
            tareas = listOf(Tarea("Certificado de notas", true), Tarea("Carta de motivación", false)),
            onAlternar = {}, onAgregar = {}, onBorrar = {},
        )
    }
}
