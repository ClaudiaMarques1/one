package app.theone.android.frontend.meals

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.R
import app.theone.android.backend.meals.PhotoSize
import app.theone.android.backend.meals.isMealDbPhoto
import app.theone.android.backend.meals.photoAddress
import app.theone.android.frontend.shared.theme.MealsColors
import app.theone.android.frontend.shared.theme.WarmSecondaryText
import coil3.compose.AsyncImage

private const val MEAL_DB_SITE = "https://www.themealdb.com/"

/** The small photo at the start of a recipe row (#125). Without one, or until it loads, a plate icon keeps the rows aligned. */
@Composable
fun RecipeRowPhoto(imageUrl: String) {
    Box(
        modifier = Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).background(MealsColors.Soft),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Filled.Restaurant, contentDescription = null, tint = MealsColors.Accent, modifier = Modifier.size(22.dp))
        photoAddress(imageUrl, PhotoSize.ROW)?.let { address ->
            AsyncImage(model = address, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}

/** The wide photo at the top of a recipe, with TheMealDB's credit. Shows nothing without a photo, or when it can't be loaded. */
@Composable
fun RecipeLargePhoto(imageUrl: String, recipeName: String) {
    val address = photoAddress(imageUrl, PhotoSize.LARGE) ?: return
    val uriHandler = LocalUriHandler.current
    var failed by remember(address) { mutableStateOf(false) }
    if (failed) return
    Column {
        AsyncImage(
            model = address,
            contentDescription = stringResource(R.string.recipe_photo, recipeName),
            contentScale = ContentScale.Crop,
            onError = { failed = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(MealsColors.Soft)
        )
        if (isMealDbPhoto(imageUrl)) {
            Text(
                stringResource(R.string.recipe_photo_credit),
                fontSize = 12.sp,
                color = WarmSecondaryText,
                modifier = Modifier
                    .clickable { runCatching { uriHandler.openUri(MEAL_DB_SITE) } }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
}
