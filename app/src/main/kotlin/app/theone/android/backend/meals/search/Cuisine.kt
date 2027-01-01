package app.theone.android.backend.meals.search

/**
 * The cuisines Search Recipe suggests recipes from (#126). [mealDbArea] is the label TheMealDB files them under,
 * which for some is the country. Korean, German and Lebanese come with the app instead: TheMealDB has none (#178).
 * Listed alphabetically: the row shows them in this order and starts on the first.
 */
enum class Cuisine(val label: String, val mealDbArea: String = label) {
    CHINESE("Chinese"),
    FRENCH("French", mealDbArea = "France"),
    GERMAN("German"),
    GREEK("Greek"),
    INDIAN("Indian", mealDbArea = "India"),
    ITALIAN("Italian"),
    JAPANESE("Japanese"),
    KOREAN("Korean"),
    LEBANESE("Lebanese"),
    MEXICAN("Mexican"),
    SPANISH("Spanish"),
    THAI("Thai"),
    TURKISH("Turkish")
}
