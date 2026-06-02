package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.ui.ConciergeViewModel
import com.example.ui.components.HeaderBranding

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsScreen(
  viewModel: ConciergeViewModel,
  onPermissionsResolved: () -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val activity = context as? Activity
  val scrollState = rememberScrollState()

  // Track permission status dynamically
  var hasMicPermission by remember {
    mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
  }
  
  var hasNotifPermission by remember {
    mutableStateOf(
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
      } else {
        true
      }
    )
  }

  // Track launcher attempts to identify "Don't Ask Again" status accurately
  var hasAttemptedMic by remember { mutableStateOf(false) }
  var hasAttemptedNotif by remember { mutableStateOf(false) }

  // Check initial state
  LaunchedEffect(Unit) {
    hasMicPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    hasNotifPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
    
    if (hasMicPermission) hasAttemptedMic = true
    if (hasNotifPermission) hasAttemptedNotif = true
  }

  // Dynamically observe lifecycle ON_RESUME to pick up settings-app modifications
  val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
      if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
        hasMicPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        hasNotifPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
          true
        }
        if (hasMicPermission) hasAttemptedMic = true
        if (hasNotifPermission) hasAttemptedNotif = true
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  // Permission rationale checks
  val micRationale = activity?.let {
    ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.RECORD_AUDIO)
  } ?: false

  val notifRationale = activity?.let {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.POST_NOTIFICATIONS)
    } else {
      false
    }
  } ?: false

  // Determine permanent denials
  val micPermanentlyDenied = !hasMicPermission && hasAttemptedMic && !micRationale
  val notifPermanentlyDenied = !hasNotifPermission && hasAttemptedNotif && !notifRationale

  // Launchers
  val micLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { isGranted ->
    hasMicPermission = isGranted
    hasAttemptedMic = true
  }

  val notifLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { isGranted ->
    hasNotifPermission = isGranted
    hasAttemptedNotif = true
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
      
      // Dedicated Top branding bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(64.dp)
          .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
      ) {
        HeaderBranding()
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

      Column(
        modifier = Modifier
          .weight(1f)
          .verticalScroll(scrollState)
          .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        
        Spacer(modifier = Modifier.height(12.dp))

        // Shield / Onboarding Header Icon
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .size(80.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
        ) {
          Icon(
            imageVector = Icons.Default.Shield,
            contentDescription = "Shield Verification Logo",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(40.dp)
          )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Screen Titles
        Text(
          text = "Access & Safety Setup",
          style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
          text = "To deliver instant and high-fidelity residential concierge services, Red Button requires standard Android authorization parameters.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
          lineHeight = 22.sp,
          modifier = Modifier.padding(horizontal = 12.dp)
        )

        Spacer(modifier = Modifier.height(32.dp))

        // 1. Microphone Request Card
        ElevatedCard(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .testTag("microphone_permission_card"),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
          )
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                  .size(48.dp)
                  .clip(CircleShape)
                  .background(
                    if (hasMicPermission) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
                  )
              ) {
                Icon(
                  imageVector = Icons.Default.Mic,
                  contentDescription = "Mic Icon",
                  tint = if (hasMicPermission) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
              }

              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Microphone Access",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                  text = "Required for voice triggers",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }

              // Status indicator
              if (hasMicPermission) {
                Icon(
                  imageVector = Icons.Default.CheckCircle,
                  contentDescription = "Granted Status",
                  tint = Color(0xFF4CAF50),
                  modifier = Modifier.size(24.dp)
                )
              } else {
                Text(
                  text = "REQUIRED",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.error
                )
              }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
              text = "Tapping the Red Button records a premium voice block to initiate support dispatches. The micro-record engine cannot operate without mic permissions.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              lineHeight = 18.sp
            )

            // Dynamic logic block for Rationales or Denials
            if (!hasMicPermission) {
              Spacer(modifier = Modifier.height(12.dp))

              if (micPermanentlyDenied) {
                // Denied permanently with "Don't Ask Again"
                Surface(
                  color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f),
                  shape = RoundedCornerShape(8.dp),
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Icon(
                      imageVector = Icons.Default.Warning,
                      contentDescription = "Warning",
                      tint = MaterialTheme.colorScheme.error,
                      modifier = Modifier.size(20.dp)
                    )
                    Text(
                      text = "Permissions are permanently restricted. Please navigate to Android System Settings -> Permissions to enable Microphone manually.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onErrorContainer,
                      modifier = Modifier.weight(1f)
                    )
                  }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                  onClick = {
                    try {
                      val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                      }
                      context.startActivity(intent)
                    } catch (e: Exception) {
                      android.util.Log.e("PermissionsScreen", "Could not load settings screen", e)
                    }
                  },
                  colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.outline),
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(8.dp)
                ) {
                  Icon(imageVector = Icons.Default.Settings, contentDescription = "Settings Icon")
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("Open App Settings")
                }
              } else {
                // Normal Rationale or Initial setup button
                if (micRationale) {
                  Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                  ) {
                    Text(
                      text = "Without local voice authorization, Red Button dispatch requests will be limited to manual textual entries. Retrying the permission is highly recommended.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.padding(12.dp)
                    )
                  }
                }

                Button(
                  onClick = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                  modifier = Modifier.fillMaxWidth().testTag("grant_mic_button"),
                  shape = RoundedCornerShape(8.dp)
                ) {
                  Text(if (micRationale) "Retry Microphone Permission" else "Enable Microphone")
                }
              }
            }
          }
        }

        // 2. Notifications Request Card (Only necessary if SDK >= 33 Tiramisu)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          ElevatedCard(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 8.dp)
              .testTag("notifications_permission_card"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.elevatedCardColors(
              containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            )
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                      if (hasNotifPermission) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                      else MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
                    )
                ) {
                  Icon(
                    imageVector = Icons.Default.Notifications,
                    contentDescription = "Notifications Icon",
                    tint = if (hasNotifPermission) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }

                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Push Notifications",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                  )
                  Text(
                    text = "Operator updates & dispatch tracking",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }

                // Status indicator
                if (hasNotifPermission) {
                  Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Granted Status",
                    tint = Color(0xFF4CAF50),
                    modifier = Modifier.size(24.dp)
                  )
                } else {
                  Text(
                    text = "OPTIONAL",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }

              Spacer(modifier = Modifier.height(12.dp))

              Text(
                text = "Provides immediate push-system notifications, alerting you of changes to concierge vehicle positions, operator assignments, and safety check-ins.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
              )

              if (!hasNotifPermission) {
                Spacer(modifier = Modifier.height(12.dp))

                if (notifPermanentlyDenied) {
                  Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                  ) {
                    Text(
                      text = "Notification prompts are restricted by the system. If you want updates, you can open System Settings below.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onErrorContainer,
                      modifier = Modifier.padding(12.dp)
                    )
                  }
                  
                  Button(
                    onClick = {
                      try {
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                          data = Uri.fromParts("package", context.packageName, null)
                        }
                        context.startActivity(intent)
                      } catch (e: Exception) {
                        android.util.Log.e("PermissionsScreen", "Could not load settings screen", e)
                      }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                  ) {
                    Icon(imageVector = Icons.Default.Settings, contentDescription = "Settings Icon")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Enable via System Settings")
                  }
                } else {
                  if (notifRationale) {
                    Surface(
                      color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                      shape = RoundedCornerShape(8.dp),
                      modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                    ) {
                      Text(
                        text = "We strongly suggest notifications to keep you synced with concierge dispatch updates on priority services.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(12.dp)
                      )
                    }
                  }

                  Button(
                    onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                    modifier = Modifier.fillMaxWidth().testTag("grant_notif_button"),
                    shape = RoundedCornerShape(8.dp)
                  ) {
                    Text(if (notifRationale) "Retry Notifications Permission" else "Enable Notifications")
                  }
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(24.dp))
      }

      // Bottom Control Panel: Unlocks only when Microphone is granted (notifications can be completed or skipped)
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .background(MaterialTheme.colorScheme.surface)
          .padding(24.dp)
      ) {
        val nextRoute = if (viewModel.currentUser.value != null) "dashboard" else "login"
        
        Button(
          onClick = {
            if (hasMicPermission) {
              // Store first-launch completion state cleanly in SharedPreferences!
              viewModel.setOnboardingCompleted(true)
              onPermissionsResolved()
            }
          },
          enabled = hasMicPermission, // Microphone is absolutely mandatory for core functionality
          modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .testTag("continue_to_app_button"),
          shape = RoundedCornerShape(28.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFFE53935),
            contentColor = Color.White
          )
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Text(
              text = if (hasMicPermission) "Launch Red Button Concierge" else "Grant Mandatory Microphone",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = Color.White)
            )
            Icon(
              imageVector = if (hasMicPermission) Icons.Default.CheckCircle else Icons.Default.Warning,
              contentDescription = "Submit Icon",
              tint = Color.White
            )
          }
        }
      }
    }
  }
}
