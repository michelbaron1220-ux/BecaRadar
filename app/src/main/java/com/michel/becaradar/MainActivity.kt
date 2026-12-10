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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.michel.becaradar.ui.ListaBecasScreen
import com.michel.becaradar.ui.PerfilScreen
import com.michel.becaradar.ui.theme.BecaRadarTheme
import com.michel.becaradar.viewmodel.BecasViewModel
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
                    // Sin perfil (o editando) → formulario; con perfil → pantalla de perfil guardado.
                    when (val e = estado) {
                        EstadoPerfil.Cargando -> Box(modifier.fillMaxSize(), Alignment.Center) {
                            CircularProgressIndicator()
                        }
                        is EstadoPerfil.Formulario -> PerfilScreen(
                            actual = e.actual,
                            onGuardar = perfilViewModel::guardar,
                            modifier = modifier,
                        )
                        is EstadoPerfil.Listo -> {
                            val becasViewModel: BecasViewModel = viewModel()
                            val estadoBecas by becasViewModel.estado.collectAsState()
                            ListaBecasScreen(
                                estado = estadoBecas,
                                perfil = e.perfil,
                                onEditarPerfil = perfilViewModel::editar,
                                onReintentar = becasViewModel::cargar,
                                modifier = modifier,
                            )
                        }
                    }
                }
            }
        }
    }
}
