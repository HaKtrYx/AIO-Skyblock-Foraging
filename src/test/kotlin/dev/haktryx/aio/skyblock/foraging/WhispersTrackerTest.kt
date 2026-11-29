package dev.haktryx.aio.skyblock.foraging

import dev.haktryx.aio.config.BooleanSetting
import dev.haktryx.aio.config.setting
import dev.haktryx.aio.skyblock.currency.CurrencyGroup
import dev.haktryx.aio.skyblock.currency.TrackedCurrency
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** The Whispers half of the Powder / Whispers split (task 058); the shared tracker is tested in `CurrencyTrackerGroupsTest`. */
class WhispersTrackerTest {
    @Test
    fun `the feature uses the whispers group`() {
        assertEquals(CurrencyGroup.WHISPERS, WhispersTracker.core.group)
        assertEquals(listOf(TrackedCurrency.WHISPERS), WhispersTracker.core.currencies)
    }

    @Test
    fun `migration from powder_tracker runs once`() {
        val flag = assertNotNull(WhispersTracker.setting("migrated_from_powder") as? BooleanSetting)
        val wasEnabled = WhispersTracker.enabled
        try {
            assertFalse(flag.isVisible)
            flag.value = false
            WhispersTracker.enabled = false
            WhispersTracker.migrateFromPowder(powderEnabled = true)
            assertTrue(WhispersTracker.enabled)
            assertTrue(flag.value)
            // Turned off by the owner later: a second load does not turn it back on.
            WhispersTracker.enabled = false
            WhispersTracker.migrateFromPowder(powderEnabled = true)
            assertFalse(WhispersTracker.enabled)

            flag.value = false
            WhispersTracker.migrateFromPowder(powderEnabled = false)
            assertFalse(WhispersTracker.enabled)
            assertTrue(flag.value)
        } finally {
            flag.value = false
            WhispersTracker.enabled = wasEnabled
        }
    }
}
