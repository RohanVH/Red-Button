package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminLoginScreen(
  viewModel: ConciergeViewModel,
  onNavigateToUserLogin: () -> Unit,
  modifier: Modifier = Modifier
) {
  val email by viewModel.loginEmail.collectAsState()
  val password by viewModel.loginPassword.collectAsState()
  val loginError by viewModel.loginError.collectAsState()

  var isPasswordVisible by remember { mutableStateOf(false) }
  var isTrustDeviceChecked by remember { mutableStateOf(false) }

  // Dark palette setup
  val darkBg = Color(0xFF121314)           // Cosmic tactical deep space black
  val darkCardBg = Color(0xFF1E2021)       // Smooth elevated cockpit dashboard surface
  val textPrimary = Color(0xFFFFFFFF)      // Pure white readable text
  val textSecondary = Color(0xFFA3A5A7)    // Clean tactical sub-labels
  val redHighlight = Color(0xFFE53935)     // Signature Crimson alert highlights
  val inputContainer = Color(0xFF292B2D)   // High-contrast integrated text field container
  val borderOutline = Color(0xFF333538)    // Subtle administrative interface panel partition
  val securityMuted = Color(0xFF888B8E)    // Technical status text

  Scaffold(
    topBar = {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(darkBg)
          .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
          .height(64.dp)
          .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(
          onClick = { onNavigateToUserLogin() },
          modifier = Modifier.testTag("admin_login_back_button")
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Default.ArrowBack,
            contentDescription = "Return to User Account Login Screen",
            tint = textPrimary
          )
        }
        Text(
          text = "Red Button Command Center",
          style = MaterialTheme.typography.titleMedium,
          color = textPrimary,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(start = 12.dp)
        )
      }
    }
  ) { paddingValues ->
    Box(
      modifier = modifier
        .fillMaxSize()
        .background(darkBg)
        .padding(paddingValues)
    ) {
      // Dynamic Cyber security Ambient Glow Effects
      Canvas(modifier = Modifier.fillMaxSize()) {
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color(0xFFE53935).copy(alpha = 0.12f), Color.Transparent),
            center = Offset(size.width * 0.9f, 0f),
            radius = size.width * 0.9f
          ),
          center = Offset(size.width * 0.9f, 0f),
          radius = size.width * 0.9f
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color(0xFF00799C).copy(alpha = 0.08f), Color.Transparent),
            center = Offset(0f, size.height),
            radius = size.width * 0.7f
          ),
          center = Offset(0f, size.height),
          radius = size.width * 0.7f
        )
      }

      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
          .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp)
      ) {
        // Branding Header (Red shield icon box, title & subtitle)
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.padding(top = 16.dp)
        ) {
          Box(
            modifier = Modifier
              .size(68.dp)
              .clip(RoundedCornerShape(20.dp))
              .background(
                brush = Brush.verticalGradient(
                  colors = listOf(Color(0xFFE53935), Color(0xFFB71C1C))
                )
              ),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.Shield,
              contentDescription = "Shield Admin Icon",
              tint = Color.White,
              modifier = Modifier.size(34.dp)
            )
          }

          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = "VoicesService",
              style = MaterialTheme.typography.headlineLarge.copy(
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp
              ),
              color = textPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "Administrative Control Center",
              style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = FontWeight.Medium
              ),
              color = textSecondary
            )
          }
        }

        // Error Feedback Display Area
        loginError?.let { errorText ->
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("admin_login_error_card"),
            colors = CardDefaults.cardColors(
              containerColor = Color(0xFF421D1D)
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
                tint = Color(0xFFFFB4AB)
              )
              Text(
                text = errorText,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFFFDAD6)
              )
            }
          }
        }

        // Login Form Glass-Card Wrapper
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, borderOutline, RoundedCornerShape(28.dp)),
          colors = CardDefaults.cardColors(
            containerColor = darkCardBg
          ),
          elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
          shape = RoundedCornerShape(28.dp)
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
          ) {
            // Admin Username Field
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = "Admin Username",
                style = MaterialTheme.typography.bodyMedium.copy(
                  fontWeight = FontWeight.Bold,
                  color = textSecondary
                ),
                modifier = Modifier.padding(start = 4.dp)
              )
              TextField(
                value = email,
                onValueChange = { viewModel.loginEmail.value = it },
                placeholder = { Text("Admin", color = textSecondary.copy(alpha = 0.5f)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = textSecondary
                  )
                },
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("admin_login_email"),
                colors = TextFieldDefaults.colors(
                  focusedContainerColor = inputContainer,
                  unfocusedContainerColor = inputContainer,
                  focusedIndicatorColor = redHighlight,
                  unfocusedIndicatorColor = Color.Transparent,
                  focusedTextColor = textPrimary,
                  unfocusedTextColor = textPrimary,
                  cursorColor = redHighlight
                ),
                shape = RoundedCornerShape(12.dp)
              )
            }

            // Password Field
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "Password",
                  style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = textSecondary
                  ),
                  modifier = Modifier.padding(start = 4.dp)
                )
                Text(
                  text = "Forgot?",
                  style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = redHighlight
                  ),
                  modifier = Modifier
                    .clickable { viewModel.handleForgotPassword() }
                    .padding(end = 4.dp)
                )
              }
              TextField(
                value = password,
                onValueChange = { viewModel.loginPassword.value = it },
                placeholder = { Text("••••••••••••", color = textSecondary.copy(alpha = 0.5f)) },
                singleLine = true,
                visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = textSecondary
                  )
                },
                trailingIcon = {
                  IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                    Icon(
                      imageVector = if (isPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                      contentDescription = if (isPasswordVisible) "Toggle visible" else "Toggle silent",
                      tint = textSecondary
                    )
                  }
                },
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("admin_login_password"),
                colors = TextFieldDefaults.colors(
                  focusedContainerColor = inputContainer,
                  unfocusedContainerColor = inputContainer,
                  focusedIndicatorColor = redHighlight,
                  unfocusedIndicatorColor = Color.Transparent,
                  focusedTextColor = textPrimary,
                  unfocusedTextColor = textPrimary,
                  cursorColor = redHighlight
                ),
                shape = RoundedCornerShape(12.dp)
              )
            }

            // Trust device option Checkbox
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.padding(start = 4.dp)
            ) {
              Checkbox(
                checked = isTrustDeviceChecked,
                onCheckedChange = { isTrustDeviceChecked = it },
                colors = CheckboxDefaults.colors(
                  checkedColor = redHighlight,
                  checkmarkColor = Color.White,
                  uncheckedColor = textSecondary
                )
              )
              Text(
                text = "Trust this device for 30 days",
                style = MaterialTheme.typography.bodyMedium,
                color = textSecondary
              )
            }

            // Submit Button
            Spacer(modifier = Modifier.height(10.dp))
            Button(
              onClick = { viewModel.handleAdminLogin() },
              modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("admin_login_action_button"),
              colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
              contentPadding = PaddingValues(),
              shape = RoundedCornerShape(12.dp)
            ) {
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .background(
                    brush = Brush.verticalGradient(
                      colors = listOf(Color(0xFFE53935), Color(0xFFD32F2F))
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
                    text = "Admin Login",
                    style = MaterialTheme.typography.titleMedium.copy(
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

            // Secure Badges row
            Divider(color = borderOutline, thickness = 1.dp)
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.VerifiedUser,
                  contentDescription = "SSL Secure",
                  tint = securityMuted,
                  modifier = Modifier.size(16.dp)
                )
                Text(
                  text = "SSL Secure",
                  style = MaterialTheme.typography.labelSmall,
                  color = securityMuted,
                  fontWeight = FontWeight.Bold
                )
              }
              Spacer(modifier = Modifier.width(20.dp))
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.GppGood,
                  contentDescription = "2FA Verified",
                  tint = securityMuted,
                  modifier = Modifier.size(16.dp)
                )
                Text(
                  text = "2FA Required",
                  style = MaterialTheme.typography.labelSmall,
                  color = securityMuted,
                  fontWeight = FontWeight.Bold
                )
              }
            }
          }
        }

        // Support security notice & Links footer
        Column(
          modifier = Modifier.padding(top = 16.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Text(
            text = "Internal personnel only. Access is monitored and logged.",
            style = MaterialTheme.typography.bodyMedium,
            color = textSecondary
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Text(
              text = "Support Center",
              style = MaterialTheme.typography.labelLarge,
              color = textSecondary,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.clickable { /* Handle click */ }
            )
            Text(text = "•", color = borderOutline)
            Text(
              text = "Privacy Policy",
              style = MaterialTheme.typography.labelLarge,
              color = textSecondary,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.clickable { /* Handle click */ }
            )
          }
        }
      }
    }
  }
}
