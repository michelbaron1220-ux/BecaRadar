package com.michel.becaradar.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.michel.becaradar.R
import com.michel.becaradar.data.Beca
import com.michel.becaradar.data.Nivel

// Piezas de pantalla que se usan en varias pantallas.

// Logo completo de BecaRadar (robot + nombre).
@Composable
fun LogoBecaRadar(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.logo_completo),
        contentDescription = "BecaRadar",
        modifier = modifier.height(36.dp),
    )
}

// La mascota (cabeza del robot) con un mensaje y, si se quiere, un botón.
// Se usa para pantallas vacías o sin conexión.
@Composable
fun MensajeConMascota(
    texto: String,
    modifier: Modifier = Modifier,
    boton: String? = null,
    onBoton: () -> Unit = {},
) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(painterResource(R.drawable.logo_cabeza), contentDescription = null, modifier = Modifier.size(120.dp))
        Text(texto, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
        if (boton != null) Button(onClick = onBoton) { Text(boton) }
    }
}

// Etiqueta redondeada de color (ej. "Posgrado", "Japón").
@Composable
fun Etiqueta(texto: String, fondo: Color, color: Color) {
    Text(
        texto,
        style = MaterialTheme.typography.labelMedium,
        color = color,
        modifier = Modifier
            .background(fondo, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 3.dp),
    )
}

// Etiquetas de nivel (moradas) y país (naranjas) de una beca.
@Composable
fun EtiquetasBeca(beca: Beca) {
    val colores = MaterialTheme.colorScheme
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Nivel.entries.filter { it.clave in beca.niveles }.forEach {
            Etiqueta(it.etiqueta, colores.secondaryContainer, colores.onSecondaryContainer)
        }
        beca.paises.forEach { Etiqueta(it, colores.primaryContainer, colores.onPrimaryContainer) }
    }
}

// Fecha de cierre con ícono de calendario.
@Composable
fun FilaFecha(beca: Beca) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(
            Icons.Filled.DateRange,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Text(
            textoFecha(beca),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// Tarjeta blanca de una beca, con corazón para guardarla.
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
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Row(Modifier.padding(start = 18.dp, top = 10.dp, bottom = 18.dp, end = 6.dp)) {
            Column(
                modifier = Modifier.weight(1f).padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    beca.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                EtiquetasBeca(beca)
                FilaFecha(beca)
            }
            BotonFavorita(esFavorita, onAlternarFavorita)
        }
    }
}

// Corazón: lleno = guardada, vacío = no guardada.
@Composable
fun BotonFavorita(esFavorita: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            imageVector = if (esFavorita) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            contentDescription = if (esFavorita) "Quitar de Mis becas" else "Guardar en Mis becas",
            tint = if (esFavorita) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
