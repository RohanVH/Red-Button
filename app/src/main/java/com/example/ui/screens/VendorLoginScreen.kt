package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ConciergeViewModel
import com.example.ui.components.HeaderBranding

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VendorLoginScreen(
  viewModel: ConciergeViewModel,
  onNavigateToRegister: () -> Unit,
  onNavigateToUserLogin: () -> Unit,
  modifier: Modifier = Modifier
) {
  val email by viewModel.loginEmail.collectAsState()
  val password by viewModel.loginPassword.collectAsState()
  val loginError by viewModel.loginError.collectAsState()
  val signupSuccessMessage by viewModel.signupSuccessMessage.collectAsState()

  var isPasswordVisible by remember { mutableStateOf(false) }

  Scaffold(
    topBar = {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(MaterialTheme.colorScheme.surface)
          .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
          .height(64.dp)
          .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
          IconButton(
            onClick = { onNavigateToUserLogin() },
            modifier = Modifier.testTag("vendor_login_back_button")
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Default.ArrowBack,
              contentDescription = "Return to User Account Login Screen",
              tint = MaterialTheme.colorScheme.onSurface
            )
          }
          HeaderBranding()
        }
      }
    }
  ) { paddingValues ->
    Box(
      modifier = modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .padding(paddingValues)
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
      ) {
        // Divider line separating top bar
        Spacer(
          modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        )

        // Main Content Scroll Container
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .padding(horizontal = 24.dp, vertical = 28.dp),
          verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
          // Welcome Header
          Column(modifier = Modifier.padding(top = 12.dp)) {
            Text(
              text = "Welcome Back, Partner",
              style = MaterialTheme.typography.headlineLarge,
              color = MaterialTheme.colorScheme.onSurface,
              fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "Log in to manage your high-end home services and dispatch requests.",
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.secondary,
              lineHeight = 24.sp
            )
          }

          // Onboarding success banner (if registration completed)
          signupSuccessMessage?.let { successText ->
            Card(
              modifier = Modifier.fillMaxWidth().testTag("vendor_login_success_card"),
              colors = CardDefaults.cardColors(
                containerColor = Color(0xFFE8F5E9)
              ),
              shape = RoundedCornerShape(12.dp)
            ) {
              Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.CheckCircle,
                  contentDescription = null,
                  tint = Color(0xFF2E7D32)
                )
                Text(
                  text = successText,
                  style = MaterialTheme.typography.bodyMedium,
                  color = Color(0xFF1B5E20),
                  fontWeight = FontWeight.Medium
                )
              }
            }
          }

          // Error notifications (if logged input fails)
          loginError?.let { errorText ->
            Card(
              modifier = Modifier.fillMaxWidth().testTag("vendor_login_error_card"),
              colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer
              ),
              shape = RoundedCornerShape(12.dp)
            ) {
              Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.Error,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.error
                )
                Text(
                  text = errorText,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onErrorContainer
                )
              }
            }
          }

          // Core Portal Form Card Section (Direct, no bulky white card wrapper)
          Column(
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            // Work Email Field
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = "Work Email",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp)
              )
              TextField(
                value = email,
                onValueChange = { viewModel.loginEmail.value = it },
                placeholder = { Text("name@company.com") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("vendor_login_email"),
                colors = TextFieldDefaults.colors(
                  focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                  unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                  focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                  unfocusedIndicatorColor = MaterialTheme.colorScheme.secondary,
                  focusedTextColor = MaterialTheme.colorScheme.onSurface,
                  unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                ),
                shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
              )
            }

            // Password Field with Forgot Password
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "Password",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(start = 4.dp)
                )
                Text(
                  text = "Forgot Password?",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier
                    .clickable { viewModel.handleForgotPassword() }
                    .padding(end = 4.dp)
                )
              }
              TextField(
                value = password,
                onValueChange = { viewModel.loginPassword.value = it },
                placeholder = { Text("••••••••") },
                singleLine = true,
                visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                  IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                    Icon(
                      imageVector = if (isPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                      contentDescription = if (isPasswordVisible) "Hide password" else "Show password",
                      tint = MaterialTheme.colorScheme.secondary
                    )
                  }
                },
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("vendor_login_password"),
                colors = TextFieldDefaults.colors(
                  focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                  unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                  focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                  unfocusedIndicatorColor = MaterialTheme.colorScheme.secondary,
                  focusedTextColor = MaterialTheme.colorScheme.onSurface,
                  unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                ),
                shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
              )
            }
          }

          // Login Action Button: Smooth Gradient styled pill Red Button
          Spacer(modifier = Modifier.height(12.dp))
          Button(
            onClick = { viewModel.handleLogin(isVendor = true) },
            modifier = Modifier
              .fillMaxWidth()
              .height(56.dp)
              .testTag("vendor_login_action_button"),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            contentPadding = PaddingValues(),
            shape = RoundedCornerShape(9999.dp)
          ) {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .background(
                  brush = Brush.verticalGradient(
                    colors = listOf(
                      Color(0xFFE53935),
                      Color(0xFFD32F2F)
                    )
                  ),
                  shape = RoundedCornerShape(9999.dp)
                ),
              contentAlignment = Alignment.Center
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Text(
                  text = "Login as Partner",
                  style = MaterialTheme.typography.titleLarge.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                  )
                )
                Icon(
                  imageVector = Icons.AutoMirrored.Default.ArrowForward,
                  contentDescription = null,
                  tint = Color.White
                )
              }
            }
          }

          // Registration Join Network trigger
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center
            ) {
              Text(
                text = "Want to grow your business?",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Join our Network",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                  .clickable { onNavigateToRegister() }
                  .testTag("vendor_goto_reg")
              )
            }
          }
        }
      }

      // Bottom Ambient Glowing Gradient
      Box(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .height(80.dp)
          .background(
            brush = Brush.verticalGradient(
              colors = listOf(
                Color.Transparent,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)
              )
            )
          )
      )
    }
  }
}
