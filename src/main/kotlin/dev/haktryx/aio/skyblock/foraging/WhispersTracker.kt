package dev.haktryx.aio.skyblock.foraging

import dev.haktryx.aio.config.BooleanSetting
import dev.haktryx.aio.config.HudAnchor
import dev.haktryx.aio.config.HudPosition
import dev.haktryx.aio.config.boolean
import dev.haktryx.aio.config.visibleIf
import dev.haktryx.aio.core.feature.Category
import dev.haktryx.aio.core.feature.Feature
import dev.haktryx.aio.skyblock.Island
import dev.haktryx.aio.skyblock.SkyBlockState
import dev.haktryx.aio.skyblock.currency.CurrencyGroup
import dev.haktryx.aio.skyblock.currency.CurrencyTracker

/**
 * Forest Whispers gained per hour of active foraging, with its own active clock (so mining time never dilutes it). The
 * total comes from a `Forest Whispers: N` / `Whispers: N` tab entry; `+N Forest Whispers` chat lines count only while
 * the tab does not show it. Shares the settings, HUD, chat fallback and reset rules of the Powder tracker through
 * [CurrencyTracker]. Resets on the "Reset whispers tracker" key, `/aio whispers reset`, the config button and a profile
 * change. Call [registerKeys] during client init, [migrateFromPowder] right after the config load and [registerHud] once
 * after `Hud.init()`.
 */
public object WhispersTracker : Feature {
    private val FORAGING_ISLANDS: Set<Island> = setOf(Island.GALATEA, Island.THE_PARK)

    // Default HUD row: under the Powder /h default (top left, y 200), clear of its four lines plus uptime.
    private const val DEFAULT_Y = 270f

    override val id: String = "whispers_tracker"
    override val name: String = "Whispers /h"
    override val category: Category get() = ForagingAddon.category
    override val description: String = "Forest Whispers gained per hour"

    override var enabled: Boolean by boolean(Feature.ENABLED_SETTING_ID, "Enabled", default = false)

    internal val core: CurrencyTracker =
        CurrencyTracker(
            feature = this,
            group = CurrencyGroup.WHISPERS,
            defaultPosition = HudPosition(HudAnchor.TOP_LEFT, 4f, DEFAULT_Y, 1f),
            withHideZero = false,
            everywhereDescription = "Off: only on Galatea and The Park.",
            onHomeIsland = { SkyBlockState.island in FORAGING_ISLANDS },
            title = "Whispers",
        )

    /**
     * One-time flag: true once [migrateFromPowder] ran. Hidden from the GUI. Whispers were part of powder_tracker
     * before the split, so a config from before it must keep showing them.
     */
    private val migrated: BooleanSetting =
        boolean("migrated_from_powder", "Migrated from Powder /h", "Internal one-time flag.", default = false).visibleIf { false }

    /** Registers the reset key and `/aio whispers reset`. Call once during client init. */
    public fun registerKeys() {
        core.registerKeys("key.aio.whispers_tracker.reset", "whispers reset")
    }

    /** Registers the HUD element with the HUD. Safe to call twice. */
    public fun registerHud() {
        core.registerHud()
    }

    /**
     * Runs once per config (then sets the hidden flag): turns this feature on when [powderEnabled], the loaded state of
     * `powder_tracker`, is true. Call after the config is loaded and before the first client tick.
     */
    public fun migrateFromPowder(powderEnabled: Boolean) {
        if (migrated.value) return
        migrated.value = true
        if (powderEnabled) enabled = true
    }

    override fun onEnable() {
        core.onEnable()
    }

    override fun onDisable() {
        core.onDisable()
    }
}
