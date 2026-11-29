package dev.haktryx.aio.skyblock.foraging

import com.google.gson.JsonElement
import dev.haktryx.aio.config.ConfigManager
import dev.haktryx.aio.core.addon.AddonRegistry
import dev.haktryx.aio.core.addon.AioAddon
import dev.haktryx.aio.core.feature.Category
import dev.haktryx.aio.core.feature.Feature
import dev.haktryx.aio.core.feature.FeatureRegistry
import dev.haktryx.aio.skyblock.SkyBlockCoreAddon

/** "AIO: SkyBlock Foraging": the Foraging category and the Whispers tracker. */
public object ForagingAddon : AioAddon {
    /** The Powder tracker's feature id; read by id so this add-on never imports Mining. */
    private const val POWDER_TRACKER_ID = "powder_tracker"

    /** HUD draw order (AddonRegistry.hudAt), the pre-split value. */
    private const val HUD_ORDER_WHISPERS = 180

    override val id: String = "aio_skyblock_foraging"
    override val requires: List<String> = listOf(SkyBlockCoreAddon.ID)

    /** The Foraging config page, registered by this add-on in [registerFeatures] (pre-split id and order). */
    internal lateinit var category: Category
        private set

    override fun registerFeatures(registry: AddonRegistry) {
        category = registry.category("foraging", "Foraging", 500)
        registry.feature(WhispersTracker, order = 400)
        WhispersTracker.registerKeys()
    }

    override fun afterConfigLoad() {
        // Whispers were part of powder_tracker before the split. Once per config, keep them on for its users.
        val stored = ConfigManager.storedValue(POWDER_TRACKER_ID, Feature.ENABLED_SETTING_ID)
        val sectionStored = ConfigManager.hasStoredSection(POWDER_TRACKER_ID)
        powderEnabled(stored, FeatureRegistry[POWDER_TRACKER_ID] != null, sectionStored)?.let(WhispersTracker::migrateFromPowder)
    }

    override fun registerHud(registry: AddonRegistry) {
        registry.hudAt(HUD_ORDER_WHISPERS) { WhispersTracker.registerHud() }
    }

    /**
     * The Powder tracker's loaded on/off state from its [stored] `enabled` value, read from the config file so it works
     * without Mining installed. With nothing stored it is the default (off) when Mining is [registered] or the file has no
     * `powder_tracker` section at all ([sectionStored] false: nothing to migrate), and unknown (null, so the one-time
     * migration waits) otherwise.
     */
    internal fun powderEnabled(
        stored: JsonElement?,
        registered: Boolean,
        sectionStored: Boolean,
    ): Boolean? {
        if (stored != null && stored.isJsonPrimitive && stored.asJsonPrimitive.isBoolean) return stored.asBoolean
        return if (registered || !sectionStored) false else null
    }
}
