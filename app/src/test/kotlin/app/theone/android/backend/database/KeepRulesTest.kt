package app.theone.android.backend.database

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.lang.reflect.ParameterizedType
import java.lang.reflect.Type
import java.lang.reflect.WildcardType

/**
 * Release builds rename and strip whatever `rules.keep` doesn't list, and Firestore then can't load it. Debug builds
 * and the other tests never notice, so this checks the list itself.
 */
class KeepRulesTest {
    private val appPackage = "app.theone.android"

    private val kept = Regex("""^-keep (?:class|enum) ($appPackage\.[\w.]+) \{ \*; }""", RegexOption.MULTILINE)
        .findAll(File("src/main/keepRules/rules.keep").readText())
        .map { it.groupValues[1] }
        .toSet()

    private val sources = File("src/main/kotlin").walk().filter { it.extension == "kt" }.associateWith { it.readText() }

    /** Classes read with `toObject(X::class.java)`, by full name. */
    private val loaded: Set<String> = sources.values
        .flatMap { text -> Regex("""toObject\((\w+)::class""").findAll(text).map { it.groupValues[1] } }
        .toSet()
        .map(::fullName)
        .toSet()

    private fun fullName(simpleName: String): String {
        val text = sources.values.single { Regex("""^data class $simpleName\b""", RegexOption.MULTILINE).containsMatchIn(it) }
        return Regex("""^package (\S+)""", RegexOption.MULTILINE).find(text)!!.groupValues[1] + ".$simpleName"
    }

    private fun appClassesIn(type: Type): List<Class<*>> = when (type) {
        is Class<*> -> if (type.name.startsWith(appPackage)) listOf(type) else emptyList()
        is ParameterizedType -> type.actualTypeArguments.flatMap(::appClassesIn)
        is WildcardType -> type.upperBounds.flatMap(::appClassesIn)
        else -> emptyList()
    }

    /** [names] plus every app class stored inside them, at any depth. */
    private fun withNested(names: Set<String>): Set<String> {
        val found = linkedSetOf<String>()

        fun visit(type: Class<*>) {
            if (!found.add(type.name) || type.isEnum) return
            type.declaredFields.filterNot { it.isSynthetic }.flatMap { appClassesIn(it.genericType) }
                .filterNot { it.name.endsWith("\$Companion") }
                .forEach(::visit)
        }
        names.forEach { visit(Class.forName(it)) }
        return found
    }

    @Test
    fun `every saved model and what it contains is kept in release builds`() {
        assertTrue("No models found - has the way repositories read changed?", loaded.size > 10)
        // Starting from the kept names too covers models that are only written, and fails on a name that moved.
        assertEquals(emptySet<String>(), withNested(loaded + kept) - kept)
    }
}
