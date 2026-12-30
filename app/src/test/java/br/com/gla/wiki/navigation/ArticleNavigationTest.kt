package br.com.gla.wiki.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class ArticleNavigationTest {
    @Test
    fun pushesAndPopsArticlesWithoutDuplicatingTheCurrentPage() {
        var stack = emptyList<String>()
        stack = pushArticle(stack, "Personagens")
        stack = pushArticle(stack, "Personagens")
        stack = pushArticle(stack, "Luffy")
        assertEquals(listOf("Personagens", "Luffy"), stack)
        stack = popArticle(stack)
        assertEquals(listOf("Personagens"), stack)
    }
}
