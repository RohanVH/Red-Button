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
import com.example.ui.screens.VendorLoginScreen
import com.example.ui.screens.VendorRegisterScreen
import com.example.ui.screens.AdminLoginScreen
import com.example.ui.screens.PermissionsScreen
import com.example.ui.theme.MyApplicationTheme

import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.core.app.ActivityCompat

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    // Initialize Firebase programmatically as a fallback safeguarding startup correctness
    try {
      if (com.google.firebase.FirebaseApp.getApps(applicationContext).isEmpty()) {
        val options = com.google.firebase.FirebaseOptions.Builder()
          .setApplicationId("1:1088853839454:android:3982f053062234ae712ecf")
          .setApiKey("AIzaSyDhIaiFG2fsPZEswRtS8lqAvWKOnPO4llQ")
          .setProjectId("red-button-5b726")
          .setStorageBucket("red-button-5b726.firebasestorage.app")
          .build()
        com.google.firebase.FirebaseApp.initializeApp(applicationContext, options)
      }
    } catch (e: Throwable) {
      android.util.Log.e("FirebaseInit", "Fallback manual initialization failed", e)
    }

    // 1. Initialize local SQLite Room persistence components
    val database = AppDatabase.getDatabase(applicationContext)
    val repository = ConciergeRepository(database.requestDao())

    // 2. Instantiate central state coordinator ViewModel
    val factory = ConciergeViewModelFactory(application, repository)
    val viewModel = ViewModelProvider(this, factory)[ConciergeViewModel::class.java]

    setContent {
      MyApplicationTheme {
        val navController = rememberNavController()

        // 3. React to ViewModel emission transition events safely
        LaunchedEffect(Unit) {
          viewModel.navigationEvent.collect { destination ->
            try {
              val currentRoute = navController.currentDestination?.route
              android.util.Log.d("MainActivity", "Transition Event collected: destination=$destination currentRoute=$currentRoute")
              if (destination == currentRoute) return@collect
              
              navController.navigate(destination) {
                launchSingleTop = true
                if (currentRoute != null) {
                  popUpTo(currentRoute) { inclusive = true }
                }
              }
            } catch (e: Throwable) {
              android.util.Log.e("MainActivity", "Exception handling navigationEvent to $destination", e)
            }
          }
        }

        // 4. React to splash state timer
        val isSplashActive by viewModel.isSplashActive.collectAsState()
        val currentUser by viewModel.currentUser.collectAsState()

        LaunchedEffect(isSplashActive) {
          if (!isSplashActive) {
            var navigated = false
            var attempts = 0
            while (!navigated && attempts < 30) {
              try {
                val currentRoute = navController.currentDestination?.route
                android.util.Log.d("MainActivity", "Splash timer check: attempts=$attempts, currentRoute=$currentRoute")
                if (currentRoute == "splash" || currentRoute == null) {
                  val appOpenedFirstTime = !viewModel.isOnboardingCompleted()
                  val isMicGranted = androidx.core.content.ContextCompat.checkSelfPermission(
                    this@MainActivity,
                    android.Manifest.permission.RECORD_AUDIO
                  ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                  
                  val destination = if (appOpenedFirstTime || !isMicGranted) {
                    "permissions_onboarding"
                  } else {
                    if (currentUser != null) "dashboard" else "login"
                  }
                  
                  navController.navigate(destination) {
                    launchSingleTop = true
                    popUpTo("splash") { inclusive = true }
                  }
                  navigated = true
                } else {
                  // Already navigated to somewhere else (e.g. login/dashboard)
                  navigated = true
                }
              } catch (e: Throwable) {
                attempts++
                android.util.Log.e("MainActivity", "Retrying navigation due to start-up latency (attempt $attempts)", e)
                kotlinx.coroutines.delay(100)
              }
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

          // Onboarding to configure access permissions safely
          composable("permissions_onboarding") {
            PermissionsScreen(
              viewModel = viewModel,
              onPermissionsResolved = {
                val destination = if (currentUser != null) "dashboard" else "login"
                navController.navigate(destination) {
                  popUpTo("permissions_onboarding") { inclusive = true }
                }
              }
            )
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
                viewModel.handleForgotPassword()
              }
            )
          }

          // Vendor registration / Onboarding portal
          composable("vendor_register") {
            VendorRegisterScreen(
              viewModel = viewModel,
              onNavigateToLogin = {
                viewModel.clearErrorStates()
                navController.navigate("vendor_login") {
                  popUpTo("vendor_register") { inclusive = true }
                }
              }
            )
          }

          // Vendor login screen
          composable("vendor_login") {
            VendorLoginScreen(
              viewModel = viewModel,
              onNavigateToRegister = {
                viewModel.clearErrorStates()
                navController.navigate("vendor_register")
              },
              onNavigateToUserLogin = {
                viewModel.clearErrorStates()
                navController.navigate("login") {
                  popUpTo("vendor_login") { inclusive = true }
                }
              }
            )
          }

          // Admin Login screen
          composable("admin_login") {
            AdminLoginScreen(
              viewModel = viewModel,
              onNavigateToUserLogin = {
                viewModel.clearErrorStates()
                navController.navigate("login") {
                  popUpTo("admin_login") { inclusive = true }
                }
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
