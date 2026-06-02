package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ui.ConciergeViewModel

@Composable
fun SplashScreen(
  viewModel: ConciergeViewModel,
  modifier: Modifier = Modifier
) {
  // Pulse animation for the central button rings
  val infiniteTransition = rememberInfiniteTransition(label = "pulse_rings")
  
  val pulseScale by infiniteTransition.animateFloat(
    initialValue = 0.95f,
    targetValue = 1.25f,
    animationSpec = infiniteRepeatable(
      animation = tween(2000, easing = EaseOutQuad),
      repeatMode = RepeatMode.Restart
    ),
    label = "pulse_scale"
  )
  
  val pulseAlpha by infiniteTransition.animateFloat(
    initialValue = 0.4f,
    targetValue = 0f,
    animationSpec = infiniteRepeatable(
      animation = tween(2000, easing = EaseOutQuad),
      repeatMode = RepeatMode.Restart
    ),
    label = "pulse_alpha"
  )

  // Floating dots animation
  val dot1Offset by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = -10f,
    animationSpec = infiniteRepeatable(
      animation = tween(600, easing = EaseInOutSine),
      repeatMode = RepeatMode.Reverse
    ),
    label = "dot1"
  )

  // Entrance animations for typography
  var animateEntrance by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) {
    animateEntrance = true
  }
  
  val textAlpha by animateFloatAsState(
    targetValue = if (animateEntrance) 1f else 0f,
    animationSpec = tween(1200, delayMillis = 300, easing = EaseOutCubic),
    label = "text_alpha"
  )
  val textTranslationY by animateDpAsState(
    targetValue = if (animateEntrance) 0.dp else 24.dp,
    animationSpec = tween(1200, delayMillis = 300, easing = EaseOutCubic),
    label = "text_transform"
  )

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.surface)
  ) {
    // Subtle High-End Residential Texture Background (Coil with local fallback colors)
    AsyncImage(
      model = ImageRequest.Builder(LocalContext.current)
        .data("https://lh3.googleusercontent.com/aida-public/AB6AXuAA5sIv_cqkKOkR7dEBjgjLUBLiBnoflWLoA_A9LlFYzaI89jXRDhzKs5oOEali1czhIIyfM2tV7zf5AkNUWVN8GRK38hVj3LV7WYvxcivpzMTCh9aiJK7qt-3XskG4x0hWf9ECg00m9GXx9a95iMTu7NmOs6op_PvKaZHMUNQKN1L3Z5q_piWb1h2YDaBE3V4iUuzOEEDonZGnPdmJ0OVP8ngC5Utjw3VOuFZgg53QkshFK23BmsgFMvZ-s1BO4ruNfHHuPFgfTLE")
        .crossfade(true)
        .build(),
      contentDescription = null,
      contentScale = ContentScale.Crop,
      modifier = Modifier
        .fillMaxSize()
        .alpha(0.08f) // Subtle overlay texture
    )

    // Ambient radial gradients for depth
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          brush = Brush.radialGradient(
            colors = listOf(
              MaterialTheme.colorScheme.primary.copy(alpha = 0.04f),
              Color.Transparent
            ),
            radius = 1200f
          )
        )
    )

    // Central Identity Cluster
    Column(
      modifier = Modifier
        .align(Alignment.Center)
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
        .padding(horizontal = 40.dp)
        .offset(y = textTranslationY)
        .alpha(textAlpha),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      
      // Tactile Red Button with animated outer pulse rings
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(140.dp)
      ) {
        
        // Pulse Ring
        Box(
          modifier = Modifier
            .size(110.dp)
            .scale(pulseScale)
            .alpha(pulseAlpha)
            .background(MaterialTheme.colorScheme.primaryContainer, shape = CircleShape)
        )
        
        // Inner Physical Button with tactile styling and gradient
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .size(96.dp)
            .clip(CircleShape)
            .background(
              brush = Brush.verticalGradient(
                colors = listOf(
                  Color(0xFFE53935),
                  Color(0xFFD32F2F)
                )
              )
            )
        ) {
          Icon(
            imageVector = Icons.Default.RadioButtonChecked,
            contentDescription = "Signature Red Button Logo",
            tint = Color.White,
            modifier = Modifier.size(44.dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(28.dp))

      // Main Brand Title
      Text(
        text = "Red Button",
        style = MaterialTheme.typography.displayLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.align(Alignment.CenterHorizontally)
      )

      Spacer(modifier = Modifier.height(4.dp))

      // Sub-brand Concept
      Text(
        text = "HOME SERVICE APP",
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.secondary,
        letterSpacing = 1.5.sp,
        modifier = Modifier.align(Alignment.CenterHorizontally)
      )

      Spacer(modifier = Modifier.height(16.dp))

      // Tagline
      Text(
        text = "Premium concierge help, a single deliberate tap away.",
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        lineHeight = 24.sp,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        modifier = Modifier.width(280.dp)
      )
    }

    // Bottom Bouncing Loading Dots Footer
    Column(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
        .padding(bottom = 60.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.height(20.dp)
      ) {
        // Dot 1
        Box(
          modifier = Modifier
            .size(6.dp)
            .offset(y = dot1Offset.dp)
            .background(MaterialTheme.colorScheme.primary, shape = CircleShape)
        )
        // Dot 2
        Box(
          modifier = Modifier
            .size(6.dp)
            .offset(y = dot1Offset.dp) // Offset by same phase with different tween or delay if preferred, but uniform bounce is sleek
            .background(MaterialTheme.colorScheme.primary, shape = CircleShape)
        )
        // Dot 3
        Box(
          modifier = Modifier
            .size(6.dp)
            .offset(y = dot1Offset.dp)
            .background(MaterialTheme.colorScheme.primary, shape = CircleShape)
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      Text(
        text = "INITIALIZING TRUSTED ACCESS",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.outline,
        letterSpacing = 2.sp
      )
    }
  }
}
