package br.com.gla.wiki.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateRepositoryTest {
    private val repository = AppUpdateRepository(
        android.app.Application()
    )

    @Test
    fun releaseVersionIsComparedSemantically() {
        assertTrue(repository.isNewer("1.2.0", "1.1.9"))
        assertFalse(repository.isNewer("1.2.0", "1.2.0"))
        assertFalse(repository.isNewer("1.1.9", "1.2.0"))
    }
}
