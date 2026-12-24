package de.maxi.ultimate_apple_mod.fabric;

import de.maxi.ultimate_apple_mod.item.ShakeColors;
import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.block.MixerBlockEntityBase;
import de.maxi.ultimate_apple_mod.block.MixerMenu;
import de.maxi.ultimate_apple_mod.block.MixerScreen;
import de.maxi.ultimate_apple_mod.block.PuddleBlockEntity;
import de.maxi.ultimate_apple_mod.client.BlackHoleRenderer;
import de.maxi.ultimate_apple_mod.client.AmberRenderer;
import de.maxi.ultimate_apple_mod.client.MixerRenderer;
import de.maxi.ultimate_apple_mod.fabric.event.FabricClientHandler;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendereregistry.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.event.client.ClientSpriteRegistryCallback;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.resources.ResourceLocation;
import net.fabricmc.fabric.api.object.builder.v1.client.model.FabricModelPredicateProviderRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.MenuScreens;
import net.fabricmc.fabric.api.client.rendereregistry.v1.BlockEntityRendererRegistry;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.lwjgl.glfw.GLFW;

public class FabricModClient implements ClientModInitializer {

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
            "key.categories.ultimate_apple_mod"));
        OPEN_SETTINGS_KEY = KeyBindingHelper.registerKeyBinding(new KeyMapping(
            "key.ultimate_apple_mod.open_settings",
            GLFW.GLFW_KEY_UNKNOWN,
            "key.categories.ultimate_apple_mod"));

        // ── Entity renderers ──────────────────────────────────────────────────
        EntityRendererRegistry.INSTANCE.register(ModRegistries.APPLE_BOMB_ENTITY.get(),
            (dispatcher, context) -> new ThrownItemRenderer<>(dispatcher, context.getItemRenderer()));
        EntityRendererRegistry.INSTANCE.register(ModRegistries.SHAKE_BOMB_ENTITY.get(),
            (dispatcher, context) -> new ThrownItemRenderer<>(dispatcher, context.getItemRenderer()));
        EntityRendererRegistry.INSTANCE.register(ModRegistries.TNT_APPLE_ENTITY.get(),
            (dispatcher, context) -> new ThrownItemRenderer<>(dispatcher, context.getItemRenderer()));
        EntityRendererRegistry.INSTANCE.register(ModRegistries.NUCLEAR_APPLE_ENTITY.get(),
            (dispatcher, context) -> new ThrownItemRenderer<>(dispatcher, context.getItemRenderer()));
        EntityRendererRegistry.INSTANCE.register(ModRegistries.BLACK_HOLE_ENTITY.get(),
            (dispatcher, context) -> new BlackHoleRenderer(dispatcher));
        EntityRendererRegistry.INSTANCE.register(ModRegistries.AMBER_ENTITY.get(),
            (dispatcher, context) -> new AmberRenderer(dispatcher));

        BlockEntityRendererRegistry.INSTANCE.register((BlockEntityType<MixerBlockEntityBase>) ModRegistries.MIXER_BLOCK_ENTITY.get(), MixerRenderer::new);
        ClientSpriteRegistryCallback.event(InventoryMenu.BLOCK_ATLAS)
            .register((atlas, registry) -> {
                registry.register(MixerRenderer.FOAM);
                registry.register(MixerRenderer.RAINBOW);
                registry.register(MixerRenderer.RAINBOW_UPPER);
                registry.register(AmberRenderer.STONE);
            });

        // ── Screen registration ───────────────────────────────────────────────
        net.fabricmc.fabric.api.client.screenhandler.v1.ScreenRegistry.register(
            (MenuType<MixerMenu>) ModRegistries.MIXER_MENU_TYPE.get(),
            MixerScreen::new);

        // ── Block render layers (transparency) ────────────────────────────────
        net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlock(
            de.maxi.ultimate_apple_mod.fabric.block.ModBlocks.MIXER,
            net.minecraft.client.renderer.RenderType.cutoutMipped());
        net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlock(
            de.maxi.ultimate_apple_mod.fabric.block.ModBlocks.PUDDLE,
            net.minecraft.client.renderer.RenderType.cutout());

        // ── Colours of the shakes (item) and of the liquid in the Mixer (block) ──
        FabricModelPredicateProviderRegistry.register(ModRegistries.SHAKE_ITEM.get(), new ResourceLocation("ultimate_apple_mod", "rainbow"),
            (stack, level, entity) -> ShakeColors.rainbowLayers(stack));
        ColorProviderRegistry.ITEM.register(ShakeColors::itemTint, ModRegistries.SHAKE_ITEM.get());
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
