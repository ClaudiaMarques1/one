package app.theone.android.backend.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PasswordRulesTest {
    @Test
    fun `8 characters with every kind is enough`() {
        assertNull(passwordRulesProblem("Abc-1234"))
        assertEquals("The password needs at least 8 characters.", passwordRulesProblem("Abc-123"))
    }

    @Test
    fun `each missing kind is named`() {
        assertEquals("The password needs an uppercase letter.", passwordRulesProblem("abc-1234"))
        assertEquals("The password needs a lowercase letter.", passwordRulesProblem("ABC-1234"))
        assertEquals("The password needs a number.", passwordRulesProblem("Abc-defg"))
        assertEquals("The password needs a special character such as ! or ?.", passwordRulesProblem("Abc12345"))
    }

    @Test
    fun `several are named together`() {
        assertEquals(
            "The new password needs at least 8 characters, an uppercase letter and a number.",
            passwordRulesProblem("abc-", "The new password")
        )
        assertEquals(5, missingInPassword("").size)
    }

    @Test
    fun `only the characters Firebase counts are special`() {
        "^$*.[]{}()?\"!@#%&/\\,><':;|_~`-".forEach { assertNull("$it", passwordRulesProblem("Abcd123$it")) }
        "+= \u00e9".forEach { assertEquals("$it", 1, missingInPassword("Abcd123$it").size) }
    }
}
