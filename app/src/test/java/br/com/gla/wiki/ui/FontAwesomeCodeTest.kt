package br.com.gla.wiki.ui

import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.File

class FontAwesomeCodeTest {
    @Test
    fun interfaceSourceDoesNotContainLegacyFontAwesomeEscapeCodes() {
        val source = File("src/main/java/br/com/gla/wiki/MainActivity.kt").readText()
        assertFalse(Regex("""\\F[0-9A-Fa-f]{3}""").containsMatchIn(source))
    }
}
