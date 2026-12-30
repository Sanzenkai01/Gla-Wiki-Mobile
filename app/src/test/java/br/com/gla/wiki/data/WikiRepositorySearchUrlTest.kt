package br.com.gla.wiki.data

import org.junit.Assert.assertTrue
import org.junit.Test

class WikiRepositorySearchUrlTest {
    @Test
    fun searchUrlUsesTextSearchAndRequestedMetadata() {
        val url = WikiRepository.buildSearchUrl("arma", "&srnamespace=0", "")
        assertTrue(url.contains("list=search"))
        assertTrue(url.contains("srsearch=arma"))
        assertTrue(url.contains("srwhat=text"))
        assertTrue(url, url.contains("srprop=snippet%7Csize%7Cwordcount%7Ctimestamp"))
    }
}
