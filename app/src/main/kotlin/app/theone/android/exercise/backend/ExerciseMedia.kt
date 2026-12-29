package app.theone.android.exercise.backend

import app.theone.android.backend.database.exercise.dto.Exercise

// A workout exercise keeps only its catalog name, so its demo GIF is looked up by name (#86).

/** Catalog GIF urls keyed by exercise name, ignoring case and surrounding spaces. */
fun List<Exercise>.gifUrlsByName(): Map<String, String> =
    filter { it.gifUrl.isNotBlank() }.associate { nameKey(it.name) to it.gifUrl }

/** The demo GIF for [name], or null when the exercise isn't in the catalog. */
fun Map<String, String>.gifUrlFor(name: String): String? = this[nameKey(name)]

private fun nameKey(name: String): String = name.trim().lowercase()
