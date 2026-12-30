package br.com.gla.wiki.navigation

internal fun pushArticle(stack: List<String>, title: String): List<String> =
    if (stack.lastOrNull() == title) stack else stack + title

internal fun popArticle(stack: List<String>): List<String> =
    if (stack.isEmpty()) stack else stack.dropLast(1)
