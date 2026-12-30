package br.com.gla.wiki.data

internal fun hasLanguagePane(html: String, language: String): Boolean =
    html.contains("gla-i18n-pane") &&
        html.contains("data-lang=\"$language\"")

internal fun languageFallbackWarning(html: String, language: String): String =
    if (language == "en" &&
        html.contains("gla-i18n-pane") &&
        !hasLanguagePane(html, language)
    ) {
        "This page is not available in English. The original Portuguese content is shown."
    } else {
        ""
    }
