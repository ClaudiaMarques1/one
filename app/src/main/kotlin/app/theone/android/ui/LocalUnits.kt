package app.theone.android.ui

import androidx.compose.runtime.staticCompositionLocalOf
import app.theone.android.settings.backend.Units

/** The units of measure for every screen (#83). MainActivity provides them from Settings; the default is metric. */
val LocalUnits = staticCompositionLocalOf { Units() }
