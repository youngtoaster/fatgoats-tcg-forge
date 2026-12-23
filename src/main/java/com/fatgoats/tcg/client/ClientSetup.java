package com.fatgoats.tcg.client;

import com.fatgoats.tcg.FatGoatsMod;
import com.fatgoats.tcg.client.render.ArcadeObjectRenderer;
import com.fatgoats.tcg.client.render.ArenaJumbotronRenderer;
import com.fatgoats.tcg.client.render.CardDisplayBlockEntityRenderer;
import com.fatgoats.tcg.client.render.CardMerchantRenderer;
import com.fatgoats.tcg.client.render.SpectacleBlockEntityRenderer;
import com.fatgoats.tcg.client.render.StationMachineRenderer;
import com.fatgoats.tcg.client.render.UnlockToastOverlay;
import com.fatgoats.tcg.client.screen.BinderScreen;
import com.fatgoats.tcg.network.C2SFlipHeldCardPacket;
import com.fatgoats.tcg.network.ModNetwork;
import com.fatgoats.tcg.registry.ModBlockEntities;
import com.fatgoats.tcg.registry.ModEntities;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = FatGoatsMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    public static final KeyMapping WATCH = new KeyMapping("key.fatgoats.broadcast", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V, "key.categories.fatgoats");
    public static final KeyMapping OPEN_BINDER_KEY = new KeyMapping(
            "key.fatgoats.open_binder", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, "key.categories.fatgoats"
    );
    public static final KeyMapping FLIP_CARD_KEY = new KeyMapping(
            "key.fatgoats.flip_card", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.fatgoats"
    );

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.CARD_DISPLAY.get(), CardDisplayBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ARENA_JUMBOTRON.get(), ArenaJumbotronRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.STATION_MACHINE.get(), StationMachineRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ARCADE_OBJECT.get(), ArcadeObjectRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.SPECTACLE.get(), SpectacleBlockEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.SPECTATOR_SEAT.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.CARD_MERCHANT.get(), CardMerchantRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(OPEN_BINDER_KEY);
        event.register(WATCH);
        event.register(FLIP_CARD_KEY);
    }

    @SubscribeEvent
    public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("unlock_toast", UnlockToastOverlay.INSTANCE);
    }

    @Mod.EventBusSubscriber(modid = FatGoatsMod.MODID, value = Dist.CLIENT)
    public static class ClientForgeEvents {
        @SubscribeEvent
        public static void onKeyInput(InputEvent.Key event) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.screen != null) return;
            if (WATCH.consumeClick()) {
                com.fatgoats.tcg.client.screen.BroadcastScreen.watch(mc);
                return;
            }
            while (OPEN_BINDER_KEY.consumeClick()) {
                mc.setScreen(new BinderScreen());
            }
            while (FLIP_CARD_KEY.consumeClick()) {
                ModNetwork.sendToServer(new C2SFlipHeldCardPacket());
            }
        }
    }
}
