package app.theone.android.workout.cardio.frontend

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.theone.android.backend.database.settings.dao.DataStoreSettingsRepository
import app.theone.android.workout.cardio.backend.CardioViewModel
import app.theone.android.workout.cardio.backend.CourseRunViewModel

// Both live on the Workout back-stack entry ([owner]), so the Cardio tab, course detail and course in
// progress share one prefs state, and the End snackbar outlives the session screen.

@Composable
fun cardioViewModel(owner: ViewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current)): CardioViewModel = viewModel(
    viewModelStoreOwner = owner,
    factory = viewModelFactory {
        initializer { CardioViewModel(DataStoreSettingsRepository(checkNotNull(this[APPLICATION_KEY]))) }
    }
)

@Composable
fun courseRunViewModel(owner: ViewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current)): CourseRunViewModel =
    viewModel(viewModelStoreOwner = owner)
