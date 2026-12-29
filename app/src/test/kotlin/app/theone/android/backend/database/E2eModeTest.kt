package app.theone.android.backend.database

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class E2eModeTest {
    @Test
    fun `a debug build started with e2e=true uses the emulators`() {
        assertTrue(E2eMode.useEmulators(debuggable = true, extra = "true"))
    }

    @Test
    fun `a release build never uses the emulators, even with the extra`() {
        assertFalse(E2eMode.useEmulators(debuggable = false, extra = "true"))
        assertFalse(E2eMode.useEmulators(debuggable = false, extra = null))
    }

    @Test
    fun `a normal debug launch without the extra uses the real project`() {
        assertFalse(E2eMode.useEmulators(debuggable = true, extra = null))
    }

    @Test
    fun `any other extra value is off`() {
        listOf("", "false", "TRUE", "True", " true", "1", "yes").forEach {
            assertFalse("extra=\"$it\"", E2eMode.useEmulators(debuggable = true, extra = it))
        }
    }
}
