package org.sosly.tetrareskilled;

import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import org.sosly.tetrareskilled.config.MaterialSkillConfig;

@Mod(TetraReskilled.MOD_ID)
public class TetraReskilled {
    public static final String MOD_ID = "tetrareskilled";
    public static final Logger LOGGER = LogUtils.getLogger();

    public TetraReskilled() {
        LOGGER.info("Loading TetraReskilled");

        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        modEventBus.addListener(this::setup);
        modEventBus.addListener(this::onLoadComplete);

        MinecraftForge.EVENT_BUS.register(this);
    }

    private void setup(final FMLCommonSetupEvent event) {
        LOGGER.info("TetraReskilled common setup");
    }

    private void onLoadComplete(final FMLLoadCompleteEvent event) {
        LOGGER.info("TetraReskilled loaded");
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        MaterialSkillConfig.load();
    }
}
