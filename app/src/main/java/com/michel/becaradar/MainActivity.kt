package com.michel.becaradar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.michel.becaradar.data.Perfil
import com.michel.becaradar.data.Seccion
import com.michel.becaradar.ui.ChecklistSeccion
import com.michel.becaradar.ui.DetalleBecaScreen
import com.michel.becaradar.ui.ListaBecasScreen
import com.michel.becaradar.ui.MisBecasScreen
import com.michel.becaradar.ui.PerfilScreen
import com.michel.becaradar.ui.theme.BecaRadarTheme
import com.michel.becaradar.viewmodel.BecasViewModel
import com.michel.becaradar.viewmodel.ChecklistViewModel
import com.michel.becaradar.viewmodel.EstadoBecas
import com.michel.becaradar.viewmodel.EstadoPerfil
import com.michel.becaradar.viewmodel.FavoritasViewModel
import com.michel.becaradar.viewmodel.PerfilViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BecaRadarTheme {
                val perfilViewModel: PerfilViewModel = viewModel()
                val estado by perfilViewModel.estado.collectAsState()

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val modifier = Modifier.padding(innerPadding)
                    // Sin perfil (o editando) → formulario; con perfil → lista y detalle de becas.
                    when (val e = estado) {
                        EstadoPerfil.Cargando -> Box(modifier.fillMaxSize(), Alignment.Center) {
                            CircularProgressIndicator()
                        }
                        is EstadoPerfil.Formulario -> PerfilScreen(
                            actual = e.actual,
                            onGuardar = perfilViewModel::guardar,
                            modifier = modifier,
                        )
                        is EstadoPerfil.Listo -> NavegacionBecas(
                            perfil = e.perfil,
                            onEditarPerfil = perfilViewModel::editar,
                            modifier = modifier,
                        )
                    }
                }
            }
        }
    }
}

// Ícono de cada pestaña de la barra de abajo.
private fun iconoDe(seccion: Seccion): ImageVector = when (seccion) {
    Seccion.BECAS -> Icons.Filled.Home
    Seccion.PREGRADO -> Icons.Filled.Star
    Seccion.CURSOS -> Icons.Filled.Edit
}

// Pantallas: pestañas Becas, Pregrado, Cursos y Mis becas (barra de abajo) y "detalle/{id}".
// El botón atrás del celular vuelve a la pantalla anterior.
@Composable
private fun NavegacionBecas(
    perfil: Perfil,
    onEditarPerfil: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val becasViewModel: BecasViewModel = viewModel()
    val estadoBecas by becasViewModel.estado.collectAsState()
    val favoritasViewModel: FavoritasViewModel = viewModel()
    val favoritas by favoritasViewModel.favoritas.collectAsState()
    val checklistViewModel: ChecklistViewModel = viewModel()
    val navegador = rememberNavController()
    val rutaActual = navegador.currentBackStackEntryAsState().value?.destination?.route
    val abrirBeca = { id: String -> navegador.navigate("detalle/$id") }
    val rutasPestanas = Seccion.entries.map { it.ruta } + "misbecas"

    // Cambia de pestaña sin apilar pantallas y recordando dónde quedó cada una.
    fun irAPestana(ruta: String) {
        navegador.navigate(ruta) {
            popUpTo(navegador.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (rutaActual in rutasPestanas) {
                NavigationBar(
                    windowInsets = WindowInsets(0),
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Seccion.entries.forEach { seccion ->
                        NavigationBarItem(
                            selected = rutaActual == seccion.ruta,
                            onClick = { irAPestana(seccion.ruta) },
                            icon = { Icon(iconoDe(seccion), contentDescription = null) },
                            label = { Text(seccion.titulo) },
                        )
                    }
                    NavigationBarItem(
                        selected = rutaActual == "misbecas",
                        onClick = { irAPestana("misbecas") },
                        icon = { Icon(Icons.Filled.Favorite, contentDescription = null) },
                        label = { Text("Mis becas (${favoritas.size})") },
                    )
                }
            }
        },
    ) { relleno ->
        NavHost(navController = navegador, startDestination = "lista", modifier = Modifier.padding(relleno)) {
            // Una pestaña por sección: Becas ("lista"), Pregrado y Cursos.
            Seccion.entries.forEach { seccion ->
                composable(seccion.ruta) {
                    ListaBecasScreen(
                        estado = estadoBecas,
                        perfil = perfil,
                        onEditarPerfil = onEditarPerfil,
                        onReintentar = becasViewModel::cargar,
                        onAbrirBeca = abrirBeca,
                        favoritas = favoritas,
                        onAlternarFavorita = favoritasViewModel::alternar,
                        seccion = seccion,
                    )
                }
            }
            composable("misbecas") {
                MisBecasScreen(
                    estado = estadoBecas,
                    favoritas = favoritas,
                    onAbrirBeca = abrirBeca,
                    onAlternarFavorita = favoritasViewModel::alternar,
                    onQuitar = favoritasViewModel::quitar,
                )
            }
            composable("detalle/{id}") { entrada ->
                val id = entrada.arguments?.getString("id")
                val lista = (estadoBecas as? EstadoBecas.Listo)?.lista
                val beca = lista?.becas?.find { it.id == id }
                val licencia = lista?.fuentes?.find { it.nombre == beca?.fuente }?.licencia ?: ""
                DetalleBecaScreen(
                    beca = beca,
                    licenciaFuente = licencia,
                    esFavorita = id in favoritas,
                    onAlternarFavorita = { if (id != null) favoritasViewModel.alternar(id) },
                    onVolver = { navegador.popBackStack() },
                    checklist = {
                        if (beca != null) {
                            val tareas by remember(beca) { checklistViewModel.tareas(beca) }
                                .collectAsState(initial = emptyList())
                            ChecklistSeccion(
                                tareas = tareas,
                                onAlternar = { i -> checklistViewModel.alternar(beca, i) },
                                onAgregar = { texto -> checklistViewModel.agregar(beca, texto) },
                                onBorrar = { i -> checklistViewModel.borrar(beca, i) },
                            )
                        }
                    },
                )
            }
        }
    }
}
