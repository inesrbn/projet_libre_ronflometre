package com.example.ronflometre

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ronflometre.audio.EcouteService
import com.example.ronflometre.navigation.BarreDuBas
import com.example.ronflometre.navigation.NavGraph
import com.example.ronflometre.navigation.Routes
import com.example.ronflometre.ui.theme.RonflometreTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RonflometreTheme {
                val navController = rememberNavController()
                val entreeActuelle by navController.currentBackStackEntryAsState()
                val routeActuelle = entreeActuelle?.destination?.route

                val lifecycleOwner = LocalLifecycleOwner.current

                // Si une nuit est en cours au lancement/retour de l'app ou clic notification, on redirige vers NuitScreen
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            if (EcouteService.estEnService.value && navController.currentDestination?.route != Routes.NUIT) {
                                navController.navigate(Routes.NUIT) {
                                    popUpTo(Routes.SOMMEIL)
                                }
                            }
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        if (routeActuelle != Routes.NUIT) {
                            BarreDuBas(navController)
                        }
                    }
                ) { innerPadding ->
                    NavGraph(
                        navController = navController,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}
