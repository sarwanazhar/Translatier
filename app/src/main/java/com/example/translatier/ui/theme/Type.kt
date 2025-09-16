package com.example.translatier.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Replace with your actual font if you have it, otherwise default
val Inter = FontFamily.Default // Placeholder, ideally load the 'Inter' font

val AppTypography = Typography(
    // Define your text styles here based on the HTML
    // Example for H1 based on "text-xl font-semibold"
    headlineSmall = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp, // text-xl is typically 1.25rem = 20sp
        color = TextPrimary
    ),
    titleLarge = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp, // text-lg
        color = TextPrimary
    ),
    bodyLarge = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp, // text-lg for textarea
        color = Gray800
    ),
    labelSmall = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp // text-xs
    )
    // ... add other styles as needed
)