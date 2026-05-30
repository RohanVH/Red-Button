package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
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
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.local.ConciergeRequest
import com.example.ui.ConciergeViewModel
import com.example.ui.components.HeaderBranding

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
  val isRecording by viewModel.isRecording.collectAsState()
  val waveformData by viewModel.activeWaveformData.collectAsState()
  val spokenCommand by viewModel.lastSpokenCommand.collectAsState()

  var showProfileMenu by remember { mutableStateOf(false) }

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

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      
      // TopAppBar containing branding and active profile drop-down menu
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(64.dp)
          .background(MaterialTheme.colorScheme.surface)
          .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
          IconButton(onClick = { /* Menu drawer trigger */ }) {
            Icon(
              imageVector = Icons.Default.Menu,
              contentDescription = "Main menu drawer triggers",
              tint = MaterialTheme.colorScheme.onSurface
            )
          }
          HeaderBranding()
        }

        Box {
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(CircleShape)
              .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), CircleShape)
              .clickable { showProfileMenu = !showProfileMenu }
          ) {
            AsyncImage(
              model = ImageRequest.Builder(LocalContext.current)
                .data("https://lh3.googleusercontent.com/aida-public/AB6AXuBow8q94PzhbylhghmYlkHTd2-deIKMuDNYVnsQjzjIiKQy7Z43V50OIpJ8dIH_oC6cYKRNRH50QUXc6yKOOXq3ycw6N7JELIMnAlteTtba2P1WMD9DHtEwCQMlHnaCylvZlBps0rVBy5v_c_s1ytAHjz77ESAXmdJzPNaQUEscV3WorfcIKEKMNtSWGa0CEEnwXuum7U4Pe0toK5D8ULf_ln4udwTy2iL1hpuUPZE4mD_cUB3_SV32MObsiM9GreILrkgyr4X6rdo")
                .crossfade(true)
                .build(),
              contentDescription = "User profile picture",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize()
            )
          }

          DropdownMenu(
            expanded = showProfileMenu,
            onDismissRequest = { showProfileMenu = false },
            modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest)
          ) {
            DropdownMenuItem(
              text = { Text("Sign Out", fontWeight = FontWeight.Bold) },
              onClick = {
                showProfileMenu = false
                viewModel.handleLogout()
              },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Outlined.Logout,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary
                )
              }
            )
          }
        }
      }

      Spacer(
        modifier = Modifier
          .fillMaxWidth()
          .height(1.dp)
          .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
      )

      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f),
        contentPadding = PaddingValues(bottom = 32.dp)
      ) {
        
        // Welcome and Address Context card
        item {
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

              Text(
                text = user?.homeAddress ?: "Establishing registered primary residence...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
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
              onDelete = { viewModel.removeRequest(request.id) }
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
    }
  }
}

@Composable
fun borderStroke() = androidx.compose.foundation.BorderStroke(
  width = 1.dp,
  color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
)
