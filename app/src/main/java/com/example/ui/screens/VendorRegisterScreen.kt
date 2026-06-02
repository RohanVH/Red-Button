package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.ConciergeViewModel
import kotlinx.coroutines.launch
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VendorRegisterScreen(
  viewModel: ConciergeViewModel,
  onNavigateToLogin: () -> Unit,
  modifier: Modifier = Modifier
) {
  // Form input local variables keeping live interactive states
  var fullName by remember { mutableStateOf("") }
  var emailId by remember { mutableStateOf("") }
  var contactNum by remember { mutableStateOf("") }
  var altNum by remember { mutableStateOf("") }
  var whatsappNum by remember { mutableStateOf("") }
  var serviceDomain by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var confirmPassword by remember { mutableStateOf("") }
  var isPasswordVisible by remember { mutableStateOf(false) }
  var isConfirmPasswordVisible by remember { mutableStateOf(false) }
  var agreeToTerms by remember { mutableStateOf(false) }

  var isDropdownExpanded by remember { mutableStateOf(false) }
  val serviceDomains = listOf(
    "Plumbing & Hydronics",
    "Master Electrician",
    "HVAC Specialists",
    "Premium Housekeeping",
    "Home Security Systems",
    "Landscape Architecture"
  )

  var successMessage by remember { mutableStateOf<String?>(null) }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var isLoading by remember { mutableStateOf(false) }

  val coroutineScope = rememberCoroutineScope()

  // Bottom Navigation state simulation
  var selectedTab by remember { mutableStateOf("Support") }
  var showSupportDialog by remember { mutableStateOf(false) }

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
            onClick = { onNavigateToLogin() },
            modifier = Modifier.testTag("vendor_reg_back_button")
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Default.ArrowBack,
              contentDescription = "Navigate Back to Portal Login",
              tint = Color(0xFFAF101A) // Signature brand Red
            )
          }
          Text(
            text = "Partner Portal",
            style = MaterialTheme.typography.titleLarge.copy(
              fontWeight = FontWeight.Bold,
              color = Color(0xFFAF101A)
            )
          )
        }

        // Space-between placeholder or simple spacer to keep layout aligned
        Spacer(modifier = Modifier.width(48.dp))
      }
    },
    bottomBar = {
      // Modern bottom navigation bar conforming to high-fidelity dashboard design
      Surface(
        tonalElevation = 8.dp,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
          .fillMaxWidth()
          .windowInsetsPadding(WindowInsets.navigationBars)
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .padding(vertical = 8.dp),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically
        ) {
          // Support Tab (Only tab preserved)
          Column(
            modifier = Modifier
              .clickable { 
                selectedTab = "Support"
                showSupportDialog = true
              }
              .padding(horizontal = 32.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Icon(
              imageVector = Icons.Default.HeadsetMic,
              contentDescription = "Support Tab Button",
              tint = Color(0xFFAF101A)
            )
            Text(
              text = "Support",
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                color = Color(0xFFAF101A)
              )
            )
          }
        }
      }
    }
  ) { paddingValues ->
    Column(
      modifier = modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .padding(paddingValues)
        .verticalScroll(rememberScrollState())
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
        .padding(horizontal = 20.dp, vertical = 24.dp),
      verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
      // Welcome Header
      Column(modifier = Modifier.padding(top = 12.dp)) {
        Text(
          text = "Join the Elite Network",
          style = MaterialTheme.typography.headlineLarge,
          color = MaterialTheme.colorScheme.onSurface,
          fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = "Empower your business with the Red Button concierge ecosystem. Connect with premium clients who value quality, reliability, and professional excellence.",
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.secondary,
          lineHeight = 24.sp
        )
      }

      // Alert Messages (Success/Error feedback logs)
      successMessage?.let { successText ->
        Card(
          colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("vendor_reg_success_alert")
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Icon(Icons.Default.CheckCircle, "Success", tint = Color(0xFF2E7D32))
            Text(successText, color = Color(0xFF1B5E20), style = MaterialTheme.typography.bodyMedium)
          }
        }
      }

      errorMessage?.let { errorText ->
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("vendor_reg_error_alert")
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Icon(Icons.Default.Error, "Error", tint = MaterialTheme.colorScheme.error)
            Text(errorText, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodyMedium)
          }
        }
      }

      // Form Section
      Column(
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        // Full Name Input
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Full Name",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold
          )
          TextField(
            value = fullName,
            onValueChange = { fullName = it },
            placeholder = { Text("Johnathan Doe") },
            singleLine = true,
            leadingIcon = {
              Icon(Icons.Default.Person, "Full Name Input Icon", tint = MaterialTheme.colorScheme.secondary)
            },
            modifier = Modifier.fillMaxWidth().testTag("vendor_fullname_input"),
            colors = TextFieldDefaults.colors(
              focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
              unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
              focusedIndicatorColor = Color(0xFFAF101A)
            )
          )
        }

        // Email ID Input
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Email ID",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold
          )
          TextField(
            value = emailId,
            onValueChange = { emailId = it },
            placeholder = { Text("john@concierge.com") },
            singleLine = true,
            leadingIcon = {
              Icon(Icons.Default.AlternateEmail, "Email Input Icon", tint = MaterialTheme.colorScheme.secondary)
            },
            modifier = Modifier.fillMaxWidth().testTag("vendor_email_input"),
            colors = TextFieldDefaults.colors(
              focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
              unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
              focusedIndicatorColor = Color(0xFFAF101A)
            )
          )
        }

        // Contact Number Input
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Contact Number",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold
          )
          TextField(
            value = contactNum,
            onValueChange = { contactNum = it },
            placeholder = { Text("+1 234 567 890") },
            singleLine = true,
            leadingIcon = {
              Icon(Icons.Default.Call, "Phone Input Icon", tint = MaterialTheme.colorScheme.secondary)
            },
            modifier = Modifier.fillMaxWidth().testTag("vendor_contact_input"),
            colors = TextFieldDefaults.colors(
              focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
              unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
              focusedIndicatorColor = Color(0xFFAF101A)
            )
          )
        }

        // Alternative Number Input
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Alternative Number",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold
          )
          TextField(
            value = altNum,
            onValueChange = { altNum = it },
            placeholder = { Text("+1 098 765 432") },
            singleLine = true,
            leadingIcon = {
              Icon(Icons.Default.PhoneIphone, "Alt Phone Input Icon", tint = MaterialTheme.colorScheme.secondary)
            },
            modifier = Modifier.fillMaxWidth().testTag("vendor_alt_input"),
            colors = TextFieldDefaults.colors(
              focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
              unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
              focusedIndicatorColor = Color(0xFFAF101A)
            )
          )
        }

        // WhatsApp Business Number Input
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "WhatsApp Business Number",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold
          )
          TextField(
            value = whatsappNum,
            onValueChange = { whatsappNum = it },
            placeholder = { Text("+1 234 567 890") },
            singleLine = true,
            leadingIcon = {
              Icon(Icons.Default.Chat, "WhatsApp Input Icon", tint = MaterialTheme.colorScheme.secondary)
            },
            modifier = Modifier.fillMaxWidth().testTag("vendor_whatsapp_input"),
            colors = TextFieldDefaults.colors(
              focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
              unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
              focusedIndicatorColor = Color(0xFFAF101A)
            )
          )
          Text(
            text = "Used for urgent service notifications",
            style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.padding(start = 4.dp)
          )
        }

        // Dropdown select - Service Expertise selection
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Service Expertise",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold
          )
          Box(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(4.dp))
                .clickable { isDropdownExpanded = !isDropdownExpanded }
                .padding(14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(Icons.Default.Construction, "Wrench/Construction domain expertise icon", tint = MaterialTheme.colorScheme.secondary)
                Text(
                  text = if (serviceDomain.isEmpty()) "Select your domain" else serviceDomain,
                  style = MaterialTheme.typography.bodyLarge,
                  color = if (serviceDomain.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurface
                )
              }
              Icon(Icons.Default.ExpandMore, "Dropdown Expand Arrow", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            DropdownMenu(
              expanded = isDropdownExpanded,
              onDismissRequest = { isDropdownExpanded = false },
              modifier = Modifier.fillMaxWidth(0.95f)
            ) {
              serviceDomains.forEach { domain ->
                DropdownMenuItem(
                  text = { Text(domain) },
                  onClick = {
                    serviceDomain = domain
                    isDropdownExpanded = false
                  }
                )
              }
            }
          }
        }

        // Password Input
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Password",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold
          )
          TextField(
            value = password,
            onValueChange = { password = it },
            placeholder = { Text("••••••••••••") },
            singleLine = true,
            visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            leadingIcon = {
              Icon(Icons.Default.Lock, "Password Input Icon", tint = MaterialTheme.colorScheme.secondary)
            },
            trailingIcon = {
              IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                Icon(
                  imageVector = if (isPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                  contentDescription = if (isPasswordVisible) "Hide password" else "Show password",
                  tint = MaterialTheme.colorScheme.secondary
                )
              }
            },
            modifier = Modifier.fillMaxWidth().testTag("vendor_password_input"),
            colors = TextFieldDefaults.colors(
              focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
              unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
              focusedIndicatorColor = Color(0xFFAF101A)
            )
          )
        }

        // Confirm Password Input
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Confirm Password",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold
          )
          TextField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it },
            placeholder = { Text("••••••••••••") },
            singleLine = true,
            visualTransformation = if (isConfirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            leadingIcon = {
              Icon(Icons.Default.Lock, "Confirm Password Input Icon", tint = MaterialTheme.colorScheme.secondary)
            },
            trailingIcon = {
              IconButton(onClick = { isConfirmPasswordVisible = !isConfirmPasswordVisible }) {
                Icon(
                  imageVector = if (isConfirmPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                  contentDescription = if (isConfirmPasswordVisible) "Hide password" else "Show password",
                  tint = MaterialTheme.colorScheme.secondary
                )
              }
            },
            modifier = Modifier.fillMaxWidth().testTag("vendor_confirm_password_input"),
            colors = TextFieldDefaults.colors(
              focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
              unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
              focusedIndicatorColor = Color(0xFFAF101A)
            )
          )
        }

        // Checklist agreement
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Checkbox(
            checked = agreeToTerms,
            onCheckedChange = { agreeToTerms = it },
            colors = CheckboxDefaults.colors(checkedColor = Color(0xFFAF101A))
          )
          Text(
            text = "I agree to the Partner Terms of Service and the Privacy Protocol.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }

        // Register Now Signature action Button
        Button(
          onClick = {
            if (fullName.isEmpty() || emailId.isEmpty() || contactNum.isEmpty() || serviceDomain.isEmpty() || password.isEmpty() || confirmPassword.isEmpty()) {
              errorMessage = "All required inputs, including password, must be filled."
              successMessage = null
              return@Button
            }
            if (password != confirmPassword) {
              errorMessage = "Passwords do not match."
              successMessage = null
              return@Button
            }
            if (!agreeToTerms) {
              errorMessage = "You must agree to the terms to proceed as an Elite partner."
              successMessage = null
              return@Button
            }

            isLoading = true
            errorMessage = null

            // Build structural registration in viewmodel or direct fallback
            coroutineScope.launch {
              try {
                // Format Address details
                val formatAddress = "Expertise: $serviceDomain"
                
                // Set VM fields for active fast register
                viewModel.signupName.value = fullName
                viewModel.signupEmail.value = emailId
                viewModel.signupContact.value = contactNum
                viewModel.signupAddress.value = formatAddress
                viewModel.signupAlternativeNumber.value = altNum
                viewModel.signupWhatsappNumber.value = whatsappNum
                viewModel.signupServiceDomain.value = serviceDomain
                viewModel.signupRole.value = "Vendor"
                viewModel.signupPassword.value = password
                viewModel.signupConfirmPassword.value = confirmPassword

                viewModel.handleSignup()

                successMessage = "Welcome Aboard! Registered as Elite Vendor. Please log in."
                errorMessage = null
                fullName = ""
                emailId = ""
                contactNum = ""
                altNum = ""
                whatsappNum = ""
                serviceDomain = ""
                password = ""
                confirmPassword = ""
                agreeToTerms = false
              } catch (e: Exception) {
                errorMessage = "Registration exception: ${e.localizedMessage}"
              } finally {
                isLoading = false
              }
            }
          },
          modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .testTag("vendor_reg_now_submit_button"),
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
              if (isLoading) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                Text("Registering...", style = MaterialTheme.typography.titleMedium.copy(color = Color.White, fontWeight = FontWeight.Bold))
              } else {
                Text(
                  text = "Register Now",
                  style = MaterialTheme.typography.titleMedium.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                  )
                )
                Icon(Icons.AutoMirrored.Default.ArrowForward, "Register confirmation icon", tint = Color.White)
              }
            }
          }
        }
      }

      // Help Onboarding Assistance Card Block
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
          Box(
            modifier = Modifier
              .size(48.dp)
              .clip(CircleShape)
              .background(Color(0xFFAF101A).copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
          ) {
            Icon(Icons.Default.SupportAgent, "Onboarding Agent Support", tint = Color(0xFFAF101A))
          }
          Column {
            Text(
              text = "Need Assistance?",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = "Our vendor onboarding specialists are available 24/7.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
              text = "Talk to an Agent",
              style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                color = Color(0xFFAF101A)
              ),
              modifier = Modifier
                .clickable { showSupportDialog = true }
                .padding(top = 4.dp)
            )
          }
        }
      }

      if (showSupportDialog) {
        AlertDialog(
          onDismissRequest = { showSupportDialog = false },
          confirmButton = {
            TextButton(onClick = { showSupportDialog = false }) {
              Text("OK", color = Color(0xFFAF101A), fontWeight = FontWeight.Bold)
            }
          },
          title = {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(Icons.Default.SupportAgent, contentDescription = null, tint = Color(0xFFAF101A))
              Text("Support Information", fontWeight = FontWeight.Bold)
            }
          },
          text = {
            Text(
              text = "For all queries, please call support at +91 9113594949",
              style = MaterialTheme.typography.bodyLarge
            )
          }
        )
      }
    }
  }
}
