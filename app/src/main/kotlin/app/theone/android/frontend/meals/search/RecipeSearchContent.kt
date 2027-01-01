package app.theone.android.frontend.meals.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.database.meals.dto.RecipeIdea
import app.theone.android.backend.meals.search.Cuisine
import app.theone.android.backend.meals.search.RecipeIdeaText
import app.theone.android.backend.meals.search.RecipeSearchState
import app.theone.android.backend.meals.search.RecipeSuggestionsState
import app.theone.android.frontend.meals.MealsSearchField
import app.theone.android.frontend.meals.RecipeRowPhoto
import app.theone.android.frontend.shared.theme.CardSurface
import app.theone.android.frontend.shared.theme.MealsColors
import app.theone.android.frontend.shared.theme.WarmCardBorder
import app.theone.android.frontend.shared.theme.WarmDivider
import app.theone.android.frontend.shared.theme.WarmMutedIcon
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSecondaryText

/**
 * Meals -> Recipes -> Search Recipe (#87): look recipes up on TheMealDB, and in the app's own (#178), for ideas. Not in a handoff - it
 * reuses the Recipes tab's search pill and list rows. A search runs on the keyboard's Search key; until then
 * it suggests recipes by cuisine (#126).
 */
@Composable
fun RecipeSearchContent(
    state: RecipeSearchState,
    error: String?,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onOpenIdea: (RecipeIdea) -> Unit,
    suggestions: RecipeSuggestionsState,
    suggestionsError: String?,
    onShowSuggestions: () -> Unit,
    onSelectCuisine: (Cuisine) -> Unit,
    onOpenSuggestion: (RecipeIdea) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    if (state.searchedFor == null) LaunchedEffect(Unit) { onShowSuggestions() }
    Column(modifier = modifier) {
        MealsSearchField(
            query = state.query,
            onQueryChange = onQueryChange,
            placeholder = "Search recipes, e.g. chicken",
            onSearch = {
                focusManager.clearFocus()
                onSearch()
            }
        )
        Text(
            "Recipes from TheMealDB and the app",
            fontSize = 12.sp,
            color = WarmSecondaryText,
            modifier = Modifier.padding(start = 32.dp, top = 4.dp, end = 32.dp)
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 16.dp)
        ) {
            when {
                state.loading -> item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MealsColors.Accent)
                    }
                }
                error != null -> item {
                    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 16.dp)) {
                        Text(error, fontSize = 14.sp, color = WarmOnSurface)
                        TextButton(onClick = onSearch, contentPadding = PaddingValues(0.dp)) {
                            Text("Try again", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MealsColors.Accent)
                        }
                    }
                }
                state.searchedFor == null -> item {
                    Note("Look up a dish or an ingredient for ideas, then save the ones you like to Owned.")
                    RecipeSuggestions(suggestions, suggestionsError, onSelectCuisine, onOpenSuggestion)
                }
                state.results.isEmpty() -> item { Note("No recipes found for \"${state.searchedFor}\".") }
                else -> item {
                    IdeaCard {
                        state.results.forEachIndexed { index, idea ->
                            if (index > 0) HorizontalDivider(color = WarmDivider)
                            IdeaRow(idea) { onOpenIdea(idea) }
                        }
                    }
                }
            }
        }
    }
}

/** The white card the recipes are listed in. */
@Composable
internal fun IdeaCard(content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CardSurface)
            .border(1.dp, WarmCardBorder, shape),
        content = content
    )
}

/** One recipe; [opening] shows it is being fetched. */
@Composable
internal fun IdeaRow(idea: RecipeIdea, subtitle: String = RecipeIdeaText.subtitle(idea), opening: Boolean = false, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "Open recipe", onClick = onClick)
            .padding(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        RecipeRowPhoto(idea.imageUrl)
        Column(modifier = Modifier.weight(1f)) {
            Text(idea.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = WarmOnSurface)
            if (subtitle.isNotEmpty()) {
                Text(subtitle, fontSize = 12.sp, color = WarmSecondaryText, modifier = Modifier.padding(top = 2.dp))
            }
        }
        if (opening) {
            CircularProgressIndicator(color = MealsColors.Accent, strokeWidth = 2.dp, modifier = Modifier.size(24.dp).padding(2.dp))
        } else {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = WarmMutedIcon,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
internal fun Note(text: String) {
    Text(text, fontSize = 14.sp, color = WarmSecondaryText, modifier = Modifier.padding(horizontal = 8.dp, vertical = 16.dp))
}
