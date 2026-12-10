package com.michel.becaradar.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.michel.becaradar.data.Beca
import com.michel.becaradar.ui.theme.BecaRadarTheme

// Detalle de una beca: toda su información, el aviso y el botón a la página oficial.
// Si "beca" es null (por ejemplo, ya no está en la lista), muestra un mensaje.
@Composable
fun DetalleBecaScreen(
    beca: Beca?,
    licenciaFuente: String,
    esFavorita: Boolean,
    onAlternarFavorita: () -> Unit,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier,
    checklist: @Composable () -> Unit = {}, // se muestra solo si la beca está guardada
) {
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            IconButton(onClick = onVolver) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
            }
            Spacer(Modifier.weight(1f))
            if (beca != null) BotonFavorita(esFavorita, onAlternarFavorita)
        }
        if (beca == null) {
            MensajeConMascota("Esta beca ya no está disponible.")
            return@Column
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(beca.nombre, style = MaterialTheme.typography.headlineSmall)
            EtiquetasBeca(beca)
            FilaFecha(beca)
            CondicionesPerfil(beca)

            // Aviso destacado
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
            ) {
                Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text(AVISO_VERIFICAR, style = MaterialTheme.typography.labelLarge)
                }
            }

            BotonPaginaOficial(beca.enlace)

            if (beca.descripcion.isNotBlank()) {
                Seccion("Descripción") { Text(beca.descripcion) }
            }
            if (beca.requisitos.isNotEmpty()) {
                Seccion("Requisitos") { beca.requisitos.forEach { Text("• $it") } }
            }
            if (beca.beneficios.isNotBlank()) {
                Seccion("Beneficios") { Text(beca.beneficios) }
            }

            if (esFavorita) {
                checklist()
            } else {
                Text(
                    "Guarda ${if (beca.esCurso) "este curso" else "esta beca"} con el corazón para armar tu checklist.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                "Fuente: ${beca.fuente} ($licenciaFuente)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

// Condiciones de perfil que pide la convocatoria (localidad, puntaje, edad, estrato), si las dice.
@Composable
private fun CondicionesPerfil(beca: Beca) {
    val condiciones = buildList {
        if (beca.localidades.isNotEmpty()) add("Solo para quienes viven en: " + beca.localidades.joinToString())
        if (beca.puntajeMinimo > 0) add("Puntaje Saber 11 mínimo: ${beca.puntajeMinimo}")
        if (beca.edadMaxima > 0) add("Edad máxima: ${beca.edadMaxima} años")
        if (beca.estratos.isNotEmpty()) add("Estratos: " + beca.estratos.joinToString())
    }
    if (condiciones.isEmpty()) return
    Seccion("Condiciones") {
        condiciones.forEach { Text("• $it") }
        Text(
            "Detectadas automáticamente en el texto: confírmalas en la página oficial.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// Sección en tarjeta blanca con título.
@Composable
private fun Seccion(titulo: String, contenido: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium)
            contenido()
        }
    }
}

// Abre el enlace oficial en el navegador del celular.
@Composable
private fun BotonPaginaOficial(enlace: String) {
    val abridor = LocalUriHandler.current
    var error by remember { mutableStateOf(false) }
    Button(
        onClick = {
            error = try {
                abridor.openUri(enlace)
                false
            } catch (e: Exception) {
                true // no hay navegador o el enlace no es válido
            }
        },
        enabled = enlace.isNotBlank(),
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth().height(52.dp),
    ) {
        Text("Ver página oficial")
        Spacer(Modifier.size(8.dp))
        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
    }
    if (error) {
        Text("No se pudo abrir el enlace: $enlace", color = MaterialTheme.colorScheme.error)
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFF9F4)
@Composable
private fun DetalleBecaScreenPreview() {
    BecaRadarTheme {
        DetalleBecaScreen(
            beca = Beca(
                id = "bog-0001", nombre = "Becas IUJ para programas de posgrado",
                descripcion = "Becas para maestrías y doctorados en Japón.",
                paises = listOf("Japón"), niveles = listOf("posgrado"), objetivos = emptyList(),
                fechaCierre = "", fechaCierreTexto = "Según calendario de admisión",
                enlace = "https://bogota.gov.co", fuente = "Boletín de Bogotá",
            ),
            licenciaFuente = "CC BY-SA 4.0",
            esFavorita = true,
            onAlternarFavorita = {},
            onVolver = {},
        )
    }
}
