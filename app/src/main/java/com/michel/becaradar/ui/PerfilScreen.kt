package com.michel.becaradar.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.michel.becaradar.R
import com.michel.becaradar.data.LOCALIDADES
import com.michel.becaradar.data.Nivel
import com.michel.becaradar.data.Objetivo
import com.michel.becaradar.data.Perfil
import com.michel.becaradar.ui.theme.BecaRadarTheme

// Formulario del perfil (bienvenida). Si "actual" no es null, se está editando.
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
    var localidad by rememberSaveable { mutableStateOf(actual?.localidad ?: "") }
    var puntaje by rememberSaveable { mutableStateOf(actual?.puntajeSaber?.takeIf { it > 0 }?.toString() ?: "") }

    val completo = carrera.isNotBlank() && pais.isNotBlank() && nivel != null && objetivo != null

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Mascota y saludo
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(R.drawable.logo_cabeza), contentDescription = null, modifier = Modifier.size(110.dp))
            Text(
                if (actual == null) "Te damos la bienvenida a BecaRadar" else "Edita tu perfil",
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Text(
                "Cuéntanos sobre ti y te mostramos primero las becas que más te sirven. " +
                    "Tu perfil se guarda solo en este celular.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }

        CampoTexto("Carrera o área de estudio", carrera, KeyboardCapitalization.Sentences) { carrera = it }

        Text("Nivel educativo", style = MaterialTheme.typography.titleMedium)
        Nivel.entries.forEach { opcion ->
            Opcion(texto = opcion.etiqueta, seleccionada = nivel == opcion) { nivel = opcion }
        }

        Text("¿Qué buscas?", style = MaterialTheme.typography.titleMedium)
        Objetivo.entries.forEach { opcion ->
            Opcion(texto = opcion.etiqueta, seleccionada = objetivo == opcion) { objetivo = opcion }
        }

        CampoTexto("País donde vives", pais, KeyboardCapitalization.Words) { pais = it }

        Text("Opcional (para becas de Bogotá)", style = MaterialTheme.typography.titleMedium)
        MenuLocalidad(localidad) { localidad = it }
        OutlinedTextField(
            value = puntaje,
            onValueChange = { nuevo -> puntaje = nuevo.filter { it.isDigit() }.take(3) },
            label = { Text("Puntaje Saber 11 (si ya lo tienes)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = MaterialTheme.shapes.medium,
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(4.dp))
        Button(
            onClick = {
                val saber = puntaje.toIntOrNull()?.takeIf { it in 1..500 } ?: 0
                onGuardar(Perfil(carrera.trim(), nivel!!, objetivo!!, pais.trim(), localidad, saber))
            },
            enabled = completo,
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.fillMaxWidth().height(54.dp),
        ) {
            Text(if (actual == null) "Ver mis becas" else "Guardar cambios")
        }
    }
}

// Botón que abre la lista de localidades de Bogotá.
@Composable
private fun MenuLocalidad(elegida: String, onElegir: (String) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(
            onClick = { abierto = true },
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().height(54.dp),
        ) {
            Text(
                if (elegida.isEmpty()) "Localidad de Bogotá donde vives" else "Localidad: $elegida",
                modifier = Modifier.weight(1f),
            )
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            DropdownMenuItem(text = { Text("No vivo en Bogotá / prefiero no decir") }, onClick = {
                onElegir(""); abierto = false
            })
            LOCALIDADES.forEach { nombre ->
                DropdownMenuItem(text = { Text(nombre) }, onClick = { onElegir(nombre); abierto = false })
            }
        }
    }
}

@Composable
private fun CampoTexto(
    etiqueta: String,
    valor: String,
    mayusculas: KeyboardCapitalization,
    onCambio: (String) -> Unit,
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = mayusculas),
        shape = MaterialTheme.shapes.medium,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

// Opción en tarjeta redondeada: la elegida se pinta de durazno con borde naranja.
@Composable
private fun Opcion(texto: String, seleccionada: Boolean, onClick: () -> Unit) {
    val colores = MaterialTheme.colorScheme
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (seleccionada) colores.primaryContainer else colores.surfaceVariant,
            contentColor = if (seleccionada) colores.onPrimaryContainer else colores.onSurface,
        ),
        border = BorderStroke(1.5.dp, if (seleccionada) colores.primary else Color.Transparent),
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = seleccionada, onClick = onClick, role = Role.RadioButton),
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(texto, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            if (seleccionada) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = colores.primary)
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFF9F4)
@Composable
private fun PerfilScreenPreview() {
    BecaRadarTheme {
        PerfilScreen(actual = null, onGuardar = {})
    }
}
