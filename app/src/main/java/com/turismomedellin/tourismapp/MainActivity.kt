package com.turismomedellin.tourismapp
import com.turismomedellin.tourismapp.ui.ExploreMedellinScreen
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.google.firebase.FirebaseApp
import com.turismomedellin.tourismapp.ui.FavoritosScreen
import com.turismomedellin.tourismapp.ui.HomeScreen
import com.turismomedellin.tourismapp.ui.LoginScreen
import com.turismomedellin.tourismapp.ui.MapScreen
import com.turismomedellin.tourismapp.ui.ProfileScreen
import com.turismomedellin.tourismapp.ui.RegisterScreen
import com.turismomedellin.tourismapp.ui.UsersAdminScreen
import com.turismomedellin.tourismapp.ui.theme.TourismAppTheme
import com.turismomedellin.tourismapp.viewmodel.AuthViewModel
import com.turismomedellin.tourismapp.viewmodel.TouristPlacesViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseApp.initializeApp(this)
        enableEdgeToEdge()
        setContent {
            TourismAppTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    AppNavigation()
                }
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val authViewModel = AuthViewModel()
    val touristPlacesViewModel: TouristPlacesViewModel = viewModel()

    NavHost(
        navController = navController,
        startDestination = "login"
    ) {
        composable("login") {
            LoginScreen(
                onLoginSuccess = { navController.navigate("home") },
                onNavigateToRegister = { navController.navigate("register") }
            )
        }

        composable("register") {
            RegisterScreen(
                onRegisterSuccess = { navController.navigate("login") },
                onNavigateToLogin = { navController.navigate("login") }
            )
        }

        composable("home") {
            HomeScreen(
                onExplorar = { navController.navigate("map") },
                onFavoritos = { navController.navigate("favoritos") },
                onPerfil = { navController.navigate("profile") }
            )
        }

        composable("profile") {
            ProfileScreen(
                authViewModel = authViewModel,
                onLogout = {
                    navController.navigate("login") {
                        popUpTo("home") { inclusive = true }
                    }
                },
                onViewMap = { navController.navigate("map") },
                onAdminClick = { navController.navigate("admin") },
                onExploreClick = { navController.navigate("explore") },
                onPlacesStatusClick = { navController.navigate("map") }
            )
        }

        composable("map") {
            MapScreen()
        }

        composable("admin") {
            UsersAdminScreen()
        }

        composable("explore") {
            ExploreMedellinScreen(
                viewModel = touristPlacesViewModel,
                navController = navController
            )
        }

        // ✅ Pantalla de favoritos conectada
        composable("favoritos") {
            FavoritosScreen(
                onBack = { navController.popBackStack() },
                viewModel = touristPlacesViewModel
            )
        }

        composable("detalle/{id}") { backStackEntry ->
            val id = backStackEntry.arguments?.getString("id") ?: ""
            MapScreen()
        }
    }
}