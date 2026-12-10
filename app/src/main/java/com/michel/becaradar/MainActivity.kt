package com.michel.becaradar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.michel.becaradar.data.Perfil
import com.michel.becaradar.ui.DetalleBecaScreen
import com.michel.becaradar.ui.ListaBecasScreen
import com.michel.becaradar.ui.PerfilScreen
import com.michel.becaradar.ui.theme.BecaRadarTheme
import com.michel.becaradar.viewmodel.BecasViewModel
import com.michel.becaradar.viewmodel.EstadoBecas
import com.michel.becaradar.viewmodel.EstadoPerfil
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

// Pantallas de becas: "lista" y "detalle/{id}". El botón atrás del celular vuelve a la lista.
@Composable
private fun NavegacionBecas(
    perfil: Perfil,
    onEditarPerfil: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val becasViewModel: BecasViewModel = viewModel()
    val estadoBecas by becasViewModel.estado.collectAsState()
    val navegador = rememberNavController()

    NavHost(navController = navegador, startDestination = "lista", modifier = modifier) {
        composable("lista") {
            ListaBecasScreen(
                estado = estadoBecas,
                perfil = perfil,
                onEditarPerfil = onEditarPerfil,
                onReintentar = becasViewModel::cargar,
                onAbrirBeca = { id -> navegador.navigate("detalle/$id") },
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
                onVolver = { navegador.popBackStack() },
            )
        }
    }
}
