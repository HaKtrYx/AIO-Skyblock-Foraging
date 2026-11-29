package dev.haktryx.aio.skyblock.foraging

import com.google.gson.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ForagingAddonTest {
    @Test
    fun `the stored powder tracker value wins whether or not Mining is registered`() {
        assertEquals(true, ForagingAddon.powderEnabled(JsonPrimitive(true), registered = false, sectionStored = true))
        assertEquals(false, ForagingAddon.powderEnabled(JsonPrimitive(false), registered = false, sectionStored = true))
        assertEquals(true, ForagingAddon.powderEnabled(JsonPrimitive(true), registered = true, sectionStored = true))
    }

    @Test
    fun `nothing stored is off with Mining and unknown without it`() {
        assertEquals(false, ForagingAddon.powderEnabled(null, registered = true, sectionStored = true))
        assertNull(ForagingAddon.powderEnabled(null, registered = false, sectionStored = true))
        assertNull(ForagingAddon.powderEnabled(JsonPrimitive("yes"), registered = false, sectionStored = true))
    }

    @Test
    fun `no powder tracker section at all is off, so the migration is marked done`() {
        assertEquals(false, ForagingAddon.powderEnabled(null, registered = false, sectionStored = false))
        assertEquals(false, ForagingAddon.powderEnabled(null, registered = true, sectionStored = false))
    }
}
