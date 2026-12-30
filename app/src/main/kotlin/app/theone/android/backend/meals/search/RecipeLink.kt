package app.theone.android.backend.meals.search

import app.theone.android.backend.database.meals.dto.RecipeIdea

private val WEB_ADDRESS = Regex("""https?://[^\s/]+\S*""", RegexOption.IGNORE_CASE)

/**
 * The recipe's source when it's a normal web address, else null (#156). It comes from TheMealDB, so any other kind, such as
 * `intent:` or `tel:`, could open another app.
 */
val RecipeIdea.webSource: String?
    get() = sourceUrl.trim().takeIf(WEB_ADDRESS::matches)
