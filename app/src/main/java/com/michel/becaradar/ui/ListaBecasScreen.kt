package com.michel.becaradar.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.michel.becaradar.data.Beca
import com.michel.becaradar.data.Fuente
import com.michel.becaradar.data.ListaBecas
import com.michel.becaradar.data.Nivel
import com.michel.becaradar.data.Objetivo
import com.michel.becaradar.data.Perfil
import com.michel.becaradar.data.ordenarPorPerfil
import com.michel.becaradar.ui.theme.BecaRadarTheme
import com.michel.becaradar.viewmodel.EstadoBecas

// Pantalla principal: lista de becas reales ordenadas según el perfil.
@Composable
fun ListaBecasScreen(
    estado: EstadoBecas,
    perfil: Perfil,
    onEditarPerfil: () -> Unit,
    onReintentar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (estado) {
        EstadoBecas.Cargando -> Box(modifier.fillMaxSize(), Alignment.Center) {
            CircularProgressIndicator()
        }

        EstadoBecas.SinDatos -> Column(
            modifier = modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "No pudimos descargar las becas. Revisa tu conexión a internet.",
                textAlign = TextAlign.Center,
            )
            Button(onClick = onReintentar) { Text("Reintentar") }
        }

        is EstadoBecas.Listo -> {
            val becas = remember(estado.lista, perfil) { ordenarPorPerfil(estado.lista.becas, perfil) }
            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { Encabezado(estado.lista, estado.desdeCopia, onEditarPerfil, onReintentar) }
                if (becas.isEmpty()) {
                    item { Text("Por ahora no hay becas vigentes. Vuelve a revisar pronto.") }
                }
                items(becas, key = { it.id }) { beca -> TarjetaBeca(beca) }
                item { Creditos(estado.lista.fuentes) }
            }
        }
    }
}

@Composable
private fun Encabezado(
    lista: ListaBecas,
    desdeCopia: Boolean,
    onEditarPerfil: () -> Unit,
    onReintentar: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Becas para ti",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onEditarPerfil) { Text("Editar perfil") }
        }
        Text(
            "Actualizado: ${fechaLegible(lista.fechaActualizacion.take(10))}",
            style = MaterialTheme.typography.bodySmall,
        )
        if (desdeCopia) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Sin conexión: estás viendo la última copia guardada.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onReintentar) { Text("Reintentar") }
            }
        }
        Text(
            "Verifica fechas y requisitos en la página oficial antes de postularte.",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun TarjetaBeca(beca: Beca) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                beca.nombre,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text("País: ${beca.paises.joinToString().ifEmpty { "No indicado" }}")
            Text("Nivel: ${textoNiveles(beca.niveles)}")
            Text(textoFecha(beca), fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun Creditos(fuentes: List<Fuente>) {
    Text(
        "Fuente: " + fuentes.joinToString { "${it.nombre} (${it.licencia})" },
        style = MaterialTheme.typography.labelSmall,
        modifier = Modifier.padding(top = 8.dp),
    )
}

// ---------- Ayudas para mostrar textos ----------

private val MESES = listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic")

// "2026-12-10" -> "10 dic 2026". Si no se puede, devuelve el texto tal cual.
private fun fechaLegible(fecha: String): String {
    val partes = fecha.split("-")
    val mes = partes.getOrNull(1)?.toIntOrNull()
    if (partes.size != 3 || mes == null || mes !in 1..12) return fecha
    return "${partes[2].trimStart('0')} ${MESES[mes - 1]} ${partes[0]}"
}

private fun textoFecha(beca: Beca): String = when {
    beca.fechaCierre.isNotEmpty() -> "Cierra: ${fechaLegible(beca.fechaCierre)}"
    beca.fechaCierreTexto.isNotBlank() -> "Fecha: ${beca.fechaCierreTexto}"
    else -> "Fecha: ver página oficial"
}

private fun textoNiveles(claves: List<String>): String =
    Nivel.entries.filter { it.clave in claves }.joinToString { it.etiqueta }.ifEmpty { "No indicado" }

@Preview(showBackground = true)
@Composable
private fun ListaBecasScreenPreview() {
    val beca = Beca(
        id = "bog-0001", nombre = "Becas IUJ para programas de posgrado", descripcion = "",
        paises = listOf("Japón"), niveles = listOf("posgrado"), objetivos = emptyList(),
        fechaCierre = "", fechaCierreTexto = "Según calendario de admisión", enlace = "", fuente = "",
    )
    BecaRadarTheme {
        ListaBecasScreen(
            estado = EstadoBecas.Listo(
                ListaBecas("2026-12-10T07:43:41+00:00", listOf(Fuente("Boletín de Bogotá", "CC BY-SA 4.0")), listOf(beca)),
                desdeCopia = false,
            ),
            perfil = Perfil("Ingeniería", Nivel.POSGRADO, Objetivo.ESTUDIAR_EXTERIOR, "Colombia"),
            onEditarPerfil = {},
            onReintentar = {},
        )
    }
}
