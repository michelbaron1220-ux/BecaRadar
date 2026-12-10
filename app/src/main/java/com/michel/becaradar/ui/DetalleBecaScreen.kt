package com.michel.becaradar.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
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
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        ) {
            TextButton(onClick = onVolver) { Text("← Volver") }
            Spacer(Modifier.weight(1f))
            if (beca != null) BotonFavorita(esFavorita, onAlternarFavorita)
        }
        if (beca == null) {
            Box(Modifier.fillMaxSize().padding(24.dp), Alignment.Center) {
                Text("Esta beca ya no está disponible.")
            }
            return@Column
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(beca.nombre, style = MaterialTheme.typography.headlineSmall)

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("País: ${textoPaises(beca)}")
                Text("Nivel: ${textoNiveles(beca)}")
                Text(textoFecha(beca), fontWeight = FontWeight.SemiBold)
            }

            // Aviso destacado
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
            ) {
                Text(AVISO_VERIFICAR, modifier = Modifier.padding(12.dp), fontWeight = FontWeight.SemiBold)
            }

            if (beca.descripcion.isNotBlank()) {
                Seccion("Descripción") { Text(beca.descripcion) }
            }
            if (beca.requisitos.isNotEmpty()) {
                Seccion("Requisitos") { beca.requisitos.forEach { Text("• $it") } }
            }
            if (beca.beneficios.isNotBlank()) {
                Seccion("Beneficios") { Text(beca.beneficios) }
            }

            BotonPaginaOficial(beca.enlace)

            if (esFavorita) {
                checklist()
            } else {
                Text(
                    "Guarda esta beca con ♡ para armar tu checklist de postulación.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Text(
                "Fuente: ${beca.fuente} ($licenciaFuente)",
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@Composable
private fun Seccion(titulo: String, contenido: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(titulo, style = MaterialTheme.typography.titleMedium)
        contenido()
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
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text("Ver página oficial")
    }
    if (error) {
        Text("No se pudo abrir el enlace: $enlace", color = MaterialTheme.colorScheme.error)
    }
}

@Preview(showBackground = true)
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
