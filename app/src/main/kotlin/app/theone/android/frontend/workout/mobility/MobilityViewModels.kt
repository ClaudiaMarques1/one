package app.theone.android.frontend.workout.mobility

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.SportsGymnastics
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.theone.android.backend.database.workout.dao.MobilityContentLoader
import app.theone.android.backend.database.workout.dto.MobilityCategory
import app.theone.android.backend.workout.mobility.MobilityViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

/** The Workout tab's [MobilityViewModel]; the routine page passes the Workout back-stack entry as [owner]. */
@Composable
fun mobilityViewModel(owner: ViewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current)): MobilityViewModel = viewModel(
    viewModelStoreOwner = owner,
    factory = viewModelFactory {
        initializer {
            val app = checkNotNull(this[APPLICATION_KEY])
            MobilityViewModel(
                content = flow { emit(MobilityContentLoader.load(app)) }.flowOn(Dispatchers.IO),
                savedStateHandle = createSavedStateHandle()
            )
        }
    }
)

val MobilityCategory.icon: ImageVector
    get() = when (this) {
        MobilityCategory.YOGA -> Icons.Filled.SelfImprovement
        MobilityCategory.PILATES -> Icons.Filled.SportsGymnastics
        MobilityCategory.STRETCHING -> Icons.Filled.AccessibilityNew
    }
