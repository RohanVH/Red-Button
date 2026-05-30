package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.data.local.AppDatabase
import com.example.data.repository.ConciergeRepository
import com.example.ui.ConciergeViewModel
import com.example.ui.ConciergeViewModelFactory
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.SignUpScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    // 1. Initialize local SQLite Room persistence components
    val database = AppDatabase.getDatabase(applicationContext)
    val repository = ConciergeRepository(database.userDao(), database.requestDao())

    // 2. Instantiate central state coordinator ViewModel
    val factory = ConciergeViewModelFactory(application, repository)
    val viewModel = ViewModelProvider(this, factory)[ConciergeViewModel::class.java]

    setContent {
      MyApplicationTheme {
        val navController = rememberNavController()

        // 3. React to ViewModel emission transition events safely
        LaunchedEffect(Unit) {
          viewModel.navigationEvent.collect { destination ->
            navController.navigate(destination) {
              if (destination == "dashboard") {
                // Ensure auth screen is popped from backstack so user goes back to system launcher, not login forms
                popUpTo("login") { inclusive = true }
                popUpTo("signup") { inclusive = true }
              } else if (destination == "login") {
                popUpTo("dashboard") { inclusive = true }
              }
            }
          }
        }

        // 4. React to splash state timer
        val isSplashActive by viewModel.isSplashActive.collectAsState()
        val currentUser by viewModel.currentUser.collectAsState()

        LaunchedEffect(isSplashActive) {
          if (!isSplashActive) {
            val destination = if (currentUser != null) "dashboard" else "login"
            navController.navigate(destination) {
              popUpTo("splash") { inclusive = true }
            }
          }
        }

        // NavHost mapping the visual flows requested in mockups
        NavHost(
          navController = navController,
          startDestination = "splash",
          modifier = Modifier.fillMaxSize()
        ) {
          
          // Splash screen
          composable("splash") {
            SplashScreen(viewModel = viewModel)
          }

          // Login screen
          composable("login") {
            LoginScreen(
              viewModel = viewModel,
              onNavigateToSignUp = {
                viewModel.clearErrorStates()
                navController.navigate("signup")
              },
              onForgotPasswordClick = {
                // Friendly mock action trigger
                viewModel.loginError.value = "Credentials reset protocol sent to registered node address."
              }
            )
          }

          // Signup registration screen
          composable("signup") {
            SignUpScreen(
              viewModel = viewModel,
              onNavigateToLogin = {
                viewModel.clearErrorStates()
                navController.navigate("login")
              },
              onCloseClick = {
                viewModel.clearErrorStates()
                navController.navigate("login") {
                  popUpTo("signup") { inclusive = true }
                }
              }
            )
          }

          // Authenticated secure home services panel
          composable("dashboard") {
            DashboardScreen(viewModel = viewModel)
          }
        }
      }
    }
  }
}
