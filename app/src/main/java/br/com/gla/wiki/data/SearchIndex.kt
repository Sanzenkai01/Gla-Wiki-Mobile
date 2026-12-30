package br.com.gla.wiki.data

internal fun filterLocalTitles(titles: List<String>, query: String): List<String> {
    val normalizedQuery = normalize(query)
    if (normalizedQuery.isBlank()) return emptyList()
    return titles
        .filter { normalize(it).contains(normalizedQuery) }
        .take(30)
}

private fun normalize(value: String): String =
    java.text.Normalizer.normalize(value.lowercase(), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
