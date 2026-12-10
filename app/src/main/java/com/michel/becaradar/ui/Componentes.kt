package com.michel.becaradar.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.michel.becaradar.data.Beca

// Piezas de pantalla que se usan en varias pantallas.

// Tarjeta de una beca, con botón de corazón para guardarla.
@Composable
fun TarjetaBeca(
    beca: Beca,
    esFavorita: Boolean,
    onAlternarFavorita: () -> Unit,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 16.dp, end = 4.dp)) {
            Column(
                modifier = Modifier.weight(1f).padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    beca.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text("País: ${textoPaises(beca)}")
                Text("Nivel: ${textoNiveles(beca)}")
                Text(textoFecha(beca), fontWeight = FontWeight.SemiBold)
            }
            BotonFavorita(esFavorita, onAlternarFavorita)
        }
    }
}

// Corazón: ♥ = guardada, ♡ = no guardada.
@Composable
fun BotonFavorita(esFavorita: Boolean, onClick: () -> Unit) {
    val descripcion = if (esFavorita) "Quitar de Mis becas" else "Guardar en Mis becas"
    IconButton(onClick = onClick, modifier = Modifier.semantics { contentDescription = descripcion }) {
        Text(
            if (esFavorita) "♥" else "♡",
            fontSize = 26.sp,
            color = if (esFavorita) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
