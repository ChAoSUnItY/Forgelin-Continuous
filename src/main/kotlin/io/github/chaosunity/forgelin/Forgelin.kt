package io.github.chaosunity.forgelin

import net.minecraftforge.fml.common.*
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent
import org.apache.logging.log4j.LogManager

@Mod(
    modid = Forgelin.MOD_ID,
    name = Forgelin.MOD_NAME,
    version = Forgelin.MOD_VERSION,
    modLanguageAdapter = Forgelin.ADAPTER,
    acceptableRemoteVersions = "*"
)
object Forgelin {
    val LOGGER = LogManager.getLogger("Forgelin-Continuous")

    const val MOD_ID = Tags.MOD_ID
    const val MOD_NAME = Tags.MOD_NAME
    const val MOD_VERSION = Tags.VERSION
    const val ADAPTER = "io.github.chaosunity.forgelin.KotlinAdapter"

    @Mod.EventHandler
    fun onPreInit(event: FMLPreInitializationEvent) {
        Loader.instance().modList.forEach {
            ForgelinAutomaticEventSubscriber.subscribeAutomatic(it, event.asmData, FMLCommonHandler.instance().side)
        }
    }
}
