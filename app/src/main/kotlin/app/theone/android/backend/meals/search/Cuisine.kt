package app.theone.android.backend.meals.search

/**
 * The cuisines Search Recipe suggests recipes from (#126). [mealDbArea] is the label TheMealDB files them under,
 * which for some is the country. Korean, German and Lebanese come with the app instead: TheMealDB has none (#178).
 */
enum class Cuisine(val label: String, val mealDbArea: String = label) {
    ITALIAN("Italian"),
    JAPANESE("Japanese"),
    CHINESE("Chinese"),
    THAI("Thai"),
    INDIAN("Indian", mealDbArea = "India"),
    FRENCH("French", mealDbArea = "France"),
    SPANISH("Spanish"),
    GREEK("Greek"),
    MEXICAN("Mexican"),
    TURKISH("Turkish"),
    KOREAN("Korean"),
    GERMAN("German"),
    LEBANESE("Lebanese")
}
