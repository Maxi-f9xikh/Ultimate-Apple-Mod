package de.maxi.ultimate_apple_mod.fabric;

import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.block.MixerBlockEntityBase;
import de.maxi.ultimate_apple_mod.block.MixerMenu;
import de.maxi.ultimate_apple_mod.block.MixerScreen;
import de.maxi.ultimate_apple_mod.block.PuddleBlockEntity;
import de.maxi.ultimate_apple_mod.client.BlackHoleRenderer;
import de.maxi.ultimate_apple_mod.client.AmberRenderer;
import de.maxi.ultimate_apple_mod.client.MixerRenderer;
import de.maxi.ultimate_apple_mod.client.ShakeRainbow;
import de.maxi.ultimate_apple_mod.client.ShakeTint;
import de.maxi.ultimate_apple_mod.fabric.event.FabricClientHandler;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.color.item.ItemTintSources;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.lwjgl.glfw.GLFW;

public class FabricModClient implements ClientModInitializer {

    private static final KeyMapping.Category KEY_CATEGORY =
        KeyMapping.Category.register(ResourceLocation.fromNamespaceAndPath("ultimate_apple_mod", "main"));

    public static KeyMapping FIRE_DRAGON_BREATH_KEY;
    /** Opens the settings screen. Not bound by default, so it never clashes with another key. */
    public static KeyMapping OPEN_SETTINGS_KEY;

    @Override
    public void onInitializeClient() {

        // ── Keybinding ────────────────────────────────────────────────────────
        FIRE_DRAGON_BREATH_KEY = KeyBindingHelper.registerKeyBinding(new KeyMapping(
            "key.ultimate_apple_mod.fire_dragon_breath",
            InputConstants.Type.MOUSE,
            GLFW.GLFW_MOUSE_BUTTON_LEFT,
            KEY_CATEGORY));
        OPEN_SETTINGS_KEY = KeyBindingHelper.registerKeyBinding(new KeyMapping(
            "key.ultimate_apple_mod.open_settings",
            GLFW.GLFW_KEY_UNKNOWN,
            KEY_CATEGORY));

        // ── Entity renderers ──────────────────────────────────────────────────
        EntityRendererRegistry.register(ModRegistries.APPLE_BOMB_ENTITY.get(),    ThrownItemRenderer::new);
        EntityRendererRegistry.register(ModRegistries.SHAKE_BOMB_ENTITY.get(),    ThrownItemRenderer::new);
        EntityRendererRegistry.register(ModRegistries.TNT_APPLE_ENTITY.get(),     ThrownItemRenderer::new);
        EntityRendererRegistry.register(ModRegistries.NUCLEAR_APPLE_ENTITY.get(), ThrownItemRenderer::new);
        EntityRendererRegistry.register(ModRegistries.BLACK_HOLE_ENTITY.get(),    BlackHoleRenderer::new);
        EntityRendererRegistry.register(ModRegistries.AMBER_ENTITY.get(), AmberRenderer::new);

        BlockEntityRenderers.register((BlockEntityType<MixerBlockEntityBase>) ModRegistries.MIXER_BLOCK_ENTITY.get(), MixerRenderer::new);

        // ── Screen registration ───────────────────────────────────────────────
        MenuScreens.register(
            (MenuType<MixerMenu>) ModRegistries.MIXER_MENU_TYPE.get(),
            MixerScreen::new);

        // ── Block render layers (transparency) ────────────────────────────────
        net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap.putBlock(
            de.maxi.ultimate_apple_mod.fabric.block.ModBlocks.MIXER,
            net.minecraft.client.renderer.chunk.ChunkSectionLayer.CUTOUT_MIPPED);
        net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap.putBlock(
            de.maxi.ultimate_apple_mod.fabric.block.ModBlocks.PUDDLE,
            net.minecraft.client.renderer.chunk.ChunkSectionLayer.CUTOUT);

        // ── Colours of the shakes (item) and of the liquid in the Mixer (block) ──
        ItemTintSources.ID_MAPPER.put(ShakeTint.ID, ShakeTint.CODEC);
        RangeSelectItemModelProperties.ID_MAPPER.put(ShakeRainbow.ID, ShakeRainbow.CODEC);
        ColorProviderRegistry.BLOCK.register(
            (state, level, pos, tintIndex) -> MixerBlockEntityBase.liquidTint(level, pos, tintIndex),
            de.maxi.ultimate_apple_mod.fabric.block.ModBlocks.MIXER);
        ColorProviderRegistry.BLOCK.register(
            (state, level, pos, tintIndex) -> PuddleBlockEntity.tint(level, pos, tintIndex),
            de.maxi.ultimate_apple_mod.fabric.block.ModBlocks.PUDDLE);

        // ── Client events ─────────────────────────────────────────────────────
        FabricClientHandler.register();
    }
}
