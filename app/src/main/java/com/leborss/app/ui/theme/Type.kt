package com.leborss.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Police : Inter (UI) + Roboto (chiffres). En attendant d'ajouter les .ttf libres
// dans res/font/, on part sur la police système (SansSerif) pour que ça compile.
// Pour activer Inter : déposer inter_regular/medium/semibold/bold.ttf dans
// res/font/ puis remplacer `Inter` ci-dessous par un FontFamily(Font(...)).
val Inter: FontFamily = FontFamily.SansSerif

// Échelle : label 12 / body 14 / base 16 / title 20 / headline 28 / hero 40
val LeBorssType = Typography(
    labelMedium   = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium,   fontSize = 12.sp, lineHeight = 16.sp),
    bodyMedium    = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal,   fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge     = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal,   fontSize = 16.sp, lineHeight = 24.sp),
    titleLarge    = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp),
    headlineSmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Bold,     fontSize = 28.sp, lineHeight = 34.sp),
    displaySmall  = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Bold,     fontSize = 40.sp, lineHeight = 46.sp),
)
