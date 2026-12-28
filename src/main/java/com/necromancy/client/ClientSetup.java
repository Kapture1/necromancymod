package com.necromancy.client;

import com.necromancy.ModRegistry;
import com.necromancy.Necromancy;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.VexRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = Necromancy.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    @SubscribeEvent
    public static void onSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(ModRegistry.ALTAR_MENU.get(), AltarScreen::new);
            MenuScreens.register(ModRegistry.MINION_MENU.get(), MinionScreen::new);
        });
    }

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModRegistry.MINION.get(), MinionRenderer::new);
        event.registerEntityRenderer(ModRegistry.MINION_VEX.get(), VexRenderer::new);
    }

    @SubscribeEvent
    public static void onColors(RegisterColorHandlersEvent.Item event) {
        // o liquido do frasco de sangue e a camada 0
        event.register((stack, layer) -> layer == 0 ? 0xA30000 : -1, ModRegistry.BLOOD_FLASK.get());
    }

    private ClientSetup() {}
}
