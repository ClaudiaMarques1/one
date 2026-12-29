package app.theone.android.diary.cycle.frontend

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.theone.android.backend.database.settings.dao.DataStoreSettingsRepository
import app.theone.android.diary.cycle.backend.CycleViewModel

/** A [CycleViewModel] on the device's settings - used by Settings > Diary, the journal composer and the Calendar. */
@Composable
fun cycleViewModel(): CycleViewModel = viewModel(
    factory = viewModelFactory {
        initializer { CycleViewModel(DataStoreSettingsRepository(checkNotNull(this[APPLICATION_KEY]))) }
    }
)
