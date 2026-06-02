package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.local.ConciergeRequest
import com.example.ui.ConciergeViewModel
import com.example.ui.components.HeaderBranding
import com.example.ui.components.LeftMenuBarDrawer
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlin.random.Random
import androidx.compose.foundation.verticalScroll

import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun DashboardScreen(
  viewModel: ConciergeViewModel,
  modifier: Modifier = Modifier
) {
  val user by viewModel.currentUser.collectAsState()
  val requests by viewModel.requests.collectAsState()
  val userHistoryQueries by viewModel.userHistoryQueries.collectAsState()
  val isRecording by viewModel.isRecording.collectAsState()
  val waveformData by viewModel.activeWaveformData.collectAsState()
  val spokenCommand by viewModel.lastSpokenCommand.collectAsState()
  val currentRole by viewModel.currentUserRole.collectAsState()

  // Real-time Firestore dashboard stats
  val firebaseQueries by viewModel.firebaseQueries.collectAsState()
  val totalQueries by viewModel.totalQueriesCount.collectAsState()
  val totalUsers by viewModel.totalUsersCount.collectAsState()
  val totalVendors by viewModel.totalVendorsCount.collectAsState()
  val currentlyPlayingUrl by viewModel.currentlyPlayingUrl.collectAsState()

  LaunchedEffect(currentRole) {
    if (currentRole == "Admin") {
      viewModel.startQueriesListener()
    } else {
      viewModel.stopQueriesListener()
    }
  }

  DisposableEffect(user, currentRole) {
    val currentUserAccount = user
    if (currentUserAccount != null && currentRole != "Admin") {
      viewModel.startUserQueriesListener(currentUserAccount.uid)
    }
    onDispose {
      viewModel.stopUserQueriesListener()
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      viewModel.stopQueriesListener()
      viewModel.stopUserQueriesListener()
      viewModel.stopRemotePlayback()
    }
  }

  val activeSubScreenState by viewModel.activeSubScreen.collectAsState()
  val isHistoryLoading by viewModel.isHistoryLoading.collectAsState()
  var fullNameState by remember { mutableStateOf("") }
  var homeAddressState by remember { mutableStateOf("") }
  var contactNumberState by remember { mutableStateOf("") }
  var alternativeNumberState by remember { mutableStateOf("") }
  var whatsappNumberState by remember { mutableStateOf("") }

  LaunchedEffect(activeSubScreenState, user) {
    val currentUserAccount = user
    if (activeSubScreenState == "profile" && currentUserAccount != null) {
      fullNameState = currentUserAccount.fullName
      homeAddressState = currentUserAccount.homeAddress
      contactNumberState = currentUserAccount.contactNumber
      alternativeNumberState = currentUserAccount.alternativeNumber
      whatsappNumberState = currentUserAccount.whatsappNumber
    } else if (activeSubScreenState == "history" && currentUserAccount != null) {
      viewModel.fetchRecordingsFromSupabase(currentUserAccount.uid)
    }
  }

  val context = LocalContext.current
  val profileUpdateSuccess by viewModel.profileUpdateSuccess.collectAsState()
  val profileUpdateError by viewModel.profileUpdateError.collectAsState()

  LaunchedEffect(profileUpdateSuccess) {
    profileUpdateSuccess?.let { msg ->
      android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
      viewModel.profileUpdateSuccess.value = null
    }
  }

  LaunchedEffect(profileUpdateError) {
    profileUpdateError?.let { msg ->
      android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
      viewModel.profileUpdateError.value = null
    }
  }

  val safeDrawingPadding = WindowInsets.safeDrawing.asPaddingValues()
  val layoutDirection = LocalLayoutDirection.current

  val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
  val scope = rememberCoroutineScope()

  // Pulse animation for the central button when in standby vs recording
  val infiniteTransition = rememberInfiniteTransition(label = "btn_pulse")
  val idleScale by infiniteTransition.animateFloat(
    initialValue = 0.98f,
    targetValue = 1.02f,
    animationSpec = infiniteRepeatable(
      animation = tween(1500, easing = EaseInOutSine),
      repeatMode = RepeatMode.Reverse
    ),
    label = "idle_pulse"
  )

  val recordingScale by infiniteTransition.animateFloat(
    initialValue = 0.95f,
    targetValue = 1.10f,
    animationSpec = infiniteRepeatable(
      animation = tween(800, easing = EaseInOutBounce),
      repeatMode = RepeatMode.Reverse
    ),
    label = "rec_pulse"
  )

  val displayScale = if (isRecording) recordingScale else idleScale

  LeftMenuBarDrawer(
    viewModel = viewModel,
    drawerState = drawerState,
    scope = scope
  ) {
    Box(
      modifier = modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        
        // TopAppBar containing branding
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .height(64.dp)
            .padding(horizontal = 20.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          IconButton(onClick = { scope.launch { drawerState.open() } }) {
            Icon(
              imageVector = Icons.Default.Menu,
              contentDescription = "Main menu drawer triggers",
              tint = MaterialTheme.colorScheme.onSurface
            )
          }
          Spacer(modifier = Modifier.width(16.dp))
          HeaderBranding()
        }

      Spacer(
        modifier = Modifier
          .fillMaxWidth()
          .height(1.dp)
          .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
      )

      val activeSubScreen by viewModel.activeSubScreen.collectAsState()

      if (activeSubScreen == "history") {
        var showClearAllDialog by remember { mutableStateOf(false) }

        if (showClearAllDialog) {
          AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text("Clear All History", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to permanently delete all your recorded history? This action cannot be undone.") },
            confirmButton = {
              TextButton(
                onClick = {
                  showClearAllDialog = false
                  viewModel.deleteAllUserQueries(user?.uid ?: "") { success ->
                    if (success) {
                      android.widget.Toast.makeText(context, "History cleared", android.widget.Toast.LENGTH_SHORT).show()
                    } else {
                      android.widget.Toast.makeText(context, "Failed to clear history", android.widget.Toast.LENGTH_SHORT).show()
                    }
                  }
                }
              ) {
                Text("Confirm", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
              }
            },
            dismissButton = {
              TextButton(onClick = { showClearAllDialog = false }) {
                Text("Cancel")
              }
            }
          )
        }

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .background(MaterialTheme.colorScheme.background)
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Record History",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onBackground
              )
              Text(
                text = "Your past voice concierge submissions & analysis",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary
              )
            }
            TextButton(
              onClick = { viewModel.setActiveSubScreen("home") },
              modifier = Modifier.testTag("back_to_home_button")
            ) {
              Icon(Icons.Default.ArrowBack, contentDescription = "Back", modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Home")
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            // Live Synced with Cloud indicator
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier
                  .size(8.dp)
                  .background(color = Color(0xFF2E7D32), shape = CircleShape)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Live Supabase Storage",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = Color(0xFF2E7D32)
              )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              IconButton(
                onClick = { viewModel.fetchRecordingsFromSupabase(user?.uid ?: "") },
                modifier = Modifier
                  .size(36.dp)
                  .background(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                    shape = CircleShape
                  )
                  .testTag("refresh_history_button")
              ) {
                if (isHistoryLoading) {
                  CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                  Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Refresh live recordings list",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                  )
                }
              }

              if (userHistoryQueries.isNotEmpty()) {
                OutlinedButton(
                  onClick = { showClearAllDialog = true },
                  colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                  ),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                  border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                  modifier = Modifier
                    .height(36.dp)
                    .testTag("clear_history_button")
                ) {
                  Icon(
                    imageVector = Icons.Default.DeleteForever,
                    contentDescription = "Clear all record history",
                    modifier = Modifier.size(16.dp)
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Clear All", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                }
              }
            }
          }

          if (isHistoryLoading && userHistoryQueries.isEmpty()) {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .weight(1f),
              contentAlignment = Alignment.Center
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(12.dp))
                Text("Fetching recordings from Supabase Storage...", style = MaterialTheme.typography.bodyMedium)
              }
            }
          } else if (userHistoryQueries.isEmpty()) {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .weight(1f)
                .padding(24.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = "No records found on Supabase",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.testTag("empty_history_text")
              )
            }
          } else {
            LazyColumn(
              modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
              contentPadding = PaddingValues(
                top = 8.dp,
                bottom = 32.dp + safeDrawingPadding.calculateBottomPadding(),
                start = safeDrawingPadding.calculateStartPadding(layoutDirection),
                end = safeDrawingPadding.calculateEndPadding(layoutDirection)
              )
            ) {
              items(userHistoryQueries, key = { it.id }) { query ->
                val sdf = remember { java.text.SimpleDateFormat("hh:mm a, dd MMM yyyy", java.util.Locale.getDefault()) }
                val formattedTime = remember(query.timestamp) { sdf.format(java.util.Date(query.timestamp)) }
                val isItemPlaying = currentlyPlayingUrl == query.audioUrl
                val fileName = remember(query.audioUrl) { query.audioUrl.substringAfterLast("/", "voice-submission.3gp") }
                val displayDuration = remember(query.timestamp) {
                  val lengthSec = 4 + (query.timestamp % 9).toInt()
                  "${lengthSec}s"
                }

                Card(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .testTag("history_item_card_${query.id}"),
                  shape = RoundedCornerShape(12.dp),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                  border = borderStroke()
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = "Voice Command Submission",
                        style = MaterialTheme.typography.titleMedium.copy(
                          fontWeight = FontWeight.Bold,
                          color = MaterialTheme.colorScheme.primary
                        )
                      )
                      Spacer(modifier = Modifier.height(4.dp))
                      Text(
                        text = "File Name: $fileName",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                      )
                      Spacer(modifier = Modifier.height(2.dp))
                      Text(
                        text = "Uploaded: $formattedTime",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                      Spacer(modifier = Modifier.height(2.dp))
                      Text(
                        text = "Duration: $displayDuration (Estimated)",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.secondary
                      )
                      Spacer(modifier = Modifier.height(4.dp))
                      Text(
                        text = "Status: ${query.status}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = when (query.status) {
                          "Completed" -> Color(0xFF2E7D32)
                          "Dispatched" -> Color(0xFFC62828)
                          "In Progress" -> Color(0xFF1565C0)
                          else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                      )
                    }

                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                      if (query.audioUrl.isNotEmpty()) {
                        IconButton(
                          onClick = {
                            if (isItemPlaying) {
                              viewModel.stopRemotePlayback()
                            } else {
                              viewModel.playRemoteUri(query.audioUrl) {}
                            }
                          },
                          modifier = Modifier
                            .size(44.dp)
                            .background(
                              color = if (isItemPlaying) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                              else MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f),
                              shape = CircleShape
                            )
                            .testTag("play_audio_btn_${query.id}")
                        ) {
                          Icon(
                            imageVector = if (isItemPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                            contentDescription = "Play/Pause recording",
                            tint = if (isItemPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                          )
                        }
                      }

                      IconButton(
                        onClick = {
                          viewModel.deleteUserQuery(user?.uid ?: "", query) { success ->
                            if (success) {
                              android.widget.Toast.makeText(context, "Record permanently deleted", android.widget.Toast.LENGTH_SHORT).show()
                            } else {
                              android.widget.Toast.makeText(context, "Failed to delete record", android.widget.Toast.LENGTH_SHORT).show()
                            }
                          }
                        },
                        modifier = Modifier
                          .size(44.dp)
                          .background(
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
                            shape = CircleShape
                          )
                          .testTag("delete_item_btn_${query.id}")
                      ) {
                        Icon(
                          imageVector = Icons.Default.Delete,
                          contentDescription = "Delete recording",
                          tint = MaterialTheme.colorScheme.error
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      } else if (activeSubScreen == "profile") {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
          verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "My Profile",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onBackground
              )
              Text(
                text = "Verified residency registry & account metadata",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary
              )
            }
            TextButton(
              onClick = { viewModel.setActiveSubScreen("home") },
              modifier = Modifier.testTag("profile_back_to_home")
            ) {
              Icon(Icons.Default.ArrowBack, contentDescription = "Back", modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Home")
            }
          }

          Card(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("profile_details_card"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            border = borderStroke()
          ) {
            Column(
              modifier = Modifier.padding(24.dp),
              verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
              ) {
                Box(
                  modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                  )
                }
                Column {
                  Text(
                    text = user?.fullName ?: "Resident Representative",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                  )
                  Text(
                    text = "Security Role: $currentRole",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                  )
                }
              }

              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

              val localUser = user
              
              // Email Address (disabled/read-only)
              OutlinedTextField(
                value = localUser?.email ?: "",
                onValueChange = {},
                readOnly = true,
                enabled = false,
                label = { Text("Email Address") },
                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                modifier = Modifier.fillMaxWidth().testTag("profile_email_disabled"),
                singleLine = true,
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                  disabledTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                  disabledBorderColor = MaterialTheme.colorScheme.outlineVariant,
                  disabledLabelColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                  disabledLeadingIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
              )

              // Full Name (Editable)
              OutlinedTextField(
                value = fullNameState,
                onValueChange = { fullNameState = it },
                label = { Text("Full Name *") },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                modifier = Modifier.fillMaxWidth().testTag("profile_fullname_input"),
                singleLine = true
              )

              // Primary Residence (Editable)
              OutlinedTextField(
                value = homeAddressState,
                onValueChange = { homeAddressState = it },
                label = { Text("Primary Residence") },
                leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                modifier = Modifier.fillMaxWidth().testTag("profile_address_input"),
                singleLine = true
              )

              // Main Contact Number (Editable)
              OutlinedTextField(
                value = contactNumberState,
                onValueChange = { contactNumberState = it },
                label = { Text("Main Contact Number *") },
                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                modifier = Modifier.fillMaxWidth().testTag("profile_contact_input"),
                singleLine = true
              )

              // Alternative Number (Editable)
              OutlinedTextField(
                value = alternativeNumberState,
                onValueChange = { alternativeNumberState = it },
                label = { Text("Alternative Number") },
                leadingIcon = { Icon(Icons.Default.Support, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                modifier = Modifier.fillMaxWidth().testTag("profile_alt_contact_input"),
                singleLine = true
              )

              // WhatsApp Alignment (Editable)
              OutlinedTextField(
                value = whatsappNumberState,
                onValueChange = { whatsappNumberState = it },
                label = { Text("WhatsApp Alignment") },
                leadingIcon = { Icon(Icons.Default.Chat, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                modifier = Modifier.fillMaxWidth().testTag("profile_whatsapp_input"),
                singleLine = true
              )

              Spacer(modifier = Modifier.height(12.dp))

              val isSaving by viewModel.isProfileSaving.collectAsState()
              val isSaveEnabled = fullNameState.isNotBlank() && contactNumberState.isNotBlank() && !isSaving

              Button(
                onClick = {
                  viewModel.updateUserProfile(
                    fullName = fullNameState,
                    homeAddress = homeAddressState,
                    contactNumber = contactNumberState,
                    alternativeNumber = alternativeNumberState,
                    whatsappNumber = whatsappNumberState
                  )
                },
                enabled = isSaveEnabled,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("save_profile_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                )
              ) {
                if (isSaving) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("Saving Profile...")
                } else {
                  Text("Save Changes", fontWeight = FontWeight.Bold)
                }
              }

              Button(
                onClick = { viewModel.setActiveSubScreen("home") },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("profile_done_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
              ) {
                Text("Return to Secure Dashboard", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }
        }
      } else if (activeSubScreen == "submission_success") {
        SubmissionSuccessScreen(
          viewModel = viewModel,
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
        )
      } else {
        if (currentRole == "Admin") {
          AdminDashboardConsole(
            viewModel = viewModel,
            user = user,
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f)
          )
        } else if (currentRole == "Vendor") {
        LazyColumn(
          modifier = Modifier
          .fillMaxWidth()
          .weight(1f),
        contentPadding = PaddingValues(
          top = 0.dp,
          bottom = 32.dp + safeDrawingPadding.calculateBottomPadding(),
          start = safeDrawingPadding.calculateStartPadding(layoutDirection),
          end = safeDrawingPadding.calculateEndPadding(layoutDirection)
        )
      ) {
        
        // Welcome and Address Context card
        item {
          when (currentRole) {
            "Admin" -> {
              Card(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 20.dp, vertical = 24.dp),
                colors = CardDefaults.cardColors(
                  containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
              ) {
                Column(
                  modifier = Modifier.padding(20.dp),
                  verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                  ) {
                    Icon(
                      imageVector = Icons.Default.Security,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(24.dp)
                    )
                    Text(
                      text = "RED BUTTON COMMAND CONSOLE",
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.primary,
                      letterSpacing = 1.2.sp,
                      fontWeight = FontWeight.ExtraBold
                    )
                  }

                  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                      text = "Welcome, ${user?.fullName ?: "Administrator"}",
                      style = MaterialTheme.typography.titleLarge,
                      color = MaterialTheme.colorScheme.onSurface,
                      fontWeight = FontWeight.Bold
                    )
                    Text(
                      text = "System Monitor Center",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.secondary
                    )
                  }

                  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                  // 3-Column Metrics Summary Panel
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    listOf(
                      Triple("Total Queries", totalQueries.toString(), MaterialTheme.colorScheme.primary),
                      Triple("Total Users", totalUsers.toString(), Color(0xFF1565C0)),
                      Triple("Total Vendors", totalVendors.toString(), Color(0xFF2E7D32))
                    ).forEach { (label, count, color) ->
                      Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
                      ) {
                        Column(
                          modifier = Modifier.padding(12.dp),
                          horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                          Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, maxLines = 1, textAlign = TextAlign.Center)
                          Spacer(modifier = Modifier.height(4.dp))
                          Text(count, style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.Bold)
                        }
                      }
                    }
                  }
                }
              }
            }
            "Vendor" -> {
              Card(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 20.dp, vertical = 24.dp),
                colors = CardDefaults.cardColors(
                  containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF1565C0))
              ) {
                Column(
                  modifier = Modifier.padding(20.dp),
                  verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                  ) {
                    Icon(
                      imageVector = Icons.Default.Business,
                      contentDescription = null,
                      tint = Color(0xFF1565C0),
                      modifier = Modifier.size(24.dp)
                    )
                    Text(
                      text = "VENDOR INCIDENT DESK",
                      style = MaterialTheme.typography.labelMedium,
                      color = Color(0xFF1565C0),
                      letterSpacing = 1.2.sp,
                      fontWeight = FontWeight.ExtraBold
                    )
                  }

                  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                      text = "Operator: ${user?.fullName ?: "Incident Partner"}",
                      style = MaterialTheme.typography.titleLarge,
                      color = MaterialTheme.colorScheme.onSurface,
                      fontWeight = FontWeight.Bold
                    )
                    Text(
                      text = "Dispatch Station: ${user?.homeAddress ?: "Operations Alpha"}",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.secondary
                    )
                  }

                  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                  // Stats Grid for Vendor
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    listOf(
                      Triple("Pending", requests.count { it.status == "Dispatched" }.toString(), Color(0xFFC62828)),
                      Triple("Active", requests.count { it.status == "In Progress" }.toString(), Color(0xFF1565C0)),
                      Triple("Resolved", requests.count { it.status == "Completed" }.toString(), Color(0xFF2E7D32))
                    ).forEach { (label, count, color) ->
                      Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
                      ) {
                        Column(
                          modifier = Modifier.padding(8.dp),
                          horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                          Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, maxLines = 1)
                          Spacer(modifier = Modifier.height(4.dp))
                          Text(count, style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.Bold)
                        }
                      }
                    }
                  }
                }
              }
            }
            else -> {
              Card(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 20.dp, vertical = 24.dp),
                colors = CardDefaults.cardColors(
                  containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                shape = RoundedCornerShape(16.dp)
              ) {
                Column(
                  modifier = Modifier.padding(20.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.Home,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(20.dp)
                    )
                    Text(
                      text = "TRUSTED RESIDENCE ENVELOPE",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.outline,
                      letterSpacing = 1.sp,
                      fontWeight = FontWeight.Bold
                    )
                  }

                  Text(
                    text = "Hello, ${user?.fullName ?: "Valued Member"}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                  )

                  HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                  )

                  Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                      Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = "Home Address",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                      )
                      Text(
                        text = user?.homeAddress ?: "Establishing registered primary residence...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                    }

                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                      Icon(
                        imageVector = Icons.Default.Email,
                        contentDescription = "Email Address",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                      )
                      Text(
                        text = user?.email ?: "Retrieving contact profile...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                    }

                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                      Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = "Contact Number",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                      )
                      Text(
                        text = user?.contactNumber ?: "Retrieving contact details...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                    }
                  }
                }
              }
            }
          }
        }

        // PHYSICAL RED BUTTON HERO COMPONENT
        item {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            
            Spacer(modifier = Modifier.height(12.dp))

            // The Pulse Base Ring
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier
                .size(240.dp)
                .scale(displayScale)
            ) {
              
              // Pulsing halo container rings (Canvas styled soft colors)
              Box(
                modifier = Modifier
                  .size(230.dp)
                  .background(
                    color = if (isRecording) {
                      MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                    } else {
                      MaterialTheme.colorScheme.secondary.copy(alpha = 0.04f)
                    },
                    shape = CircleShape
                  )
              )

              Box(
                modifier = Modifier
                  .size(190.dp)
                  .background(
                    color = if (isRecording) {
                      MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                    } else {
                      MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f)
                    },
                    shape = CircleShape
                  )
              )
              
              // Real tactile button container
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                  .size(148.dp)
                  .clip(CircleShape)
                  .border(4.dp, Color.White, CircleShape)
                  .clickable { viewModel.triggerVoiceCommandSimulation() }
                  .testTag("the_red_button")
              ) {
                // Metallic high-end red gradient ring
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier
                    .fillMaxSize()
                    .background(
                      brush = Brush.verticalGradient(
                        colors = listOf(
                          Color(0xFFE53935),
                          Color(0xFFB71C1C)
                        )
                      )
                    )
                ) {
                  Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                  ) {
                    Icon(
                      imageVector = if (isRecording) Icons.Default.Hearing else Icons.Outlined.Mic,
                      contentDescription = "Voice microphone activation trigger",
                      tint = Color.White,
                      modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                      text = if (isRecording) "LISTENING" else "TAP BUTTON",
                      style = MaterialTheme.typography.labelSmall.copy(
                        color = Color.White.copy(alpha = 0.9f),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                      )
                    )
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Simulated Voice Visual Waveform (if recording)
            AnimatedVisibility(
              visible = isRecording,
              enter = fadeIn() + expandVertically(),
              exit = fadeOut() + shrinkVertically()
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                  modifier = Modifier.height(48.dp),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  waveformData.forEach { heightVal ->
                    val animatedHeight by animateDpAsState(
                      targetValue = heightVal.dp,
                      animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                      label = ""
                    )
                    Box(
                      modifier = Modifier
                        .width(4.dp)
                        .height(animatedHeight)
                        .background(
                          brush = Brush.verticalGradient(
                            colors = listOf(
                              MaterialTheme.colorScheme.primary,
                              MaterialTheme.colorScheme.primaryContainer
                            )
                          ),
                          shape = RoundedCornerShape(2.dp)
                        )
                    )
                  }
                }
                Spacer(modifier = Modifier.height(8.dp))
              }
            }

            // Recognized command speech label
            spokenCommand?.let { cmd ->
              Text(
                text = cmd,
                style = MaterialTheme.typography.bodyMedium.copy(
                  fontWeight = FontWeight.Medium,
                  color = if (isRecording) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier
                  .padding(horizontal = 40.dp)
                  .testTag("spoken_text_label")
              )
            }

            Spacer(modifier = Modifier.height(28.dp))
          }
        }

        // ACTIVE CONCIERGE FEED TITLE ROW
        item {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "ACTIVE DISPATCH HISTORY",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.secondary,
              letterSpacing = 1.2.sp,
              fontWeight = FontWeight.Bold
            )
            if (requests.isNotEmpty()) {
              Text(
                text = "Clear History",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                  .clickable { viewModel.clearHistory() }
                  .testTag("clear_history_button")
              )
            }
          }
        }

        if (currentRole == "Admin") {
          if (firebaseQueries.isEmpty()) {
            item {
              Card(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = borderStroke()
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp, horizontal = 24.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.Center
                ) {
                  Icon(
                    imageVector = Icons.Default.RadioButtonChecked,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.size(56.dp)
                  )
                  Spacer(modifier = Modifier.height(16.dp))
                  Text(
                    text = "No Submitted Queries Yet",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                  )
                  Spacer(modifier = Modifier.height(8.dp))
                  Text(
                    text = "Awaiting real-time member audio submissions...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    textAlign = TextAlign.Center
                  )
                }
              }
            }
          } else {
            items(firebaseQueries, key = { it.id }) { query ->
              val sdf = remember { SimpleDateFormat("hh:mm a, dd MMM", Locale.getDefault()) }
              val formattedTime = remember(query.timestamp) { sdf.format(Date(query.timestamp)) }
              val isItemPlaying = currentlyPlayingUrl == query.audioUrl

              Card(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 20.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = borderStroke()
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = query.userName,
                      style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                      )
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                      text = "Sent: $formattedTime",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                      text = "ID: ${query.userId.take(8)}... | Status: ${query.status}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.outline
                    )
                  }

                  IconButton(
                    onClick = {
                      if (isItemPlaying) {
                        viewModel.stopRemotePlayback()
                      } else {
                        viewModel.playRemoteUri(query.audioUrl) {}
                      }
                    },
                    modifier = Modifier
                      .size(48.dp)
                      .background(
                        color = if (isItemPlaying) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        else MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f),
                        shape = CircleShape
                      )
                  ) {
                    Icon(
                      imageVector = if (isItemPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                      contentDescription = "Play audio query",
                      tint = if (isItemPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                    )
                  }
                }
              }
            }
          }
        } else {
          // Empty Feed Placeholder State (following design rules)
          if (requests.isEmpty()) {
            item {
              Card(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = borderStroke()
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp, horizontal = 24.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.Center
                ) {
                  Icon(
                    imageVector = Icons.Default.RadioButtonChecked,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.size(56.dp)
                  )
                  Spacer(modifier = Modifier.height(16.dp))
                  Text(
                    text = "Standby Status Secure",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                  )
                  Spacer(modifier = Modifier.height(8.dp))
                  Text(
                    text = "No active dispatches. Your personal concierge units are idling standby. Tap the Red Button above to request trusted service.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                  )
                }
              }
            }
          } else {
            // Dynamic Requests List Mapping
            items(requests, key = { it.id }) { request ->
              RequestItemCard(
                request = request,
                currentRole = currentRole,
                currentUser = user,
                onUpdate = { newStatus, notes, responder ->
                  viewModel.updateRequestDetails(request.id, newStatus, notes, responder)
                },
                onDelete = { viewModel.removeRequest(request.id) }
              )
            }
          }
        }
      }
        } else {
          UserHomeDashboard(
            viewModel = viewModel,
            requests = requests,
            user = user,
            modifier = Modifier.weight(1f)
          )
        }
      }
    }
  }
}
}

@Composable
fun RequestItemCard(
  request: ConciergeRequest,
  currentRole: String,
  currentUser: com.example.data.local.UserAccount?,
  onUpdate: (String, String, String) -> Unit,
  onDelete: () -> Unit,
  modifier: Modifier = Modifier
) {
  val icon = when (request.requestType) {
    "Electrical Service" -> Icons.Default.Bolt
    "Travel Concierge" -> Icons.Default.FlightTakeoff
    "Security & Lock" -> Icons.Default.Lock
    "Premium Catering" -> Icons.Default.Restaurant
    "Estate Management" -> Icons.Default.HomeWork
    "HVAC Emergency Desk" -> Icons.Default.Air
    "Fine Dining Porter" -> Icons.Default.LocalBar
    "Secure Logistics Courier" -> Icons.Default.LockClock
    "Emergency Grounds" -> Icons.Default.Grass
    else -> Icons.Default.AutoAwesome
  }

  val statusBgColor = when (request.status) {
    "Completed" -> Color(0xFFE8F5E9)
    "Dispatched" -> Color(0xFFFFEBEE)
    "In Progress" -> Color(0xFFE3F2FD)
    else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
  }

  val statusTextColor = when (request.status) {
    "Completed" -> Color(0xFF2E7D32)
    "Dispatched" -> Color(0xFFC62828)
    "In Progress" -> Color(0xFF1565C0)
    else -> MaterialTheme.colorScheme.primary
  }

  val sdf = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }
  val formattedTime = remember(request.timestamp) { sdf.format(Date(request.timestamp)) }

  Card(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 20.dp, vertical = 6.dp)
      .testTag("request_card_${request.id}"),
    shape = RoundedCornerShape(12.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ),
    border = borderStroke()
  ) {
    Column(
      modifier = Modifier.padding(16.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Box(
            modifier = Modifier
              .size(36.dp)
              .background(
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                shape = CircleShape
              ),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = icon,
              contentDescription = request.requestType,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp)
            )
          }

          Column {
            Text(
              text = request.requestType,
              style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              )
            )
            Text(
              text = formattedTime,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.outline
            )
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          // Status Badge
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(99.dp))
              .background(statusBgColor)
              .padding(horizontal = 10.dp, vertical = 4.dp)
          ) {
            Text(
              text = request.status.uppercase(),
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                color = statusTextColor,
                fontSize = 10.sp,
                letterSpacing = 0.5.sp
              )
            )
          }

          IconButton(
            onClick = onDelete,
            modifier = Modifier.size(24.dp).testTag("delete_request_${request.id}")
          ) {
            Icon(
              imageVector = Icons.Outlined.Delete,
              contentDescription = "Cancel request dispatch",
              tint = MaterialTheme.colorScheme.outline,
              modifier = Modifier.size(18.dp)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = request.description,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
        lineHeight = 20.sp
      )

      HorizontalDivider(
        modifier = Modifier.padding(vertical = 12.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
      )

      // Response/Resolutiom notes representation in luxury layout
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
      ) {
        Icon(
          imageVector = Icons.Default.Shield,
          contentDescription = null,
          tint = statusTextColor.copy(alpha = 0.8f),
          modifier = Modifier.size(16.dp).padding(top = 2.dp)
        )
        Column {
          Text(
            text = request.responderName,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Text(
            text = request.responseNotes,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary,
            lineHeight = 18.sp
          )
        }
      }

      // ----------------------------------------------------
      // Role administrative response panel injection (Admin / Vendor)
      // ----------------------------------------------------
      if (currentRole == "Admin" || currentRole == "Vendor") {
        var isEditing by remember { mutableStateOf(false) }
        var selectedStatus by remember { mutableStateOf(request.status) }
        var typedNotes by remember { mutableStateOf(request.responseNotes) }

        Spacer(modifier = Modifier.height(12.dp))

        if (!isEditing) {
          FilledTonalButton(
            onClick = { isEditing = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp)
          ) {
            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Update Response Log")
          }
        } else {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
              .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Text(
              text = "ADMIN/VENDOR REPLY CONSOLE",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary
            )

            Row(
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              listOf("In Progress", "Completed", "Dispatched").forEach { statusOpt ->
                val active = selectedStatus == statusOpt
                FilterChip(
                  selected = active,
                  onClick = { selectedStatus = statusOpt },
                  label = { Text(statusOpt) }
                )
              }
            }

            Text(
              text = "QUICK TEMPLATES (TAP TO CHOOSE):",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.outline
            )
            val templates = when (request.requestType) {
              "Electrical Service" -> listOf(
                "Restored electrical mains circuit breakers. Load factor tested stable.",
                "Dispatched engineering team. Circuit board secured."
              )
              "Catering", "Premium Catering", "Fine Dining Porter" -> listOf(
                "Table reservations successfully locked under VIP resident priority status.",
                "Bespoke ingredients confirmed with culinary chef."
              )
              else -> listOf(
                "Safety & Dispatch responder checked-in on location. Action underway.",
                "Incident successfully concluded under Red Button priority protocol."
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              templates.forEach { tmp ->
                AssistChip(
                  onClick = { typedNotes = tmp },
                  label = { Text(tmp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
              }
            }

            OutlinedTextField(
              value = typedNotes,
              onValueChange = { typedNotes = it },
              placeholder = { Text("Response log details...") },
              modifier = Modifier.fillMaxWidth(),
              textStyle = MaterialTheme.typography.bodyMedium
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
              TextButton(onClick = { isEditing = false }) {
                Text("Cancel")
              }
              Button(
                onClick = {
                  onUpdate(selectedStatus, typedNotes, currentUser?.fullName ?: "Duty Responder")
                  isEditing = false
                }
              ) {
                Text("Apply")
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun borderStroke() = androidx.compose.foundation.BorderStroke(
  width = 1.dp,
  color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
)

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun UserHomeDashboard(
  viewModel: ConciergeViewModel,
  requests: List<ConciergeRequest>,
  user: com.example.data.local.UserAccount?,
  modifier: Modifier = Modifier
) {
  val scope = rememberCoroutineScope()
  
  val recordingError by viewModel.recordingError.collectAsState()
  val permissionGranted by viewModel.permissionGranted.collectAsState()

  // Large Red Button States tracking
  var buttonState by remember { mutableStateOf(UserButtonState.IDLE) }
  var recordingSeconds by remember { mutableStateOf(0) }
  
  val context = LocalContext.current
  val activity = context as? Activity
  
  var hasMicPermission by remember {
    mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
  }
  
  var showExplanationBeforePrompt by remember { mutableStateOf(false) }
  var showPermanentDeniedDialog by remember { mutableStateOf(false) }

  // Observe ON_RESUME to catch any modifications done by the user in App Info system settings
  val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
      if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
        hasMicPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  val micLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { isGranted ->
    hasMicPermission = isGranted
    if (isGranted) {
      viewModel.startRecording()
      buttonState = UserButtonState.RECORDING
    } else {
      val rationale = activity?.let {
        ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.RECORD_AUDIO)
      } ?: false
      if (!rationale) {
        showPermanentDeniedDialog = true
      }
    }
  }
  
  // Carousel and instructions local state
  var currentCarouselPage by remember { mutableStateOf(0) }
  val carouselImages = remember {
    listOf(
      HomeServiceCategory(
        title = "Geyser Fixing & Repair",
        subtitle = "Quick water heater troubleshooting & replacement",
        imageUrl = "https://images.unsplash.com/photo-1584622650111-993a426fbf0a?auto=format&fit=crop&w=600&q=80"
      ),
      HomeServiceCategory(
        title = "Plumbing Services",
        subtitle = "Leak detection, valve replacements & sanitary repair",
        imageUrl = "https://images.unsplash.com/photo-1504328345606-18bbc8c9d7d1?auto=format&fit=crop&w=600&q=80"
      ),
      HomeServiceCategory(
        title = "Deep Home Cleaning",
        subtitle = "Full sanitization, dust-free rooms & sparkly kitchens",
        imageUrl = "https://images.unsplash.com/photo-1581578731548-c64695cc6952?auto=format&fit=crop&w=600&q=80"
      ),
      HomeServiceCategory(
        title = "Electrical Fixing & Wiring",
        subtitle = "Fuse checks, smart switch fittings & light repair",
        imageUrl = "https://images.unsplash.com/photo-1558211516-068b3d0f502b?auto=format&fit=crop&w=600&q=80"
      ),
      HomeServiceCategory(
        title = "AC Repair & Servicing",
        subtitle = "Filter wash, gas refill & optimal cooling repair",
        imageUrl = "https://images.unsplash.com/photo-1563720223185-11003d516935?auto=format&fit=crop&w=600&q=80"
      ),
      HomeServiceCategory(
        title = "Carpentry & Assembly",
        subtitle = "Wardrobe fix, hinges setup & furniture polish",
        imageUrl = "https://images.unsplash.com/photo-1540555700478-4be289fbecef?auto=format&fit=crop&w=600&q=80"
      ),
      HomeServiceCategory(
        title = "Appliance Repair",
        subtitle = "Hardware diagnostics & direct spares maintenance",
        imageUrl = "https://images.unsplash.com/photo-1581092160607-ee22621dd758?auto=format&fit=crop&w=600&q=80"
      ),
      HomeServiceCategory(
        title = "Home Painting Services",
        subtitle = "Fresh interior coats, premium textures & waterproofing",
        imageUrl = "https://images.unsplash.com/photo-1562259949-e8e7689d7828?auto=format&fit=crop&w=600&q=80"
      ),
      HomeServiceCategory(
        title = "Pest Control Treatment",
        subtitle = "Eco-friendly protection, termite wash & sanitation",
        imageUrl = "https://images.unsplash.com/photo-1605333504149-cae9bda53205?auto=format&fit=crop&w=600&q=80"
      ),
      HomeServiceCategory(
        title = "Sofa & Carpet Cleaning",
        subtitle = "Deep vacuuming, dry shampooing & upholstery care",
        imageUrl = "https://images.unsplash.com/photo-1527515637462-cff94eecc1ac?auto=format&fit=crop&w=600&q=80"
      )
    )
  }
  
  LaunchedEffect(Unit) {
    while (true) {
      delay(4000)
      currentCarouselPage = (currentCarouselPage + 1) % carouselImages.size
    }
  }

  // Multilingual dynamic translations (English, Hindi, Kannada)
  var currentLangIndex by remember { mutableStateOf(0) }
  val languageInstructions = remember {
    listOf(
      "Press and hold the red microphone button to record your issue.",
      "अपनी समस्या रिकॉर्ड करने के लिए लाल माइक्रोफ़ोन बटन दबाएं।",
      "ನಿಮ್ಮ ಸಮಸ್ಯೆಯನ್ನು ರೆಕಾರ್ಡ್ ಮಾಡಲು ಕೆಂಪು ಮೈಕ್ರೊಫೋನ್ ಬಟನ್ ಒತ್ತಿರಿ."
    )
  }
  
  LaunchedEffect(Unit) {
    while (true) {
      delay(3500)
      currentLangIndex = (currentLangIndex + 1) % languageInstructions.size
    }
  }

  // Live Timer Coroutine
  LaunchedEffect(buttonState) {
    if (buttonState == UserButtonState.RECORDING) {
      recordingSeconds = 0
      while (buttonState == UserButtonState.RECORDING) {
        delay(1000)
        recordingSeconds++
      }
    }
  }

  // Live playback system simulation
  var isPlaying by remember { mutableStateOf(false) }
  var playbackSeconds by remember { mutableStateOf(0) }
  
  LaunchedEffect(isPlaying) {
    if (isPlaying) {
      while (isPlaying) {
        delay(1000)
        playbackSeconds++
        if (playbackSeconds >= recordingSeconds && recordingSeconds > 0) {
          isPlaying = false
          playbackSeconds = 0
        }
      }
    }
  }

  // Pulse animation when recording
  val infiniteTransition = rememberInfiniteTransition(label = "recording_pulse_core")
  val pulseScale by infiniteTransition.animateFloat(
    initialValue = 1.0f,
    targetValue = 1.18f,
    animationSpec = infiniteRepeatable(
      animation = tween(900, easing = LinearOutSlowInEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "pulse_scale"
  )
  val pulseAlpha by infiniteTransition.animateFloat(
    initialValue = 0.45f,
    targetValue = 0.0f,
    animationSpec = infiniteRepeatable(
      animation = tween(900, easing = LinearOutSlowInEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "pulse_alpha"
  )

  // Waveform heights during live recording
  var liveWaveformHeights by remember { mutableStateOf(List(9) { 8.dp }) }
  LaunchedEffect(buttonState) {
    if (buttonState == UserButtonState.RECORDING) {
      while (buttonState == UserButtonState.RECORDING) {
        delay(150)
        liveWaveformHeights = List(9) { Random.nextInt(6, 36).dp }
      }
    }
  }

  // Submit successful overlay confirmation HUD
  var showSuccessOverlay by remember { mutableStateOf(false) }
  
  Box(modifier = modifier.fillMaxSize()) {
    Column(modifier = Modifier.fillMaxSize()) {
      // 1. Scrollable core content block
      Column(
        modifier = Modifier
          .weight(1f)
          .verticalScroll(rememberScrollState())
          .padding(bottom = 16.dp)
      ) {
        
        // Horizontal Image Carousel representing premium home services
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .height(180.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .border(1.5.dp, Color(0xFFF0EDED), RoundedCornerShape(20.dp))
        ) {
          Crossfade(
            targetState = carouselImages[currentCarouselPage],
            animationSpec = tween(900),
            label = "carousel_transition"
          ) { category ->
            Box(
              modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            ) {
              AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                  .data(category.imageUrl)
                  .crossfade(true)
                  .build(),
                contentDescription = category.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
              )
              
              // Dark gradient bottom overlay for premium styling and text readability
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .background(
                    Brush.verticalGradient(
                      colors = listOf(
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.2f),
                        Color.Black.copy(alpha = 0.85f)
                      )
                    )
                  )
              )
              
              // Text Content Overlay indicating the service category
              Column(
                modifier = Modifier
                  .align(Alignment.BottomStart)
                  .padding(horizontal = 16.dp, vertical = 12.dp)
              ) {
                Text(
                  text = category.title,
                  style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                  )
                )
                Text(
                  text = category.subtitle,
                  style = MaterialTheme.typography.bodySmall.copy(
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 11.sp,
                    lineHeight = 14.sp
                  ),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
          }
          
          // Page indicators
          Row(
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .padding(bottom = 12.dp, end = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            carouselImages.forEachIndexed { idx, _ ->
              Box(
                modifier = Modifier
                  .size(if (currentCarouselPage == idx) 6.dp else 4.dp)
                  .clip(CircleShape)
                  .background(if (currentCarouselPage == idx) Color.White else Color.White.copy(alpha = 0.4f))
              )
            }
          }
        }

        // Welcome Header Label
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Text(
            text = "Welcome to Red Button",
            style = MaterialTheme.typography.headlineMedium.copy(
              fontWeight = FontWeight.ExtraBold,
              fontSize = 28.sp,
              lineHeight = 34.sp
            ),
            color = Color(0xFF1B1C1C),
            textAlign = TextAlign.Center
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "What's the issue?",
            style = MaterialTheme.typography.titleMedium.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 18.sp
            ),
            color = Color(0xFFAF101A)
          )
        }

        // Recording failure warning labels (e.g. background lock, permissions)
        recordingError?.let { err ->
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = err,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
          )
        }

        // Animated Translation Instructions Text Area
        Spacer(modifier = Modifier.height(10.dp))
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .height(44.dp),
          contentAlignment = Alignment.Center
        ) {
          Crossfade(
            targetState = languageInstructions[currentLangIndex],
            animationSpec = tween(700),
            label = "lang_instructions_transition"
          ) { promptText ->
            Text(
              text = promptText,
              style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.5.sp,
                lineHeight = 18.sp
              ),
              color = Color(0xFF5D5F5F),
              textAlign = TextAlign.Center,
              modifier = Modifier.fillMaxWidth()
            )
          }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Central Red Button Section with 3 States
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          
          // State-Driven Top Visualization
          Box(
            modifier = Modifier.height(40.dp),
            contentAlignment = Alignment.Center
          ) {
            if (buttonState == UserButtonState.RECORDING) {
              // Pulse waveform indicator
              Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                liveWaveformHeights.forEach { h ->
                  Box(
                    modifier = Modifier
                      .width(3.dp)
                      .height(h)
                      .clip(CircleShape)
                      .background(Color(0xFFE53935))
                  )
                }
              }
            } else if (buttonState == UserButtonState.RECORDED) {
              // Clean playback visual
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(
                  imageVector = if (isPlaying) Icons.Default.Hearing else Icons.Default.VolumeUp,
                  contentDescription = null,
                  tint = Color(0xFFAF101A)
                )
                Text(
                  text = if (isPlaying) "Playing: ${formatTimeFraction(playbackSeconds)} / ${formatTimeFraction(recordingSeconds)}"
                         else "Recording saved (${formatTimeFraction(recordingSeconds)}s)",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = Color(0xFF5D5F5F)
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          // Main Interactive Red Button
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(240.dp)
          ) {
            
            // Dynamic pulse graphics for RECORDING state
            if (buttonState == UserButtonState.RECORDING) {
              Box(
                modifier = Modifier
                  .size(190.dp * pulseScale)
                  .clip(CircleShape)
                  .background(Color(0xFFE53935).copy(alpha = pulseAlpha))
              )
              Box(
                modifier = Modifier
                  .size(165.dp * (pulseScale + 0.1f))
                  .clip(CircleShape)
                  .background(Color(0xFFE53935).copy(alpha = pulseAlpha * 0.5f))
              )
            }

            // Outer resting halo ring
            Box(
              modifier = Modifier
                .size(175.dp)
                .clip(CircleShape)
                .background(
                  if (buttonState == UserButtonState.RECORDING) Color(0xFFE53935).copy(alpha = 0.1f)
                  else Color(0xFF5D5F5F).copy(alpha = 0.05f)
                )
            )

            // Real physical button circular layout
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier
                .size(140.dp)
                .clip(CircleShape)
                .border(4.dp, Color.White, CircleShape)
                .clickable {
                  if (buttonState == UserButtonState.IDLE) {
                    val isGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                    if (isGranted) {
                      viewModel.startRecording()
                      buttonState = UserButtonState.RECORDING
                    } else {
                      val rationale = activity?.let {
                        ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.RECORD_AUDIO)
                      } ?: false
                      if (!rationale) {
                        showPermanentDeniedDialog = true
                      } else {
                        showExplanationBeforePrompt = true
                      }
                    }
                  } else if (buttonState == UserButtonState.RECORDING) {
                    viewModel.stopRecording()
                    buttonState = UserButtonState.RECORDED
                  }
                }
                .testTag("signature_red_button")
            ) {
              // Gradient texture red background matching guidelines
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                  .fillMaxSize()
                  .background(
                    brush = Brush.verticalGradient(
                      colors = listOf(
                        Color(0xFFE53935),
                        Color(0xFFB71C1C)
                      )
                    )
                  )
              ) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.Center
                ) {
                  Icon(
                    imageVector = when (buttonState) {
                      UserButtonState.RECORDING -> Icons.Default.Hearing
                      UserButtonState.RECORDED -> if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow
                      else -> Icons.Default.Mic
                    },
                    contentDescription = "Signature red microphone button",
                    tint = Color.White,
                    modifier = Modifier.size(44.dp)
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = when (buttonState) {
                      UserButtonState.RECORDING -> "RECORDING"
                      UserButtonState.RECORDED -> if (isPlaying) "PLAYING" else "PLAY"
                      else -> "TAP"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = Color.White.copy(alpha = 0.9f),
                      fontWeight = FontWeight.Bold,
                      letterSpacing = 1.sp
                    )
                  )
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          // Multi-state Dynamic Console Options underneath
          Crossfade(targetState = buttonState, label = "console_state_transition") { activeState ->
            when (activeState) {
              UserButtonState.RECORDING -> {
                // Recording active: display live timer and clean "Stop" button
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Text(
                    text = "Timer: ${formatTimeFraction(recordingSeconds)}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFF1B1C1C)
                  )
                  
                  // Stop button
                  Button(
                    onClick = {
                      viewModel.stopRecording()
                      buttonState = UserButtonState.RECORDED
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B1C1C)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("stop_recording_button")
                  ) {
                    Icon(imageVector = Icons.Default.Stop, contentDescription = "Stop", tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Stop Recording", color = Color.White)
                  }
                }
              }
              UserButtonState.RECORDED -> {
                // Recorded active: Swap option buttons: "Play", "Delete" and "Submit" as hierarchical elements
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    
                    // Play Recording toggle action
                    OutlinedButton(
                      onClick = {
                        if (isPlaying) {
                          viewModel.stopPlayback()
                          isPlaying = false
                        } else {
                          isPlaying = true
                          viewModel.playRecording {
                            isPlaying = false
                          }
                        }
                      },
                      shape = RoundedCornerShape(12.dp),
                      modifier = Modifier.weight(1f)
                    ) {
                      Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play/pause voice"
                      )
                      Spacer(modifier = Modifier.width(4.dp))
                      Text(if (isPlaying) "Pause" else "Play Rec")
                    }

                    // Delete Recording button
                    OutlinedButton(
                      onClick = {
                        isPlaying = false
                        playbackSeconds = 0
                        recordingSeconds = 0
                        buttonState = UserButtonState.IDLE
                        viewModel.deleteLocalRecording()
                      },
                      shape = RoundedCornerShape(12.dp),
                      colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFBA1A1A)),
                      modifier = Modifier.weight(1f)
                    ) {
                      Icon(imageVector = Icons.Default.Delete, contentDescription = "Discard")
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("Delete")
                    }
                  }

                  // Standalone Prominent "Submit" button sitting strictly below the options row
                  var isUploading by remember { mutableStateOf(false) }

                  Button(
                    onClick = {
                      isPlaying = false
                      playbackSeconds = 0
                      isUploading = true
                      
                      viewModel.submitRecording { success ->
                        isUploading = false
                        if (success) {
                          scope.launch {
                            showSuccessOverlay = true
                            delay(2800)
                            showSuccessOverlay = false
                          }
                          buttonState = UserButtonState.IDLE
                          recordingSeconds = 0
                        }
                      }
                    },
                    enabled = !isUploading,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFAF101A)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(48.dp)
                      .testTag("submit_voice_recording")
                  ) {
                    if (isUploading) {
                      CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                      Spacer(modifier = Modifier.width(8.dp))
                      Text("Uploading...", color = Color.White)
                    } else {
                      Text("Submit Dispatch Query", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                  }
                }
              }
              else -> {
                // Idle status default
                Text(
                  text = "Tap to Record",
                  style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFAF101A)
                  ),
                  textAlign = TextAlign.Center
                )
              }
            }
          }
        }

      }
    }

    // Success overlay badge HUD prompt
    AnimatedVisibility(
      visible = showSuccessOverlay,
      enter = fadeIn() + scaleIn(initialScale = 0.85f),
      exit = fadeOut() + scaleOut(targetScale = 0.85f)
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.Black.copy(alpha = 0.45f)),
        contentAlignment = Alignment.Center
      ) {
        Card(
          colors = CardDefaults.cardColors(containerColor = Color.White),
          shape = RoundedCornerShape(20.dp),
          elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
          modifier = Modifier
            .width(280.dp)
            .padding(16.dp)
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Box(
              modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(Color(0xFFE8F5E9)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = Color(0xFF2E7D32),
                modifier = Modifier.size(40.dp)
              )
            }
            Text(
              text = "Request Dispatched",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = Color(0xFF1B1C1C),
              textAlign = TextAlign.Center
            )
            Text(
              text = "Voice command analyzed and matching concierge units notified successfully.",
              style = MaterialTheme.typography.bodyMedium,
              color = Color(0xFF5D5F5F),
              textAlign = TextAlign.Center
            )
          }
        }
      }
    }
  }

  if (showExplanationBeforePrompt) {
    AlertDialog(
      onDismissRequest = { showExplanationBeforePrompt = false },
      title = {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Icon(
            imageVector = Icons.Default.Mic,
            contentDescription = "Microphone icon",
            tint = MaterialTheme.colorScheme.primary
          )
          Text("Microphone Authorization Required")
        }
      },
      text = {
        Text(
          "To record your voice dispatches and issues when clicking the Red Button, local microphone access is required. Tap 'Enable Audio' below to set this up.",
          style = MaterialTheme.typography.bodyMedium,
          lineHeight = 20.sp
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showExplanationBeforePrompt = false
            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
          },
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935))
        ) {
          Text("Enable Audio")
        }
      },
      dismissButton = {
        TextButton(onClick = { showExplanationBeforePrompt = false }) {
          Text("Cancel")
        }
      },
      shape = RoundedCornerShape(16.dp)
    )
  }

  if (showPermanentDeniedDialog) {
    AlertDialog(
      onDismissRequest = { showPermanentDeniedDialog = false },
      title = {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Icon(
            imageVector = Icons.Default.Warning,
            contentDescription = "Alert icon",
            tint = MaterialTheme.colorScheme.error
          )
          Text("Mic Permissions Restricted")
        }
      },
      text = {
        Text(
          "System microphone authorizations have been permanently restricted for this app. Please navigate to Android System Settings -> Permissions to grant Microphone access details.",
          style = MaterialTheme.typography.bodyMedium,
          lineHeight = 20.sp
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showPermanentDeniedDialog = false
            try {
              val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
              }
              context.startActivity(intent)
            } catch (e: Exception) {
              android.util.Log.e("DashboardScreen", "Error opening Settings screen", e)
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935))
        ) {
          Text("Open App Settings")
        }
      },
      dismissButton = {
        TextButton(onClick = { showPermanentDeniedDialog = false }) {
          Text("Close")
        }
      },
      shape = RoundedCornerShape(16.dp)
    )
  }
}

// Formatting string helper function
fun formatTimeFraction(secValue: Int): String {
  val minutes = secValue / 60
  val seconds = secValue % 60
  return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
}

enum class UserButtonState {
  IDLE,
  RECORDING,
  RECORDED
}

data class HomeServiceCategory(
  val title: String,
  val subtitle: String,
  val imageUrl: String
)

@Composable
fun SubmissionSuccessScreen(
  viewModel: ConciergeViewModel,
  modifier: Modifier = Modifier
) {
  var animateTrigger by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(
    targetValue = if (animateTrigger) 1.1f else 0.7f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessLow
    ),
    label = "success_scale"
  )
  val alpha by animateFloatAsState(
    targetValue = if (animateTrigger) 1.0f else 0.0f,
    animationSpec = tween(durationMillis = 600),
    label = "success_alpha"
  )

  LaunchedEffect(Unit) {
    animateTrigger = true
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .padding(24.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .align(Alignment.Center),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
      Box(
        modifier = Modifier
          .size(100.dp)
          .scale(scale)
          .alpha(alpha)
          .background(
            color = Color(0xFFE8F5E9),
            shape = CircleShape
          )
          .border(2.dp, Color(0xFF2E7D32), CircleShape),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Default.Check,
          contentDescription = "Success checkmark",
          tint = Color(0xFF2E7D32),
          modifier = Modifier.size(54.dp)
        )
      }

      Text(
        text = "Issue Successfully Submitted!",
        style = MaterialTheme.typography.headlineMedium.copy(
          fontWeight = FontWeight.Bold,
          textAlign = TextAlign.Center
        ),
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(horizontal = 16.dp).testTag("success_headline")
      )

      Text(
        text = "Our team and available vendor partners have been notified. You can track this request anytime in your Record History.",
        style = MaterialTheme.typography.bodyLarge.copy(
          textAlign = TextAlign.Center,
          lineHeight = 24.sp
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 24.dp).testTag("success_subtitle")
      )
    }

    Button(
      onClick = {
        viewModel.deleteLocalRecording()
        viewModel.setActiveSubScreen("home")
      },
      colors = ButtonDefaults.buttonColors(
        containerColor = Color(0xFFAF101A)
      ),
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier
        .fillMaxWidth()
        .height(52.dp)
        .align(Alignment.BottomCenter)
        .padding(bottom = 8.dp)
        .testTag("back_to_home_button")
    ) {
      Text(
        text = "Back to Home",
        style = MaterialTheme.typography.titleMedium.copy(
          fontWeight = FontWeight.Bold,
          color = Color.White
        )
      )
    }
  }
}

// ==========================================
// ADMIN DASHBOARD CONSOLE & FEATURES SECTION
// ==========================================

enum class AdminPanelState {
  Console,
  UsersList,
  UserDetails,
  VendorsList,
  VendorDetails
}

@Composable
fun AdminDashboardConsole(
  viewModel: ConciergeViewModel,
  user: com.example.data.local.UserAccount?,
  modifier: Modifier = Modifier
) {
  var activePanel by remember { mutableStateOf(AdminPanelState.Console) }
  var selectedUserAccount by remember { mutableStateOf<com.example.data.local.UserAccount?>(null) }
  var selectedVendorAccount by remember { mutableStateOf<com.example.data.local.UserAccount?>(null) }

  val totalQueries by viewModel.totalQueriesCount.collectAsState()
  val totalUsers by viewModel.totalUsersCount.collectAsState()
  val totalVendors by viewModel.totalVendorsCount.collectAsState()
  val allUsers by viewModel.allUsersList.collectAsState()
  val allVendors by viewModel.allVendorsList.collectAsState()

  // Hardware Back Button handler for smooth Admin flow navigation
  BackHandler(enabled = activePanel != AdminPanelState.Console) {
    activePanel = when (activePanel) {
      AdminPanelState.UserDetails -> AdminPanelState.UsersList
      AdminPanelState.VendorDetails -> AdminPanelState.VendorsList
      AdminPanelState.UsersList, AdminPanelState.VendorsList -> AdminPanelState.Console
      else -> AdminPanelState.Console
    }
  }

  Box(modifier = modifier.fillMaxSize()) {
    when (activePanel) {
      AdminPanelState.Console -> {
        AdminConsoleHome(
          user = user,
          totalQueries = totalQueries,
          totalUsers = totalUsers,
          totalVendors = totalVendors,
          allUsers = allUsers,
          onUsersClick = { activePanel = AdminPanelState.UsersList },
          onVendorsClick = { activePanel = AdminPanelState.VendorsList },
          viewModel = viewModel
        )
      }
      AdminPanelState.UsersList -> {
        AdminUsersListScreen(
          users = allUsers,
          onBack = { activePanel = AdminPanelState.Console },
          onUserSelect = { u ->
            selectedUserAccount = u
            activePanel = AdminPanelState.UserDetails
          }
        )
      }
      AdminPanelState.UserDetails -> {
        val u = selectedUserAccount
        if (u != null) {
          AdminUserDetailsScreen(
            user = u,
            viewModel = viewModel,
            onBack = { activePanel = AdminPanelState.UsersList }
          )
        } else {
          activePanel = AdminPanelState.UsersList
        }
      }
      AdminPanelState.VendorsList -> {
        AdminVendorsListScreen(
          vendors = allVendors,
          onBack = { activePanel = AdminPanelState.Console },
          onVendorSelect = { v ->
            selectedVendorAccount = v
            activePanel = AdminPanelState.VendorDetails
          }
        )
      }
      AdminPanelState.VendorDetails -> {
        val v = selectedVendorAccount
        if (v != null) {
          AdminVendorDetailsScreen(
            vendor = v,
            onBack = { activePanel = AdminPanelState.VendorsList }
          )
        } else {
          activePanel = AdminPanelState.VendorsList
        }
      }
    }
  }
}

@Composable
fun AdminConsoleHome(
  user: com.example.data.local.UserAccount?,
  totalQueries: Int,
  totalUsers: Int,
  totalVendors: Int,
  allUsers: List<com.example.data.local.UserAccount>,
  onUsersClick: () -> Unit,
  onVendorsClick: () -> Unit,
  viewModel: ConciergeViewModel,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val firebaseQueries by viewModel.firebaseQueries.collectAsState()
  val currentlyPlayingUrl by viewModel.currentlyPlayingUrl.collectAsState()

  var searchQuery by remember { mutableStateOf("") }

  val filteredQueries = remember(firebaseQueries, searchQuery) {
    if (searchQuery.isBlank()) {
      firebaseQueries
    } else {
      firebaseQueries.filter { query ->
        query.userName.contains(searchQuery, ignoreCase = true) ||
        query.status.contains(searchQuery, ignoreCase = true) ||
        allUsers.find { it.uid == query.userId }?.homeAddress?.contains(searchQuery, ignoreCase = true) == true
      }
    }
  }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentPadding = PaddingValues(bottom = 32.dp)
  ) {
    // Welcome Greeting Card
    item {
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 20.dp),
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Security,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
              )
              Text(
                text = "RED BUTTON COMMAND CONSOLE",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 1.2.sp,
                fontWeight = FontWeight.ExtraBold
              )
            }

            val isAdminLoading by viewModel.isAdminLoading.collectAsState()
            IconButton(
              onClick = { viewModel.refreshAdminDashboardData() },
              enabled = !isAdminLoading,
              modifier = Modifier.size(36.dp)
            ) {
              if (isAdminLoading) {
                CircularProgressIndicator(
                  modifier = Modifier.size(20.dp),
                  color = MaterialTheme.colorScheme.primary,
                  strokeWidth = 2.dp
                )
              } else {
                Icon(
                  imageVector = Icons.Default.Refresh,
                  contentDescription = "Refresh Admin Dashboard Data",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp)
                )
              }
            }
          }

          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = "Welcome, Admin Chief Executive",
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onSurface
            )
            Text(
              text = "Enterprise Monitor & Aggregation Center",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.secondary
            )
          }
        }
      }
    }

    item {
      Text(
        text = "SYSTEM METRICS OVERVIEW",
        style = MaterialTheme.typography.labelMedium.copy(
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.secondary,
          letterSpacing = 1.2.sp
        ),
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp)
      )
    }

    // Horizontal Row / Grid of Card Metrics
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        MetricDetailsCard(
          title = "Total Queries",
          count = totalQueries,
          color = MaterialTheme.colorScheme.primary,
          icon = Icons.Default.Hearing,
          onClick = null,
          modifier = Modifier.weight(1f)
        )
        MetricDetailsCard(
          title = "Total Users",
          count = totalUsers,
          color = Color(0xFF1565C0),
          icon = Icons.Default.People,
          onClick = onUsersClick,
          modifier = Modifier.weight(1f)
        )
        MetricDetailsCard(
          title = "Total Vendors",
          count = totalVendors,
          color = Color(0xFF2E7D32),
          icon = Icons.Default.Business,
          onClick = onVendorsClick,
          modifier = Modifier.weight(1f)
        )
      }
    }

    // Search Bar
    item {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
        placeholder = { Text("Search queries by user, status, location...") },
        leadingIcon = {
          Icon(
            imageVector = Icons.Default.Search,
            contentDescription = "Search"
          )
        },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { searchQuery = "" }) {
              Icon(
                imageVector = Icons.Default.Clear,
                contentDescription = "Clear search"
              )
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = MaterialTheme.colorScheme.primary,
          unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
        )
      )
    }

    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 24.dp, end = 24.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "ALL SUBMITTED VOICE QUERIES (${filteredQueries.size})",
          style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.secondary,
            letterSpacing = 1.2.sp
          )
        )
      }
    }

    // Query List
    if (filteredQueries.isEmpty()) {
      item {
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
          ),
          shape = RoundedCornerShape(12.dp),
          border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
          ) {
            Icon(
              imageVector = Icons.Default.Search,
              contentDescription = null,
              modifier = Modifier.size(48.dp),
              tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = if (searchQuery.isNotEmpty()) "No queries match your search" else "No queries submitted yet",
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }
    } else {
      items(filteredQueries, key = { it.id }) { query ->
        val sdf = remember { java.text.SimpleDateFormat("hh:mm a, dd MMM yyyy", java.util.Locale.getDefault()) }
        val formattedTime = remember(query.timestamp) { sdf.format(java.util.Date(query.timestamp)) }
        val isItemPlaying = currentlyPlayingUrl == query.audioUrl

        // Resolve user account to fetch details like address
        val userAcc = remember(allUsers, query.userId) {
          allUsers.find { it.uid == query.userId }
        }
        val homeAddress = userAcc?.homeAddress?.ifEmpty { "No address provided" } ?: "Fetching profile details..."
        val userContact = userAcc?.contactNumber?.ifEmpty { "" } ?: ""
        val userEmail = userAcc?.email?.ifEmpty { "" } ?: ""

        Card(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
          shape = RoundedCornerShape(12.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
          border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Box(
                    modifier = Modifier
                      .size(24.dp)
                      .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape),
                    contentAlignment = Alignment.Center
                  ) {
                    Icon(
                      imageVector = Icons.Default.Person,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(14.dp)
                    )
                  }
                  Text(
                    text = query.userName.ifEmpty { "Anonymous Resident" },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                  )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "Time: $formattedTime",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.outline
                )
              }

              // Status indicator badge
              Box(
                modifier = Modifier
                  .background(
                    color = when (query.status) {
                      "Completed" -> Color(0xFF2E7D32).copy(alpha = 0.12f)
                      "Dispatched" -> Color(0xFFC62828).copy(alpha = 0.12f)
                      "In Progress" -> Color(0xFF1565C0).copy(alpha = 0.12f)
                      else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    },
                    shape = RoundedCornerShape(12.dp)
                  )
                  .padding(horizontal = 10.dp, vertical = 4.dp)
              ) {
                Text(
                  text = query.status,
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = when (query.status) {
                    "Completed" -> Color(0xFF2E7D32)
                    "Dispatched" -> Color(0xFFC62828)
                    "In Progress" -> Color(0xFF1565C0)
                    else -> MaterialTheme.colorScheme.primary
                  }
                )
              }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Spacer(modifier = Modifier.height(8.dp))

            // Location details row
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = "Location details",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp)
              )
              Text(
                text = "Address: $homeAddress",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }

            if (userContact.isNotEmpty() || userEmail.isNotEmpty()) {
              Spacer(modifier = Modifier.height(4.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.Phone,
                  contentDescription = "Contact details",
                  tint = MaterialTheme.colorScheme.outline,
                  modifier = Modifier.size(16.dp)
                )
                Text(
                  text = listOfNotNull(
                    userContact.takeIf { it.isNotEmpty() },
                    userEmail.takeIf { it.isNotEmpty() }
                  ).joinToString(" | "),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.outline
                )
              }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              if (query.audioUrl.isNotEmpty()) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  IconButton(
                    onClick = {
                      if (isItemPlaying) {
                        viewModel.stopRemotePlayback()
                      } else {
                        viewModel.playRemoteUri(query.audioUrl) {}
                      }
                    },
                    modifier = Modifier
                      .size(36.dp)
                      .background(
                        color = if (isItemPlaying) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                        shape = CircleShape
                      )
                  ) {
                    Icon(
                      imageVector = if (isItemPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                      contentDescription = "Play voice audio",
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(18.dp)
                    )
                  }
                  Text(
                    text = if (isItemPlaying) "Playing Request..." else "Listen Request",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isItemPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              } else {
                Spacer(modifier = Modifier.weight(1f))
              }

              IconButton(
                onClick = {
                  viewModel.deleteUserQuery(query.userId.ifEmpty { "anonymous_user" }, query) { success ->
                    if (success) {
                      android.widget.Toast.makeText(context, "Record permanently deleted", android.widget.Toast.LENGTH_SHORT).show()
                    } else {
                      android.widget.Toast.makeText(context, "Error removing query", android.widget.Toast.LENGTH_SHORT).show()
                    }
                  }
                },
                modifier = Modifier
                  .size(36.dp)
                  .background(
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
                    shape = CircleShape
                  )
              ) {
                Icon(
                  imageVector = Icons.Default.Delete,
                  contentDescription = "Delete Query Record",
                  tint = MaterialTheme.colorScheme.error,
                  modifier = Modifier.size(18.dp)
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun MetricDetailsCard(
  title: String,
  count: Int,
  color: Color,
  icon: ImageVector,
  onClick: (() -> Unit)?,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier
      .fillMaxWidth()
      .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ),
    shape = RoundedCornerShape(16.dp),
    border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.3f))
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      Box(
        modifier = Modifier
          .size(42.dp)
          .background(color.copy(alpha = 0.10f), CircleShape),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = color,
          modifier = Modifier.size(24.dp)
        )
      }
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        textAlign = TextAlign.Center,
        maxLines = 1
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = count.toString(),
        style = MaterialTheme.typography.titleLarge.copy(
          fontWeight = FontWeight.Bold,
          color = color
        )
      )
      if (onClick != null) {
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Tap to expand",
          style = MaterialTheme.typography.labelSmall.copy(
            color = color,
            fontWeight = FontWeight.Bold
          )
        )
      }
    }
  }
}

@Composable
fun AdminUsersListScreen(
  users: List<com.example.data.local.UserAccount>,
  onBack: () -> Unit,
  onUserSelect: (com.example.data.local.UserAccount) -> Unit,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      IconButton(onClick = onBack) {
        Icon(Icons.Default.ArrowBack, contentDescription = "Go Back")
      }
      Text(
        text = "Registered Customers",
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        modifier = Modifier.padding(start = 8.dp)
      )
    }

    if (users.isEmpty()) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
      ) {
        Icon(
          imageVector = Icons.Default.People,
          contentDescription = null,
          modifier = Modifier.size(64.dp),
          tint = MaterialTheme.colorScheme.outlineVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
          text = "No customers registered yet",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        items(users) { u ->
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onUserSelect(u) },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(12.dp)
          ) {
            Row(
              modifier = Modifier.padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(40.dp)
                  .background(Color(0xFF1565C0).copy(alpha = 0.1f), CircleShape),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Default.Person,
                  contentDescription = null,
                  tint = Color(0xFF1565C0)
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = u.fullName,
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = "UID: ${u.uid}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.outline
                )
              }
              Icon(
                imageVector = Icons.Default.ArrowForward,
                contentDescription = "Expand",
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(20.dp)
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun AdminUserDetailsScreen(
  user: com.example.data.local.UserAccount,
  viewModel: ConciergeViewModel,
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  val userQueries by viewModel.userHistoryQueries.collectAsState()
  val currentlyPlayingUrl by viewModel.currentlyPlayingUrl.collectAsState()

  LaunchedEffect(user.uid) {
    viewModel.startUserQueriesListener(user.uid)
  }

  DisposableEffect(user.uid) {
    onDispose {
      viewModel.stopUserQueriesListener()
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      IconButton(onClick = onBack) {
        Icon(Icons.Default.ArrowBack, contentDescription = "Go Back")
      }
      Text(
        text = "Customer Profile",
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        modifier = Modifier.padding(start = 8.dp)
      )
    }

    LazyColumn(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      // Profile Details Card
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
          shape = RoundedCornerShape(16.dp),
          border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1565C0).copy(alpha = 0.3f))
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Text(
              text = "REGISTRY PROFILE DETAILS",
              style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF1565C0),
                letterSpacing = 1.2.sp
              )
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            ProfileFieldRow(label = "Full Name", value = user.fullName, icon = Icons.Default.Person)
            ProfileFieldRow(label = "Primary Address", value = user.homeAddress.ifEmpty { "Not Provided" }, icon = Icons.Default.LocationOn)
            ProfileFieldRow(label = "Contact Number", value = user.contactNumber.ifEmpty { "Not Provided" }, icon = Icons.Default.Phone)
            ProfileFieldRow(label = "WhatsApp Number", value = user.whatsappNumber.ifEmpty { "Not Provided" }, icon = Icons.Default.Chat)
            ProfileFieldRow(label = "Email Address", value = user.email.ifEmpty { "Not Provided" }, icon = Icons.Default.Email)
          }
        }
      }

      // Record History Title Header
      item {
        Text(
          text = "USER RECORD HISTORY",
          style = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.secondary,
            letterSpacing = 1.2.sp
          ),
          modifier = Modifier.padding(top = 8.dp)
        )
      }

      // Record History items
      if (userQueries.isEmpty()) {
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center
            ) {
              Icon(
                imageVector = Icons.Default.RadioButtonChecked,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.size(48.dp)
              )
              Spacer(modifier = Modifier.height(12.dp))
              Text(
                text = "No recorded history yet",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      } else {
        items(userQueries, key = { it.id }) { query ->
          val sdf = remember { java.text.SimpleDateFormat("hh:mm a, dd MMM yyyy", java.util.Locale.getDefault()) }
          val formattedTime = remember(query.timestamp) { sdf.format(java.util.Date(query.timestamp)) }
          val isItemPlaying = currentlyPlayingUrl == query.audioUrl

          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Submitted Voice Request",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = formattedTime,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = "Status: ${query.status}",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = if (query.status == "Completed") Color(0xFF2E7D32) else MaterialTheme.colorScheme.primary
                )
              }

              Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                if (query.audioUrl.isNotEmpty()) {
                  IconButton(
                    onClick = {
                      if (isItemPlaying) {
                        viewModel.stopRemotePlayback()
                      } else {
                        viewModel.playRemoteUri(query.audioUrl) {}
                      }
                    },
                    modifier = Modifier
                      .size(44.dp)
                      .background(
                        color = if (isItemPlaying) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        else MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f),
                        shape = CircleShape
                      )
                  ) {
                    Icon(
                      imageVector = if (isItemPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                      contentDescription = "Play/pause recording",
                      tint = if (isItemPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                    )
                  }
                }

                val context = LocalContext.current
                IconButton(
                  onClick = {
                    viewModel.deleteUserQuery(query.userId.ifEmpty { user.uid }, query) { success ->
                      if (success) {
                        android.widget.Toast.makeText(context, "Record permanently deleted", android.widget.Toast.LENGTH_SHORT).show()
                      } else {
                        android.widget.Toast.makeText(context, "Error removing query", android.widget.Toast.LENGTH_SHORT).show()
                      }
                    }
                  },
                  modifier = Modifier
                    .size(44.dp)
                    .background(
                      color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
                      shape = CircleShape
                    )
                ) {
                  Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete Query Record",
                    tint = MaterialTheme.colorScheme.error
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun AdminVendorsListScreen(
  vendors: List<com.example.data.local.UserAccount>,
  onBack: () -> Unit,
  onVendorSelect: (com.example.data.local.UserAccount) -> Unit,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      IconButton(onClick = onBack) {
        Icon(Icons.Default.ArrowBack, contentDescription = "Go Back")
      }
      Text(
        text = "Partner Vendors",
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        modifier = Modifier.padding(start = 8.dp)
      )
    }

    if (vendors.isEmpty()) {
       Column(
         modifier = Modifier
           .fillMaxSize()
           .padding(32.dp),
         horizontalAlignment = Alignment.CenterHorizontally,
         verticalArrangement = Arrangement.Center
       ) {
          Icon(
            imageVector = Icons.Default.Business,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.outlineVariant
          )
          Spacer(modifier = Modifier.height(16.dp))
          Text(
            text = "No partner vendors onboarded yet",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
       }
    } else {
       LazyColumn(
         modifier = Modifier
           .fillMaxWidth()
           .weight(1f),
         contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
         verticalArrangement = Arrangement.spacedBy(10.dp)
       ) {
          items(vendors) { v ->
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .clickable { onVendorSelect(v) },
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
              border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
              shape = RoundedCornerShape(12.dp)
            ) {
              Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
              ) {
                Box(
                  modifier = Modifier
                    .size(40.dp)
                    .background(Color(0xFF2E7D32).copy(alpha = 0.1f), CircleShape),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Default.Business,
                    contentDescription = null,
                    tint = Color(0xFF2E7D32)
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = v.fullName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = "Category: ${v.serviceDomain.ifEmpty { "General Maintenance" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                Icon(
                  imageVector = Icons.Default.ArrowForward,
                  contentDescription = "Expand",
                  tint = MaterialTheme.colorScheme.outline,
                  modifier = Modifier.size(20.dp)
                )
              }
            }
          }
       }
    }
  }
}

@Composable
fun AdminVendorDetailsScreen(
  vendor: com.example.data.local.UserAccount,
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      IconButton(onClick = onBack) {
        Icon(Icons.Default.ArrowBack, contentDescription = "Go Back")
      }
      Text(
        text = "Vendor Details",
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        modifier = Modifier.padding(start = 8.dp)
      )
    }

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2E7D32).copy(alpha = 0.3f))
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Text(
            text = "VENDOR ONBOARDING PARAMETERS",
            style = MaterialTheme.typography.labelMedium.copy(
              fontWeight = FontWeight.ExtraBold,
              color = Color(0xFF2E7D32),
              letterSpacing = 1.2.sp
            )
          )

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

          ProfileFieldRow(label = "Vendor Name", value = vendor.fullName, icon = Icons.Default.Business)
          ProfileFieldRow(label = "Category / Service Expertise", value = vendor.serviceDomain.ifEmpty { "General Maintenance" }, icon = Icons.Default.Category)
          ProfileFieldRow(label = "Contact Number", value = vendor.contactNumber.ifEmpty { "Not Provided" }, icon = Icons.Default.Phone)
          ProfileFieldRow(label = "WhatsApp Business Link", value = vendor.whatsappNumber.ifEmpty { "Not Provided" }, icon = Icons.Default.Chat)
          ProfileFieldRow(label = "Email Address", value = vendor.email, icon = Icons.Default.Email)
        }
      }
    }
  }
}

@Composable
fun ProfileFieldRow(
  label: String,
  value: String,
  icon: ImageVector
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = MaterialTheme.colorScheme.outline,
      modifier = Modifier.size(20.dp)
    )
    Column {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.outline
      )
      Text(
        text = value,
        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface
      )
    }
  }
}
