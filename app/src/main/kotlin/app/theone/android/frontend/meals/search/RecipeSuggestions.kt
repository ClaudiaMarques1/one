package app.theone.android.frontend.meals.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.R
import app.theone.android.backend.database.meals.dto.RecipeIdea
import app.theone.android.backend.meals.search.Cuisine
import app.theone.android.backend.meals.search.RecipeSuggestionsState
import app.theone.android.frontend.shared.theme.MealsColors
import app.theone.android.frontend.shared.theme.WarmButtonOutline
import app.theone.android.frontend.shared.theme.WarmDivider
import app.theone.android.frontend.shared.theme.WarmOnSurface

/** How many recipes show at first, and how many "Show more" adds: some cuisines have about 50, each with a photo. */
private const val PAGE = 10

/** Below the search box until something is searched (#126): a row of cuisines and recipes from the chosen one. */
@Composable
internal fun RecipeSuggestions(
    state: RecipeSuggestionsState,
    error: String?,
    onSelectCuisine: (Cuisine) -> Unit,
    onOpen: (RecipeIdea) -> Unit
) {
    var shown by rememberSaveable(state.cuisine) { mutableIntStateOf(PAGE) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(R.string.recipe_suggestions),
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = WarmOnSurface,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        CuisineRow(selected = state.cuisine, onSelect = onSelectCuisine)
        error?.let { Text(it, fontSize = 14.sp, color = WarmOnSurface, modifier = Modifier.padding(horizontal = 8.dp)) }
        when {
            state.loading -> Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MealsColors.Accent)
            }
            state.recipes.isNotEmpty() -> {
                IdeaCard {
                    state.recipes.take(shown).forEachIndexed { index, idea ->
                        if (index > 0) HorizontalDivider(color = WarmDivider)
                        // The chosen cuisine already says where it is from.
                        IdeaRow(idea, subtitle = "", opening = idea.id == state.openingId) { onOpen(idea) }
                    }
                }
                if (state.recipes.size > shown) GreenTextButton(stringResource(R.string.recipe_suggestions_more)) { shown += PAGE }
            }
            error != null -> GreenTextButton(stringResource(R.string.recipe_suggestions_retry)) { onSelectCuisine(state.cuisine) }
            else -> Note(stringResource(R.string.recipe_suggestions_none, state.cuisine.label))
        }
    }
}

@Composable
private fun CuisineRow(selected: Cuisine, onSelect: (Cuisine) -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Cuisine.entries.forEach { cuisine ->
            val isSelected = cuisine == selected
            Box(
                modifier = Modifier
                    .height(40.dp)
                    .clip(shape)
                    .background(if (isSelected) MealsColors.Container else Color.Transparent)
                    .border(1.dp, if (isSelected) MealsColors.Container else WarmButtonOutline, shape)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(cuisine) })
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    cuisine.label,
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isSelected) MealsColors.Deep else WarmOnSurface
                )
            }
        }
    }
}

@Composable
private fun GreenTextButton(text: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, contentPadding = PaddingValues(horizontal = 8.dp)) {
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MealsColors.Accent)
    }
}
