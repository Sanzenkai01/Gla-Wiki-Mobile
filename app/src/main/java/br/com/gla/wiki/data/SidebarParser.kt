package br.com.gla.wiki.data

private val EnglishLabels = mapOf(
    "Gameplay" to "Gameplay",
    "Sistemas" to "Systems",
    "Utilidades" to "Utilities",
    "Conteúdo" to "Content",
    "Conta e suporte" to "Account and support",
    "Comunidade" to "Community",
    "Personagens" to "Characters",
    "Missões" to "Quests",
    "Itens" to "Items",
    "Baús" to "Chests",
    "Melhoria de Equipamentos" to "Enhance Equipment",
    "Torneios" to "Tournaments",
    "Aliança" to "Alliance",
    "Indicação" to "Referrals",
    "Proezas" to "Feats",
    "Conquistas" to "Achievements",
    "Respostas Foxy Quiz" to "Foxy Quiz Answers",
    "Calculadora de EXP" to "EXP Potion Calculator",
    "Lista de Wanted Pirates" to "Wanted Pirates List",
    "Pacientes da Kureha" to "Kureha Patients",
    "Eventos Globais" to "Global Events",
    "Tumbas" to "Noland Tales",
    "Corrida Colosseum" to "Colosseum Race",
    "Abrir ticket" to "Open ticket",
    "Autorização de Máquina" to "Machine Authorization",
    "Problemas de Conexão" to "Connection Issues",
    "Doações" to "Donations",
    "Criadores de Conteúdo" to "Content Creators",
)

internal fun parseSidebar(content: String, language: String = "pt"): List<SidebarGroup> {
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
                val localizedLabel = if (language == "en") EnglishLabels[label] ?: label else label
                currentItems.add(SidebarItem(localizedLabel, target))
            }
        }
    }
    if (currentTitle.isNotBlank()) groups.add(SidebarGroup(currentTitle, currentItems))
    val localizedGroups = groups
        .filter { it.title !in setOf("SEARCH", "TOOLBOX", "LANGUAGES") }
        .map { group ->
            val title = if (language == "en") EnglishLabels[group.title] ?: group.title else group.title
            group.copy(title = title)
        }
    return localizedGroups
}
