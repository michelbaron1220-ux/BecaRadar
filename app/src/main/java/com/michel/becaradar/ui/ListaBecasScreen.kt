package com.michel.becaradar.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.michel.becaradar.data.Beca
import com.michel.becaradar.data.Filtros
import com.michel.becaradar.data.Fuente
import com.michel.becaradar.data.ListaBecas
import com.michel.becaradar.data.Nivel
import com.michel.becaradar.data.Objetivo
import com.michel.becaradar.data.Perfil
import com.michel.becaradar.data.Seccion
import com.michel.becaradar.data.areasDisponibles
import com.michel.becaradar.data.filtrar
import com.michel.becaradar.data.nivelesDisponibles
import com.michel.becaradar.data.ordenarPorPerfil
import com.michel.becaradar.data.paisesDisponibles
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
    favoritas: Set<String>,
    onAlternarFavorita: (String) -> Unit,
    modifier: Modifier = Modifier,
    seccion: Seccion = Seccion.BECAS,
) {
    when (estado) {
        EstadoBecas.Cargando -> Box(modifier.fillMaxSize(), Alignment.Center) {
            CircularProgressIndicator()
        }

        EstadoBecas.SinDatos -> MensajeConMascota(
            texto = "No pudimos descargar las becas. Revisa tu conexión a internet.",
            boton = "Reintentar",
            onBoton = onReintentar,
            modifier = modifier,
        )

        is EstadoBecas.Listo -> {
            // Búsqueda y filtros (se conservan al ir al detalle y volver).
            var texto by rememberSaveable { mutableStateOf("") }
            var pais by rememberSaveable { mutableStateOf<String?>(null) }
            var nivel by rememberSaveable { mutableStateOf<Nivel?>(null) }
            var area by rememberSaveable { mutableStateOf<String?>(null) }
            val filtros = Filtros(texto, pais, nivel, area)

            val todas = remember(estado.lista, seccion) { estado.lista.becas.filter(seccion::incluye) }
            val becas = remember(todas, perfil, filtros) { ordenarPorPerfil(filtrar(todas, filtros), perfil) }

            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item { Encabezado(perfil, seccion, onEditarPerfil) }
                item { Resumen(seccion.contador, cantidad = todas.size, guardadas = favoritas.size) }
                if (estado.desdeCopia) item { AvisoSinConexion(onReintentar) }
                item {
                    OutlinedTextField(
                        value = texto,
                        onValueChange = { texto = it },
                        placeholder = { Text("Buscar por nombre") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (texto.isNotEmpty()) {
                                IconButton(onClick = { texto = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Borrar búsqueda")
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedBorderColor = Color.Transparent,
                        ),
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(seccion.titulo, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                        Text(
                            "${becas.size} de ${todas.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (becas.isEmpty()) {
                    item {
                        Text(
                            if (filtros.activos) "Nada coincide con tu búsqueda o filtros." else seccion.vacio,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(becas, key = { it.id }) { beca ->
                    TarjetaBeca(
                        beca = beca,
                        esFavorita = beca.id in favoritas,
                        onAlternarFavorita = { onAlternarFavorita(beca.id) },
                        onClick = { onAbrirBeca(beca.id) },
                    )
                }
                item { PiePagina(estado.lista) }
            }
        }
    }
}

// Logo, saludo y botón para editar el perfil.
@Composable
private fun Encabezado(perfil: Perfil, seccion: Seccion, onEditarPerfil: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LogoBecaRadar()
            Spacer(Modifier.weight(1f))
            FilledTonalIconButton(onClick = onEditarPerfil) {
                Icon(Icons.Filled.Person, contentDescription = "Editar perfil")
            }
        }
        Column {
            Text(
                seccion.saludo,
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                "${perfil.carrera} · ${perfil.nivel.etiqueta} · ${perfil.objetivo.etiqueta}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// Dos tarjetas de resumen: cuántas hay en esta pestaña y cuántas guardaste.
@Composable
private fun Resumen(titulo: String, cantidad: Int, guardadas: Int) {
    val colores = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TarjetaResumen(titulo, cantidad, colores.primaryContainer, colores.onPrimaryContainer, Modifier.weight(1f))
        TarjetaResumen("Guardadas", guardadas, colores.secondaryContainer, colores.onSecondaryContainer, Modifier.weight(1f))
    }
}

@Composable
private fun TarjetaResumen(titulo: String, numero: Int, fondo: Color, texto: Color, modifier: Modifier) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = fondo, contentColor = texto),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(titulo, style = MaterialTheme.typography.labelMedium)
            Text("$numero", style = MaterialTheme.typography.displaySmall)
        }
    }
}

@Composable
private fun AvisoSinConexion(onReintentar: () -> Unit) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
    ) {
        Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Sin conexión: estás viendo la última copia guardada.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onReintentar) { Text("Reintentar") }
        }
    }
}

// Botón en forma de píldora que abre un menú para elegir una opción del filtro (o "Todos").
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
            label = { Text(if (elegido == null) nombre else etiqueta(elegido)) },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) },
            shape = MaterialTheme.shapes.extraLarge,
            colors = FilterChipDefaults.filterChipColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                selectedContainerColor = MaterialTheme.colorScheme.primary,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                selectedTrailingIconColor = MaterialTheme.colorScheme.onPrimary,
            ),
            border = null,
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

// Aviso de verificar, fecha de actualización y créditos de las fuentes.
@Composable
private fun PiePagina(lista: ListaBecas) {
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
                Icons.Filled.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp),
            )
            Text(AVISO_VERIFICAR, style = MaterialTheme.typography.labelMedium)
        }
        Text(
            "Actualizado: ${fechaLegible(lista.fechaActualizacion.take(10))}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            "Fuentes: " + lista.fuentes.joinToString { "${it.nombre} (${it.licencia})" },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFF9F4)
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
            favoritas = setOf("bog-0001"),
            onAlternarFavorita = {},
        )
    }
}
