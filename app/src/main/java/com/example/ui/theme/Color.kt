package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

// Expressive Orchestra Palette
// Primary (Stage Blue)
val PrimaryLight = Color(0xFF1E40AF)
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFDBEAFE)
val OnPrimaryContainerLight = Color(0xFF1E3A8A)

val PrimaryDark = Color(0xFF93C5FD)
val OnPrimaryDark = Color(0xFF172554)
val PrimaryContainerDark = Color(0xFF1E3A8A)
val OnPrimaryContainerDark = Color(0xFFDBEAFE)

// Secondary (Brass Amber)
val SecondaryLight = Color(0xFFB45309)
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = Color(0xFFFEF3C7)
val OnSecondaryContainerLight = Color(0xFF78350F)

val SecondaryDark = Color(0xFFFCD34D)
val OnSecondaryDark = Color(0xFF451A03)
val SecondaryContainerDark = Color(0xFF78350F)
val OnSecondaryContainerDark = Color(0xFFFEF3C7)

// Tertiary (Concert Emerald / Positive Overtime)
val TertiaryLight = Color(0xFF047857)
val OnTertiaryLight = Color(0xFFFFFFFF)
val TertiaryContainerLight = Color(0xFFD1FAE5)
val OnTertiaryContainerLight = Color(0xFF064E3B)

val TertiaryDark = Color(0xFF6EE7B7)
val OnTertiaryDark = Color(0xFF022C22)
val TertiaryContainerDark = Color(0xFF064E3B)
val OnTertiaryContainerDark = Color(0xFFD1FAE5)

// Error / Undertime
val ErrorLight = Color(0xFFDC2626)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFFEE2E2)
val OnErrorContainerLight = Color(0xFF7F1D1D)

val ErrorDark = Color(0xFFFCA5A5)
val OnErrorDark = Color(0xFF450A0A)
val ErrorContainerDark = Color(0xFF7F1D1D)
val OnErrorContainerDark = Color(0xFFFEE2E2)

// Neutrals
val BackgroundLight = Color(0xFFF8FAFC)
val OnBackgroundLight = Color(0xFF0F172A)
val SurfaceLight = Color(0xFFFFFFFF)
val OnSurfaceLight = Color(0xFF0F172A)
val SurfaceVariantLight = Color(0xFFE2E8F0)
val OnSurfaceVariantLight = Color(0xFF475569)
val OutlineLight = Color(0xFFCBD5E1)

val BackgroundDark = Color(0xFF0B0F19)
val OnBackgroundDark = Color(0xFFF1F5F9)
val SurfaceDark = Color(0xFF111827)
val OnSurfaceDark = Color(0xFFF1F5F9)
val SurfaceVariantDark = Color(0xFF1E293B)
val OnSurfaceVariantDark = Color(0xFF94A3B8)
val OutlineDark = Color(0xFF334155)

// Status Colors for Overtime & Rest
val ColorOvertime: Color
    @Composable get() = MaterialTheme.colorScheme.tertiary
val ColorUndertime: Color
    @Composable get() = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Color(0xFFFDA4AF) else Color(0xFFBE123C)
val ColorStandard: Color
    @Composable get() = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Color(0xFFA5B4FC) else Color(0xFF4338CA)
val ColorRestDay: Color
    @Composable get() = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Color(0xFF7DD3FC) else Color(0xFF0369A1)
