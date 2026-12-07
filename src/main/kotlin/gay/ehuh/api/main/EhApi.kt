package gay.ehuh.api.main

import net.fabricmc.api.ModInitializer
import net.fabricmc.loader.api.FabricLoader
import org.slf4j.LoggerFactory

class EhApi : ModInitializer {
    override fun onInitialize() {
        LOGGER.info("Eh's API v{} loaded (api={})", VERSION, API_VERSION)
    }

    companion object {
        const val MOD_ID = "eh_api"
        const val API_VERSION = 1
        val VERSION: String = FabricLoader.getInstance()
            .getModContainer(MOD_ID)
            .map { it.metadata.version.friendlyString }
            .orElse("unknown")
        val LOGGER = LoggerFactory.getLogger("Eh's API")
    }
}