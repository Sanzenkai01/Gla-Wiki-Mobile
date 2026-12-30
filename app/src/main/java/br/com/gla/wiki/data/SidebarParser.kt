package br.com.gla.wiki.data

internal fun parseSidebar(content: String): List<SidebarGroup> {
    val groups = mutableListOf<SidebarGroup>()
    var currentTitle = ""
    var currentItems = mutableListOf<SidebarItem>()
    content.lineSequence().forEach { raw ->
        val line = raw.trim()
        if (line.startsWith("* ") && !line.startsWith("** ")) {
            if (currentTitle.isNotBlank()) groups.add(SidebarGroup(currentTitle, currentItems))
            currentTitle = line.removePrefix("* ").trim()
            currentItems = mutableListOf()
        } else if (line.startsWith("** ")) {
            val value = line.removePrefix("** ").trim()
            val parts = value.split("|", limit = 2)
            val target = parts[0].trim()
            val label = parts.getOrElse(1) { parts[0] }.trim()
            if (target.isNotBlank() && target !in setOf("SEARCH", "TOOLBOX", "LANGUAGES")) {
                currentItems.add(SidebarItem(label, target))
            }
        }
    }
    if (currentTitle.isNotBlank()) groups.add(SidebarGroup(currentTitle, currentItems))
    return groups.filter { it.title !in setOf("SEARCH", "TOOLBOX", "LANGUAGES") }
}
