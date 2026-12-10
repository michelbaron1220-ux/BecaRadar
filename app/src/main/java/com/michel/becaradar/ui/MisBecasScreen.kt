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
import androidx.compose.ui.text.style.TextAlign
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
    if (estado !is EstadoBecas.Listo) {
        Box(modifier.fillMaxSize(), Alignment.Center) {
            if (estado is EstadoBecas.Cargando) CircularProgressIndicator()
            else Text("No pudimos cargar las becas. Revisa tu conexión.")
        }
        return
    }

    val guardadas = estado.lista.becas.filter { it.id in favoritas }
    // Favoritas que ya no vienen en el archivo (cerraron o la fuente las quitó).
    val noDisponibles = favoritas - estado.lista.becas.map { it.id }.toSet()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Text("Mis becas", style = MaterialTheme.typography.headlineMedium) }

        if (noDisponibles.isNotEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        Text(
                            if (noDisponibles.size == 1) "1 beca guardada ya no está disponible (puede haber cerrado)."
                            else "${noDisponibles.size} becas guardadas ya no están disponibles (pueden haber cerrado)."
                        )
                        TextButton(onClick = { onQuitar(noDisponibles) }) { Text("Quitar de Mis becas") }
                    }
                }
            }
        }

        if (guardadas.isEmpty()) {
            item {
                Text(
                    "Aún no tienes becas guardadas. Toca el ♡ en una beca para guardarla aquí.",
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
                )
            }
        } else {
            item { Text(AVISO_VERIFICAR, style = MaterialTheme.typography.bodySmall) }
        }

        items(guardadas, key = { it.id }) { beca ->
            TarjetaBeca(
                beca = beca,
                esFavorita = true,
                onAlternarFavorita = { onAlternarFavorita(beca.id) },
                onClick = { onAbrirBeca(beca.id) },
            )
        }
    }
}
