package app.theone.android.frontend.meals.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.theone.android.R
import app.theone.android.backend.database.meals.dto.RecipeIdea
import app.theone.android.backend.meals.search.RecipeIdeaText
import app.theone.android.backend.meals.search.webSource
import app.theone.android.frontend.meals.RecipeLargePhoto
import app.theone.android.frontend.shared.theme.MealsColors
import app.theone.android.frontend.shared.theme.WarmDivider
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSecondaryText
import app.theone.android.frontend.shared.theme.WarmSurface

/**
 * A Search Recipe result (#87), full screen like the recipe editor: ingredients with TheMealDB's amounts,
 * the instructions, its source link, and "Save to my recipes" (opens the editor prefilled).
 */
@Composable
fun RecipeIdeaDialog(idea: RecipeIdea, onSave: () -> Unit, onDismiss: () -> Unit) {
    // Read here: inside the Dialog it would be the dialog window's own, which tests can't replace.
    val uriHandler = LocalUriHandler.current
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(modifier = Modifier.fillMaxSize().background(WarmSurface)) {
            Row(
                modifier = Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = WarmOnSurface)
                }
                Text(
                    "Recipe idea",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = WarmOnSurface,
                    modifier = Modifier.weight(1f)
                )
            }
            HorizontalDivider(color = WarmDivider)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RecipeLargePhoto(idea.imageUrl, idea.name)
                Text(idea.name, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = WarmOnSurface)
                RecipeIdeaText.subtitle(idea).takeIf { it.isNotEmpty() }?.let {
                    Text(it, fontSize = 14.sp, color = WarmSecondaryText)
                }
                if (idea.ingredients.isNotEmpty()) {
                    Heading("Ingredients")
                    idea.ingredients.forEach { ingredient ->
                        Row {
                            Text(
                                ingredient.measure,
                                fontSize = 15.sp,
                                color = WarmSecondaryText,
                                modifier = Modifier.width(120.dp)
                            )
                            Text(ingredient.name, fontSize = 15.sp, color = WarmOnSurface, modifier = Modifier.weight(1f))
                        }
                    }
                }
                if (idea.instructions.isNotBlank()) {
                    Heading("Instructions")
                    idea.instructions.split(Regex("""\r?\n""")).filter { it.isNotBlank() }.forEach { paragraph ->
                        Text(paragraph.trim(), fontSize = 15.sp, lineHeight = 22.sp, color = WarmOnSurface)
                    }
                }
                idea.webSource?.let { url -> SourceLink(open = { uriHandler.openUri(url) }) }
                Text(
                    "Calories and macros are estimated from the ingredients when you save.",
                    fontSize = 13.sp,
                    color = WarmSecondaryText
                )
            }
            HorizontalDivider(color = WarmDivider)
            Button(
                onClick = onSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 16.dp)
                    .height(48.dp)
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(20.dp))
                Text("  Save to my recipes", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** The source link. [open] throws when no app can open it; that shows a message instead of crashing (#156). */
@Composable
private fun SourceLink(open: () -> Unit) {
    var failed by remember { mutableStateOf(false) }
    TextButton(
        onClick = { failed = runCatching(open).isFailure },
        contentPadding = PaddingValues(0.dp)
    ) {
        Text("View original recipe", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MealsColors.Accent)
    }
    if (failed) Text(stringResource(R.string.recipe_link_failed), fontSize = 13.sp, color = WarmSecondaryText)
}

@Composable
private fun Heading(text: String) {
    Text(text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = WarmOnSurface, modifier = Modifier.padding(top = 8.dp))
}
