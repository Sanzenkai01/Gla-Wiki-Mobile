package br.com.gla.wiki.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SearchIndexTest {
    @Test
    fun filtersAccentsAndCaseForTheOfflineIndex() {
        val titles = listOf("Baús de Personagens", "Missões", "Luffy")
        assertEquals(listOf("Baús de Personagens"), filterLocalTitles(titles, "baus"))
        assertEquals(listOf("Missões"), filterLocalTitles(titles, "mIssoes"))
    }
}
