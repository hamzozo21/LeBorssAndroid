package com.leborss.app.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.leborss.app.ui.theme.LeBorss

/**
 * Focus D-pad (Android TV) : contour accent + léger zoom quand l'élément est
 * sélectionné à la télécommande. À placer AVANT le clickable dans la chaîne,
 * pour qu'il observe le focus de l'élément cliquable.
 */
fun Modifier.tvFocus(shape: Shape = RoundedCornerShape(10.dp)): Modifier = composed {
    var focused by remember { mutableStateOf(false) }
    val accent = LeBorss.colors.accent
    val base = this.onFocusChanged { focused = it.isFocused }
    if (focused) base.scale(1.05f).border(2.dp, accent, shape) else base
}
