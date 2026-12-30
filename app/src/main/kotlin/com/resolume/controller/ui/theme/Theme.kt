/*
 * Copyright 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.resolume.controller.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

import androidx.compose.ui.graphics.Color
import com.resolume.controller.data.model.AccentTheme

private fun buildDarkColorScheme(accent: AccentTheme) = darkColorScheme(
    primary = Color(accent.primaryHex),
    onPrimary = Color(accent.onPrimaryHex),
    primaryContainer = Color(accent.primaryHex).copy(alpha = 0.22f),
    onPrimaryContainer = Color(accent.primaryHex),
    secondary = Color(0xFF4CC9F0),
    onSecondary = Color(0xFF003546),
    tertiary = Color(0xFFFFAB2E),
    onTertiary = Color(0xFF442B00),
    background = Color(0xFF0B0D11),
    onBackground = Color(0xFFE6EBF2),
    surface = Color(0xFF13161D),
    onSurface = Color(0xFFE6EBF2),
    surfaceVariant = Color(0xFF1B202B),
    onSurfaceVariant = Color(0xFF98A2B3),
    outline = Color(0xFF2B3240),
    error = Color(0xFFFF5252),
    onError = Color(0xFFFFFFFF)
)

private val LightColorScheme = lightColorScheme(
    primary = primaryLight,
    primaryContainer = primaryContainerLight,
    secondary = secondaryLight,
    tertiary = tertiaryLight
)

@Composable
fun ResolumeControllerTheme(
    accentTheme: AccentTheme = AccentTheme.EMERALD,
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> buildDarkColorScheme(accentTheme)
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

