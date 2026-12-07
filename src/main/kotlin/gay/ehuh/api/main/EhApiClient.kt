package gay.ehuh.api.main

import gay.ehuh.api.calendar.SeasonEvent
import gay.ehuh.api.window.GameIcon
import gay.ehuh.api.window.GameTitle
import gay.ehuh.api.window.GameWindow
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.loader.api.FabricLoader
import net.fabricmc.loader.api.metadata.ModDependency
import java.time.LocalDate

class EhApiClient : ClientModInitializer {
    override fun onInitializeClient() {
        val count = FabricLoader.getInstance().allMods.count { mod ->
            mod.metadata.id != EhApi.MOD_ID &&
                mod.metadata.dependencies.any { it.modId == EhApi.MOD_ID && it.kind == ModDependency.Kind.DEPENDS }
        }
        EhApi.LOGGER.info("Wired to {} mod{}! :3", count, if (count == 1) "" else "s")

        SeasonEvent.resolve()
        var lastDay: LocalDate? = LocalDate.now()
        ClientTickEvents.END_CLIENT_TICK.register { _ ->
            val today = LocalDate.now()
            if (today != lastDay) {
                lastDay = today
                SeasonEvent.tick()
            }
            GameTitle.tick()
            GameIcon.tick()
            GameWindow.tickMotion()
        }
    }
}