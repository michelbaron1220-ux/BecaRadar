package com.michel.becaradar.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.michel.becaradar.viewmodel.EstadoBecas

// Pestaña "Mis becas": solo las becas guardadas con el corazón.
@Composable
fun MisBecasScreen(
    estado: EstadoBecas,
    favoritas: Set<String>,
    onAbrirBeca: (String) -> Unit,
    onAlternarFavorita: (String) -> Unit,
    onQuitar: (Set<String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (estado) {
        EstadoBecas.Cargando -> {
            Box(modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            return
        }
        EstadoBecas.SinDatos -> {
            MensajeConMascota("No pudimos cargar las becas. Revisa tu conexión.", modifier)
            return
        }
        is EstadoBecas.Listo -> Unit
    }

    val guardadas = estado.lista.becas.filter { it.id in favoritas }
    // Favoritas que ya no vienen en el archivo (cerraron o la fuente las quitó).
    val noDisponibles = favoritas - estado.lista.becas.map { it.id }.toSet()

    if (guardadas.isEmpty() && noDisponibles.isEmpty()) {
        MensajeConMascota(
            "Aún no tienes becas guardadas.\nToca el corazón en una beca para guardarla aquí.",
            modifier,
        )
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text("Mis becas", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Arma tu checklist dentro de cada beca.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (noDisponibles.isNotEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                ) {
                    Column(Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, end = 8.dp)) {
                        Text(
                            if (noDisponibles.size == 1) "1 beca guardada ya no está disponible (puede haber cerrado)."
                            else "${noDisponibles.size} becas guardadas ya no están disponibles (pueden haber cerrado).",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        TextButton(onClick = { onQuitar(noDisponibles) }) { Text("Quitar de Mis becas") }
                    }
                }
            }
        }

        items(guardadas, key = { it.id }) { beca ->
            TarjetaBeca(
                beca = beca,
                esFavorita = true,
                onAlternarFavorita = { onAlternarFavorita(beca.id) },
                onClick = { onAbrirBeca(beca.id) },
            )
        }

        item {
            Text(
                AVISO_VERIFICAR,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
