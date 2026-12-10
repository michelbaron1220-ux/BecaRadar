package com.michel.becaradar.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.michel.becaradar.data.Beca
import com.michel.becaradar.data.Filtros
import com.michel.becaradar.data.Fuente
import com.michel.becaradar.data.areasDisponibles
import com.michel.becaradar.data.filtrar
import com.michel.becaradar.data.nivelesDisponibles
import com.michel.becaradar.data.paisesDisponibles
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
    onAbrirBeca: (String) -> Unit,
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
            // Búsqueda y filtros (se conservan al ir al detalle y volver).
            var texto by rememberSaveable { mutableStateOf("") }
            var pais by rememberSaveable { mutableStateOf<String?>(null) }
            var nivel by rememberSaveable { mutableStateOf<Nivel?>(null) }
            var area by rememberSaveable { mutableStateOf<String?>(null) }
            val filtros = Filtros(texto, pais, nivel, area)

            val todas = estado.lista.becas
            val becas = remember(todas, perfil, filtros) { ordenarPorPerfil(filtrar(todas, filtros), perfil) }

            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { Encabezado(estado.lista, estado.desdeCopia, onEditarPerfil, onReintentar) }
                item {
                    OutlinedTextField(
                        value = texto,
                        onValueChange = { texto = it },
                        placeholder = { Text("Buscar por nombre") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        MenuFiltro("País", pais, paisesDisponibles(todas), { it }) { pais = it }
                        MenuFiltro("Nivel", nivel, nivelesDisponibles(todas), { it.etiqueta }) { nivel = it }
                        MenuFiltro("Área", area, areasDisponibles(todas), { it }) { area = it }
                        if (filtros.activos) {
                            TextButton(onClick = {
                                texto = ""; pais = null; nivel = null; area = null
                            }) { Text("Quitar filtros") }
                        }
                    }
                }
                item {
                    Text("${becas.size} de ${todas.size} becas", style = MaterialTheme.typography.bodySmall)
                }
                if (becas.isEmpty()) {
                    item {
                        Text(
                            if (filtros.activos) "Ninguna beca coincide con tu búsqueda o filtros."
                            else "Por ahora no hay becas vigentes. Vuelve a revisar pronto."
                        )
                    }
                }
                items(becas, key = { it.id }) { beca -> TarjetaBeca(beca) { onAbrirBeca(beca.id) } }
                item { Creditos(estado.lista.fuentes) }
            }
        }
    }
}

// Botón que abre un menú para elegir una opción del filtro (o "Todos").
@Composable
private fun <T> MenuFiltro(
    nombre: String,
    elegido: T?,
    opciones: List<T>,
    etiqueta: (T) -> String,
    onElegir: (T?) -> Unit,
) {
    var abierto by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            selected = elegido != null,
            onClick = { abierto = true },
            label = { Text(if (elegido == null) "$nombre ▾" else "$nombre: ${etiqueta(elegido)} ▾") },
        )
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            DropdownMenuItem(text = { Text("Todos") }, onClick = { onElegir(null); abierto = false })
            opciones.forEach { opcion ->
                DropdownMenuItem(
                    text = { Text(etiqueta(opcion)) },
                    onClick = { onElegir(opcion); abierto = false },
                )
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
            AVISO_VERIFICAR,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun TarjetaBeca(beca: Beca, onClick: () -> Unit) {
    Card(
        onClick = onClick,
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
            Text("País: ${textoPaises(beca)}")
            Text("Nivel: ${textoNiveles(beca)}")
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
            onAbrirBeca = {},
        )
    }
}
