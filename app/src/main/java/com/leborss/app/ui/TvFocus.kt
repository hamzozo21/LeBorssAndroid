package com.leborss.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.leborss.app.ui.theme.LeBorss

/**
 * Focus D-pad (Android TV) avec effet 3D : au focus la carte se soulève (zoom +
 * léger basculement en perspective) avec une ombre portée + contour accent.
 * À placer AVANT le clickable dans la chaîne.
 */
fun Modifier.tvFocus(shape: Shape = RoundedCornerShape(12.dp)): Modifier = composed {
    var focused by remember { mutableStateOf(false) }
    val accent = LeBorss.colors.accent
    val scale by animateFloatAsState(if (focused) 1.09f else 1f, label = "tvFocusScale")
    val tilt by animateFloatAsState(if (focused) 6f else 0f, label = "tvFocusTilt")
    val elev by animateFloatAsState(if (focused) 26f else 0f, label = "tvFocusElev")
    this
        .onFocusChanged { focused = it.isFocused }
        .graphicsLayer {
            scaleX = scale; scaleY = scale
            rotationX = tilt           // bascule haut = relief 3D
            shadowElevation = elev
            this.shape = shape
            clip = false
        }
        .then(if (focused) Modifier.border(2.dp, accent, shape) else Modifier)
}

/**
 * Relief 3D permanent, lisible sur fond sombre : légère ombre portée + bord
 * biseauté (haut éclairé, bas assombri) qui donne du volume à la carte.
 */
fun Modifier.card3d(shape: Shape = RoundedCornerShape(12.dp)): Modifier =
    this
        .shadow(elevation = 12.dp, shape = shape, clip = false)
        .border(
            width = 1.5.dp,
            brush = Brush.verticalGradient(
                0f to Color.White.copy(alpha = 0.50f),   // arête du haut éclairée
                0.5f to Color.White.copy(alpha = 0.06f),
                1f to Color.Black.copy(alpha = 0.50f),    // arête du bas assombrie
            ),
            shape = shape,
        )
