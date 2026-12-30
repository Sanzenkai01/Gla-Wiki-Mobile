package br.com.gla.wiki.ui.opening

internal fun shouldShowOpeningAnimation(
    isNewActivityInstance: Boolean,
    isLauncherLaunch: Boolean,
    animationsEnabled: Boolean,
): Boolean = isNewActivityInstance && isLauncherLaunch && animationsEnabled
