package br.com.gla.wiki.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SidebarParserTest {
    @Test
    fun parsesGroupsInWikiOrderAndSkipsSpecialEntries() {
        val sidebar = """
            * Gameplay
            ** Characters|Personagens
            * Sistemas
            ** PVP|PvP
            * SEARCH
            * TOOLBOX
            * LANGUAGES
        """.trimIndent()
        val groups = parseSidebar(sidebar)
        assertEquals(listOf("Gameplay", "Sistemas"), groups.map(SidebarGroup::title))
        assertEquals("Personagens", groups[0].items[0].label)
        assertEquals("Characters", groups[0].items[0].target)
    }

    @Test
    fun localizesSidebarGroupsAndItemsForEnglish() {
        val sidebar = "* Sistemas\n** PVP|PvP\n** Torneios|Torneios"
        val groups = parseSidebar(sidebar, "en")
        assertEquals("Systems", groups[0].title)
        assertEquals("Tournaments", groups[0].items[1].label)
    }
}
