package app.theone.android.backend.meals

private const val MEAL_DB_PHOTOS = "https://www.themealdb.com/images/"

/** TheMealDB's ready-made sizes, added to the end of a photo's address: about 9 KB and 60 KB. */
enum class PhotoSize(val path: String) { ROW("/small"), LARGE("/large") }

/** Whether the photo is TheMealDB's, which asks to be credited. */
fun isMealDbPhoto(imageUrl: String): Boolean = imageUrl.startsWith(MEAL_DB_PHOTOS)

/** Where to load a recipe's photo from (#125); null when it has none. Only `https`: the address comes from outside the app. */
fun photoAddress(imageUrl: String, size: PhotoSize): String? = when {
    isMealDbPhoto(imageUrl) -> imageUrl + size.path
    imageUrl.startsWith("https://") -> imageUrl
    else -> null
}
