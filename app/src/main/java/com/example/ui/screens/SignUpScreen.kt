package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ConciergeViewModel
import com.example.ui.components.HeaderBranding


@Composable
fun SignUpScreen(
  viewModel: ConciergeViewModel,
  onNavigateToLogin: () -> Unit,
  onCloseClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val name by viewModel.signupName.collectAsState()
  val email by viewModel.signupEmail.collectAsState()
  val contact by viewModel.signupContact.collectAsState()
  val address by viewModel.signupAddress.collectAsState()
  val password by viewModel.signupPassword.collectAsState()
  val confirmPassword by viewModel.signupConfirmPassword.collectAsState()
  val signupError by viewModel.signupError.collectAsState()

  var isPasswordVisible by remember { mutableStateOf(false) }
  var isConfirmPasswordVisible by remember { mutableStateOf(false) }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Top Navigation header (branding + Close button)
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
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          HeaderBranding()
        }

        IconButton(
          onClick = { onCloseClick() },
          modifier = Modifier.testTag("close_signup_button")
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Close signup, return to previous",
            tint = MaterialTheme.colorScheme.onSurface
          )
        }
      }

      // Divider
      Spacer(
        modifier = Modifier
          .fillMaxWidth()
          .height(1.dp)
          .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
      )

      // Scrolling input content
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .verticalScroll(rememberScrollState())
          .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
          .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        
        // Header
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Text(
            text = "Create Account",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Join VoiceService for premium home concierge at your fingertips.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
          )
        }

        // Signup form container card structure (matching the border outline in screenshot)
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .border(
              width = 1.dp,
              color = MaterialTheme.colorScheme.outlineVariant,
              shape = RoundedCornerShape(12.dp)
            ),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
          ),
          shape = RoundedCornerShape(12.dp)
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
          ) {
            
            // Error Panel inside form
            signupError?.let { errorText ->
              Card(
                colors = CardDefaults.cardColors(
                  containerColor = MaterialTheme.colorScheme.errorContainer
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
              ) {
                Text(
                  text = errorText,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                  modifier = Modifier.padding(12.dp)
                )
              }
            }

            // Full Name Input
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "Full Name",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              OutlinedTextField(
                value = name,
                onValueChange = { viewModel.signupName.value = it },
                placeholder = { Text("John Doe") },
                singleLine = true,
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary
                  )
                },
                modifier = Modifier.fillMaxWidth().testTag("name_input"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = MaterialTheme.colorScheme.primary,
                  unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                  focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                  unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
              )
            }

            // Email Id Input
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "Email Id",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              OutlinedTextField(
                value = email,
                onValueChange = { viewModel.signupEmail.value = it },
                placeholder = { Text("john@example.com") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Default.Mail,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary
                  )
                },
                modifier = Modifier.fillMaxWidth().testTag("email_input"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = MaterialTheme.colorScheme.primary,
                  unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                  focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                  unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
              )
            }

            // Contact Number Input
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "Contact Number",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              OutlinedTextField(
                value = contact,
                onValueChange = { viewModel.signupContact.value = it },
                placeholder = { Text("+1 (555) 000-0000") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Default.Call,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary
                  )
                },
                modifier = Modifier.fillMaxWidth().testTag("contact_input"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = MaterialTheme.colorScheme.primary,
                  unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                  focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                  unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
              )
            }

            // Home Address Input
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "Home Address",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              OutlinedTextField(
                value = address,
                onValueChange = { viewModel.signupAddress.value = it },
                placeholder = { Text("123 Luxury Ave, Suite 400") },
                singleLine = true,
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary
                  )
                },
                modifier = Modifier.fillMaxWidth().testTag("address_input"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = MaterialTheme.colorScheme.primary,
                  unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                  focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                  unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
              )
            }

            // Passwords Row/Stack layout
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              // Password
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text = "Password",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                  value = password,
                  onValueChange = { viewModel.signupPassword.value = it },
                  placeholder = { Text("••••••••") },
                  singleLine = true,
                  visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                  trailingIcon = {
                    IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                      Icon(
                        imageVector = if (isPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                      )
                    }
                  },
                  modifier = Modifier.fillMaxWidth().testTag("signup_password_input"),
                  shape = RoundedCornerShape(12.dp),
                  colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                  )
                )
              }

              // Confirm Password
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text = "Confirm Password",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                  value = confirmPassword,
                  onValueChange = { viewModel.signupConfirmPassword.value = it },
                  placeholder = { Text("••••••••") },
                  singleLine = true,
                  visualTransformation = if (isConfirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                  trailingIcon = {
                    IconButton(onClick = { isConfirmPasswordVisible = !isConfirmPasswordVisible }) {
                      Icon(
                        imageVector = if (isConfirmPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                      )
                    }
                  },
                  modifier = Modifier.fillMaxWidth().testTag("signup_confirm_password_input"),
                  shape = RoundedCornerShape(12.dp),
                  colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                  )
                )
              }
            }

            // Sign Up action button
            Spacer(modifier = Modifier.height(6.dp))
            Button(
              onClick = { viewModel.handleSignup() },
              modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("submit_signup_button"),
              colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
              contentPadding = PaddingValues(),
              shape = RoundedCornerShape(12.dp)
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
                    shape = RoundedCornerShape(12.dp)
                  ),
                contentAlignment = Alignment.Center
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Text(
                    text = "Sign Up",
                    style = MaterialTheme.typography.labelLarge.copy(
                      color = Color.White,
                      fontWeight = FontWeight.Bold,
                      fontSize = 16.sp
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
          }
        }

        // Already have an account footer links
        Row(
          modifier = Modifier.padding(vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Already have an account?",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Login",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
              .clickable { onNavigateToLogin() }
              .testTag("goto_login_button")
          )
        }
      }
    }
  }
}
