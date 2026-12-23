package com.leborss.app.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.leborss.app.ui.theme.LeBorss

/**
 * Effet « shimmer » : un reflet clair qui balaie la zone, pour les blocs de
 * chargement (skeletons). À appliquer sur un fond déjà posé.
 */
fun Modifier.shimmer(): Modifier = composed {
    val t = rememberInfiniteTransition(label = "shimmer")
    val x by t.animateFloat(
        initialValue = -2f, targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Restart), label = "shimmerX",
    )
    val c = LeBorss.colors.surface2
    val hi = Color.White.copy(alpha = 0.07f)
    this.background(
        Brush.linearGradient(
            colors = listOf(c, hi, c),
            start = Offset(x * 400f, 0f),
            end = Offset(x * 400f + 400f, 400f),
        )
    )
}

/** Bloc skeleton arrondi animé. */
@Composable
fun SkeletonBox(modifier: Modifier = Modifier, corner: Int = 12) {
    Box(modifier.clip(RoundedCornerShape(corner.dp)).shimmer())
}

/** Skeleton d'affiche (ratio 2:3). */
@Composable
fun PosterSkeleton(modifier: Modifier = Modifier) {
    Box(modifier.clip(RoundedCornerShape(12.dp)).shimmer().fillMaxSize())
}

/** État vide soigné : pastille d'accent + icône + titre + sous-titre. */
@Composable
fun EmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier.fillMaxSize(),
) {
    androidx.compose.foundation.layout.Box(modifier, contentAlignment = androidx.compose.ui.Alignment.Center) {
        androidx.compose.foundation.layout.Column(
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.size(88.dp)
                    .background(LeBorss.colors.accent.copy(alpha = 0.12f), androidx.compose.foundation.shape.CircleShape),
                contentAlignment = androidx.compose.ui.Alignment.Center,
            ) {
                androidx.compose.material3.Icon(icon, null, tint = LeBorss.colors.accent, modifier = Modifier.size(44.dp))
            }
            androidx.compose.foundation.layout.Spacer(Modifier.size(16.dp))
            androidx.compose.material3.Text(title, color = LeBorss.colors.text,
                style = androidx.compose.material3.MaterialTheme.typography.titleLarge)
            if (subtitle != null) {
                androidx.compose.foundation.layout.Spacer(Modifier.size(6.dp))
                androidx.compose.material3.Text(subtitle, color = LeBorss.colors.textMuted,
                    style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }
}

/**
 * Clic « premium » : léger enfoncement (scale) + retour haptique discret.
 * Remplace .clickable { } sur les cartes et boutons.
 */
fun Modifier.clickableScale(haptic: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.955f else 1f, label = "pressScale")
    val hf = LocalHapticFeedback.current
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = interaction, indication = LocalIndication.current) {
            if (haptic) hf.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
}
