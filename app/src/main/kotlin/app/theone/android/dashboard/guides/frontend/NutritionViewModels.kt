package app.theone.android.dashboard.guides.frontend

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.theone.android.backend.database.dashboard.dao.NutritionContentLoader
import app.theone.android.backend.database.settings.dao.DataStoreSettingsRepository
import app.theone.android.dashboard.guides.backend.NutritionViewModel

/** A [NutritionViewModel] on the device's settings and the bundled tips / guides - Home and the Guide page. */
@Composable
fun nutritionViewModel(): NutritionViewModel = viewModel(
    factory = viewModelFactory {
        initializer {
            val app = checkNotNull(this[APPLICATION_KEY])
            NutritionViewModel(DataStoreSettingsRepository(app), NutritionContentLoader.load(app))
        }
    }
)
