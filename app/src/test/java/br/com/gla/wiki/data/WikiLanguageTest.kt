package br.com.gla.wiki.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WikiLanguageTest {
    @Test
    fun detectsTheWikiPaneForTheSelectedLanguage() {
        val html = """<div class="gla-i18n-pane" data-lang="pt"></div>
            <div class="gla-i18n-pane" data-lang="en"></div>"""
        assertTrue(hasLanguagePane(html, "en"))
    }

    @Test
    fun warnsWhenEnglishPaneDoesNotExist() {
        val html = """<div class="gla-i18n-pane" data-lang="pt"></div>"""
        assertEquals(
            "This page is not available in English. The original Portuguese content is shown.",
            languageFallbackWarning(html, "en"),
        )
    }
}
