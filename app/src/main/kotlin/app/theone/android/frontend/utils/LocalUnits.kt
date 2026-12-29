package app.theone.android.frontend.utils

import androidx.compose.runtime.staticCompositionLocalOf
import app.theone.android.backend.database.settings.dto.Units

/** The units of measure for every screen (#83). MainActivity provides them from Settings; the default is metric. */
val LocalUnits = staticCompositionLocalOf { Units() }
