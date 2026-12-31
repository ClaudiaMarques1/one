package app.theone.android.backend.auth

/**
 * What a new password needs (#181). Keep it the same as the password policy in the Firebase Console. Passwords people already
 * have still sign in.
 */
const val MIN_PASSWORD_LENGTH = 8

/** The characters Firebase counts as special; others, such as + and =, don't count. */
private const val SPECIAL_CHARACTERS = "^$*.[]{}()?\"!@#%&/\\,><':;|_~`-"

/** What [password] still needs, such as "an uppercase letter"; empty when it can be used. */
fun missingInPassword(password: String): List<String> = listOfNotNull(
    "at least $MIN_PASSWORD_LENGTH characters".takeIf { password.length < MIN_PASSWORD_LENGTH },
    "an uppercase letter".takeIf { password.none { it in 'A'..'Z' } },
    "a lowercase letter".takeIf { password.none { it in 'a'..'z' } },
    "a number".takeIf { password.none { it in '0'..'9' } },
    "a special character such as ! or ?".takeIf { password.none { it in SPECIAL_CHARACTERS } }
)

/** Everything [password] still needs in one sentence about [name], or null when it can be used. */
fun passwordRulesProblem(password: String, name: String = "The password"): String? {
    val missing = missingInPassword(password)
    return when (missing.size) {
        0 -> null
        1 -> "$name needs ${missing.single()}."
        else -> "$name needs ${missing.dropLast(1).joinToString(", ")} and ${missing.last()}."
    }
}
