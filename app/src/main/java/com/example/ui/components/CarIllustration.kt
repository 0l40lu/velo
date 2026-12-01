package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.LocalVeloTrustColors

@Composable
fun CarIllustration(
  photoRef: String,
  category: String,
  contentDescription: String,
  modifier: Modifier = Modifier,
) {
  val isLocalOrRemoteUri = photoRef.startsWith("file://") ||
    photoRef.startsWith("content://") ||
    photoRef.startsWith("http")

  if (isLocalOrRemoteUri) {
    AsyncImage(
      model = photoRef,
      contentDescription = contentDescription,
      contentScale = ContentScale.Crop,
      modifier = modifier,
    )
    return
  }

  val trust = LocalVeloTrustColors.current
  val isDark = trust.isDark
  val bgTop = if (isDark) Color(0xFF1D2028) else Color(0xFFE9ECF2)
  val bgBottom = if (isDark) Color(0xFF0D0F13) else Color(0xFFD5DAE3)
  val bodyColor = when {
    photoRef.contains("taycan") -> if (isDark) Color(0xFFF3F4F6) else Color(0xFF1E222B)
    photoRef.contains("m4") -> if (isDark) Color(0xFF343A46) else Color(0xFF171A21)
    photoRef.contains("model_y") -> if (isDark) Color(0xFFD5DAE2) else Color(0xFF282D37)
    photoRef.contains("range_rover") -> if (isDark) Color(0xFF474E5D) else Color(0xFF1A1D24)
    photoRef.contains("corvette") -> if (isDark) Color(0xFFE11D48) else Color(0xFFBE123C)
    else -> if (isDark) Color(0xFF6B7280) else Color(0xFF2B303A)
  }
  val accentGlow = when {
    photoRef.contains("_2") -> trust.verified.copy(alpha = 0.22f)
    photoRef.contains("corvette") -> Color(0xFFF43F5E).copy(alpha = 0.20f)
    else -> Color.White.copy(alpha = if (isDark) 0.08f else 0.35f)
  }
  val rimColor = if (isDark) Color(0xFF9AA0AB) else Color(0xFF4B5563)
  val glassColor = if (isDark) Color(0xFF0A0B0D).copy(alpha = 0.78f) else Color(0xFF111827).copy(alpha = 0.70f)

  Box(
    modifier = modifier.background(Brush.verticalGradient(listOf(bgTop, bgBottom))),
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height

      // Studio radial floor glow
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(accentGlow, Color.Transparent),
          center = Offset(w * 0.52f, h * 0.56f),
          radius = w * 0.52f,
        ),
        center = Offset(w * 0.52f, h * 0.56f),
        radius = w * 0.52f,
      )

      // Subtle horizon studio line
      drawLine(
        color = (if (isDark) Color.White else Color.Black).copy(alpha = 0.08f),
        start = Offset(w * 0.08f, h * 0.78f),
        end = Offset(w * 0.92f, h * 0.78f),
        strokeWidth = 2f,
      )

      // Ground shadow
      drawOval(
        color = Color.Black.copy(alpha = if (isDark) 0.55f else 0.22f),
        topLeft = Offset(w * 0.14f, h * 0.73f),
        size = Size(w * 0.72f, h * 0.10f),
      )

      val isSuv = category.equals("SUV", ignoreCase = true) || category.equals("Luxury", ignoreCase = true)
      val roofPeakY = if (isSuv) h * 0.31f else h * 0.35f
      val beltY = if (isSuv) h * 0.48f else h * 0.50f
      val floorY = h * 0.71f

      // Car silhouette path
      val bodyPath = Path().apply {
        moveTo(w * 0.14f, floorY - h * 0.04f)
        lineTo(w * 0.14f, beltY + h * 0.03f)
        quadraticTo(w * 0.18f, beltY - h * 0.02f, w * 0.32f, beltY - h * 0.03f)
        quadraticTo(w * 0.41f, roofPeakY, w * 0.56f, roofPeakY)
        if (isSuv) {
          lineTo(w * 0.74f, roofPeakY + h * 0.03f)
          lineTo(w * 0.83f, beltY)
        } else {
          quadraticTo(w * 0.69f, roofPeakY + h * 0.02f, w * 0.79f, beltY)
        }
        quadraticTo(w * 0.87f, beltY + h * 0.03f, w * 0.86f, floorY - h * 0.04f)
        lineTo(w * 0.14f, floorY - h * 0.04f)
        close()
      }
      drawPath(path = bodyPath, color = bodyColor)
      drawPath(
        path = bodyPath,
        color = Color.White.copy(alpha = if (isDark) 0.20f else 0.35f),
        style = Stroke(width = 2.5f),
      )

      // Cabin window band
      val windowPath = Path().apply {
        moveTo(w * 0.35f, beltY - h * 0.01f)
        quadraticTo(w * 0.43f, roofPeakY + h * 0.04f, w * 0.56f, roofPeakY + h * 0.04f)
        lineTo(if (isSuv) w * 0.72f else w * 0.68f, roofPeakY + h * 0.055f)
        lineTo(w * 0.74f, beltY - h * 0.01f)
        close()
      }
      drawPath(path = windowPath, color = glassColor)

      // Headlight & taillight LED signature
      drawRoundRect(
        color = Color(0xFFF8FAFC),
        topLeft = Offset(w * 0.155f, beltY + h * 0.045f),
        size = Size(w * 0.055f, h * 0.022f),
        cornerRadius = CornerRadius(6f, 6f),
      )
      drawRoundRect(
        color = Color(0xFFF43F5E),
        topLeft = Offset(w * 0.805f, beltY + h * 0.042f),
        size = Size(w * 0.045f, h * 0.022f),
        cornerRadius = CornerRadius(6f, 6f),
      )

      // Wheels
      val wheelR = h * 0.115f
      val leftWheelX = w * 0.29f
      val rightWheelX = w * 0.71f
      val wheelY = floorY - wheelR * 0.28f

      listOf(leftWheelX, rightWheelX).forEach { wx ->
        drawCircle(color = Color(0xFF0A0B0D), radius = wheelR, center = Offset(wx, wheelY))
        drawCircle(color = rimColor, radius = wheelR * 0.64f, center = Offset(wx, wheelY), style = Stroke(width = 4f))
        drawCircle(color = rimColor.copy(alpha = 0.7f), radius = wheelR * 0.24f, center = Offset(wx, wheelY))
      }
    }

    if (photoRef.contains("_2")) {
      Text(
        text = "INTERIOR & LOCKBOX",
        style = MaterialTheme.typography.labelSmall,
        color = Color.White.copy(alpha = 0.75f),
        modifier = Modifier
          .align(Alignment.BottomStart)
          .padding(12.dp)
          .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
          .padding(horizontal = 8.dp, vertical = 4.dp),
      )
    }
  }
}
