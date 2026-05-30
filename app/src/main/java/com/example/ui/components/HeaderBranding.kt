package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HeaderBranding(
  modifier: Modifier = Modifier
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    modifier = modifier
  ) {
    // Icon Group matching the SVG specification
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .size(42.dp)
        .clip(CircleShape)
        .background(Color.White)
        .border(1.dp, Color(0xFFF2F2F2), CircleShape)
    ) {
      // Main Button with linear gradient
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(30.dp) // Proportional to SVG
          .background(
            brush = Brush.linearGradient(
              colors = listOf(
                Color(0xFFFF4D4D),
                Color(0xFFD32F2F)
              )
            ),
            shape = CircleShape
          )
      ) {
        // Inner Ring / Glow
        Box(
          modifier = Modifier
            .size(15.dp) // Proportional
            .border(2.dp, Color.White.copy(alpha = 0.8f), CircleShape)
        )
      }
    }

    // Text Group matching the SVG specification (Red in bold, Button in thin light, and small subtitle)
    Column(
      verticalArrangement = Arrangement.Center
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(1.dp)
      ) {
        Text(
          text = "Red",
          fontWeight = FontWeight.ExtraBold,
          fontSize = 20.sp,
          color = Color(0xFFD32F2F)
        )
        Text(
          text = "Button",
          fontWeight = FontWeight.Light,
          fontSize = 20.sp,
          color = Color(0xFF1A1A1A)
        )
      }
      Text(
        text = "HOME SERVICE CONCIERGE",
        fontWeight = FontWeight.SemiBold,
        fontSize = 7.sp,
        letterSpacing = 1.2.sp,
        color = Color(0xFF666666)
      )
    }
  }
}
