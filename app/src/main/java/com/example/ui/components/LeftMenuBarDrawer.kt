package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ConciergeViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
fun LeftMenuBarDrawer(
  viewModel: ConciergeViewModel,
  drawerState: DrawerState,
  scope: CoroutineScope,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit
) {
  val currentRole by viewModel.currentUserRole.collectAsState()
  val currentUser by viewModel.currentUser.collectAsState()
  var showSupportDialog by remember { mutableStateOf(false) }

  ModalNavigationDrawer(
    drawerState = drawerState,
    modifier = modifier,
    drawerContent = {
      ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        drawerShape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp),
        modifier = Modifier
          .width(320.dp)
          .fillMaxHeight()
      ) {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(vertical = 24.dp)
        ) {
          // Drawer Header Branding
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(start = 24.dp, end = 24.dp, bottom = 28.dp)
          ) {
            HeaderBranding()
          }

          HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 24.dp)
          )

          // Header Sector Label
          val isAuthenticated = currentUser != null
          Text(
            text = if (isAuthenticated) "CONCIERGE OPERATIONS" else "FAST ACCESS PORTALS",
            style = MaterialTheme.typography.labelMedium.copy(
              fontWeight = FontWeight.Bold,
              letterSpacing = 1.sp
            ),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 12.dp)
          )

          // 3 Dynamic Options + Customer Support
          val menuItems = if (isAuthenticated) {
            val supportIcon = Icons.Default.SupportAgent
            when (currentRole) {
              "Admin" -> listOf(
                Triple("Profile", "Your personal account metadata page", Icons.Default.AccountCircle),
                Triple("Telemetry Console", "Access full master dispatcher desk & telemetry", Icons.Default.Security),
                Triple("Customer Support", "Get customer assistance and support contact info", supportIcon),
                Triple("Logout", "Sign out of your session & return to login", Icons.AutoMirrored.Outlined.Logout)
              )
              "Vendor" -> listOf(
                Triple("Profile", "Your personal account metadata page", Icons.Default.AccountCircle),
                Triple("Repair Console", "Access dispatch repair feedback log & responder update", Icons.Default.Business),
                Triple("Customer Support", "Get customer assistance and support contact info", supportIcon),
                Triple("Logout", "Sign out of your session & return to login", Icons.AutoMirrored.Outlined.Logout)
              )
              else -> listOf(
                Triple("Profile", "Your personal account metadata page", Icons.Default.AccountCircle),
                Triple("Record History", "View your past submitted clips", Icons.Default.History),
                Triple("Customer Support", "Get customer assistance and support contact info", supportIcon),
                Triple("Logout", "Sign out of your session & return to login", Icons.AutoMirrored.Outlined.Logout)
              )
            }
          } else {
            listOf(
              Triple("User Login", "Access tenant dispatches & trigger safety request dispatches", Icons.Default.Person),
              Triple("Admin Login", "Access full master dispatcher desk & telemetry", Icons.Default.Security),
              Triple("Vendor Login", "Access dispatch repair feedback log & responder update", Icons.Default.Business)
            )
          }

          Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f)
              .padding(horizontal = 16.dp)
          ) {
            menuItems.forEach { (label, description, icon) ->
              val activeSub by viewModel.activeSubScreen.collectAsState()
              val isSelected = if (isAuthenticated) {
                when (label) {
                  "Profile" -> activeSub == "profile"
                  "Record History" -> activeSub == "history"
                  "Telemetry Console", "Repair Console" -> activeSub == "home"
                  else -> false
                }
              } else {
                val roleKey = label.split(" ").first() // "User", "Admin", "Vendor"
                currentRole == roleKey && currentUser != null
              }

              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(
                    if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                    else Color.Transparent
                  )
                  .clickable {
                    scope.launch {
                      drawerState.close()
                    }
                    viewModel.clearErrorStates()
                    if (isAuthenticated) {
                      when (label) {
                        "Record History" -> viewModel.setActiveSubScreen("history")
                        "Profile" -> viewModel.setActiveSubScreen("profile")
                        "Telemetry Console", "Repair Console" -> viewModel.setActiveSubScreen("home")
                        "Customer Support" -> {
                          showSupportDialog = true
                        }
                        "Logout" -> viewModel.handleLogout()
                      }
                    } else {
                      val roleKey = label.split(" ").first() // "User", "Admin", "Vendor"
                      when (roleKey) {
                        "User" -> viewModel.navigateTo("login")
                        "Admin" -> viewModel.navigateTo("admin_login")
                        "Vendor" -> viewModel.navigateTo("vendor_login")
                      }
                    }
                  }
                  .padding(horizontal = 16.dp, vertical = 12.dp)
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                  Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                      .size(40.dp)
                      .clip(RoundedCornerShape(8.dp))
                      .background(
                        if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                      )
                  ) {
                    Icon(
                      imageVector = icon,
                      contentDescription = label,
                      tint = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(24.dp)
                    )
                  }

                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = label,
                      style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                      )
                    )
                    Text(
                      text = description,
                      style = MaterialTheme.typography.bodySmall,
                      color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.8f) else MaterialTheme.colorScheme.secondary,
                      lineHeight = 14.sp
                    )
                  }
                }
              }
            }
          }

          HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
          )

          // Footer Status section showing details of current environment
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Text(
              text = "CURRENT SESSION PROFILE",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.outline
            )
            Text(
              text = if (currentUser != null) currentUser!!.fullName else "Guest Profile",
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onSurface
            )
            Text(
              text = if (currentUser != null) "Role: $currentRole" else "Role: Unauthenticated",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }
    }
  ) {
    content()
  }

  if (showSupportDialog) {
    val context = LocalContext.current
    AlertDialog(
      onDismissRequest = { showSupportDialog = false },
      confirmButton = {
        TextButton(
          onClick = { showSupportDialog = false },
          modifier = Modifier
            .padding(horizontal = 8.dp)
            .heightIn(min = 48.dp)
        ) {
          Text(
            text = "Dismiss",
            style = MaterialTheme.typography.labelLarge.copy(
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary
            )
          )
        }
      },
      icon = {
        Icon(
          imageVector = Icons.Default.SupportAgent,
          contentDescription = "Customer Support Desk Icon",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(40.dp)
        )
      },
      title = {
        Text(
          text = "Customer Support Help Desk",
          style = MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
          )
        )
      },
      text = {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
          Text(
            text = "Need assistance? Get in touch with our operations support team directly via email or call:",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )

          // Contact Number Row
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
              .padding(12.dp)
          ) {
            Text(
              text = "📞 ",
              style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text(
                text = "Contact Number",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
              )
              Text(
                text = "+91 9113594949",
                style = MaterialTheme.typography.bodyLarge.copy(
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                  textDecoration = TextDecoration.Underline
                ),
                modifier = Modifier
                  .clickable {
                    try {
                      val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:9113594949"))
                      context.startActivity(intent)
                    } catch (e: Exception) {
                      android.util.Log.e("LeftMenuBarDrawer", "Dialer intent failed", e)
                    }
                  }
              )
            }
          }

          // Email Support Row
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
              .padding(12.dp)
          ) {
            Text(
              text = "✉ ",
              style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text(
                text = "Email Support",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
              )
              Text(
                text = "sibghathkhan15@gmail.com",
                style = MaterialTheme.typography.bodyLarge.copy(
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.primary,
                  textDecoration = TextDecoration.Underline
                ),
                modifier = Modifier
                  .clickable {
                    try {
                      val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:sibghathkhan15@gmail.com"))
                      intent.putExtra(Intent.EXTRA_SUBJECT, "Red Button App Support Request")
                      context.startActivity(intent)
                    } catch (e: Exception) {
                      android.util.Log.e("LeftMenuBarDrawer", "Email intent failed", e)
                    }
                  }
              )
            }
          }
        }
      },
      containerColor = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp,
      shape = RoundedCornerShape(24.dp)
    )
  }
}
