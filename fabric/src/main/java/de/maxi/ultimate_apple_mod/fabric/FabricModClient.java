package de.maxi.ultimate_apple_mod.fabric;

import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.block.MixerBlockEntityBase;
import de.maxi.ultimate_apple_mod.block.MixerMenu;
import de.maxi.ultimate_apple_mod.block.MixerScreen;
import de.maxi.ultimate_apple_mod.block.PuddleBlockEntity;
import de.maxi.ultimate_apple_mod.client.BlackHoleRenderer;
import de.maxi.ultimate_apple_mod.client.AmberRenderer;
import de.maxi.ultimate_apple_mod.client.MixerRenderer;
import de.maxi.ultimate_apple_mod.client.MixerTint;
import de.maxi.ultimate_apple_mod.client.PuddleTint;
import de.maxi.ultimate_apple_mod.client.ShakeRainbow;
import de.maxi.ultimate_apple_mod.client.ShakeTint;
import de.maxi.ultimate_apple_mod.fabric.event.FabricClientHandler;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntityType;

public class FabricModClient implements ClientModInitializer {

    private static final KeyMapping.Category KEY_CATEGORY =
        KeyMapping.Category.register(Identifier.fromNamespaceAndPath("ultimate_apple_mod", "main"));

    public static KeyMapping FIRE_DRAGON_BREATH_KEY;
    /** Opens the settings screen. Not bound by default, so it never clashes with another key. */
    public static KeyMapping OPEN_SETTINGS_KEY;

    @Override
    public void onInitializeClient() {

        // ── Keybinding ────────────────────────────────────────────────────────
        FIRE_DRAGON_BREATH_KEY = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "key.ultimate_apple_mod.fire_dragon_breath",
            InputConstants.Type.MOUSE,
            InputConstants.MOUSE_BUTTON_LEFT,
            KEY_CATEGORY));
        OPEN_SETTINGS_KEY = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "key.ultimate_apple_mod.open_settings",
            InputConstants.UNKNOWN.getValue(),
            KEY_CATEGORY));

        // ── Entity renderers ──────────────────────────────────────────────────
        thrown(ModRegistries.APPLE_BOMB_ENTITY.get());
        thrown(ModRegistries.SHAKE_BOMB_ENTITY.get());
        thrown(ModRegistries.TNT_APPLE_ENTITY.get());
        thrown(ModRegistries.NUCLEAR_APPLE_ENTITY.get());
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(ModRegistries.BLACK_HOLE_ENTITY.get()), (EntityRendererProvider<de.maxi.ultimate_apple_mod.item.BlackHoleEntity>) BlackHoleRenderer::new);
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(ModRegistries.AMBER_ENTITY.get()), (EntityRendererProvider<de.maxi.ultimate_apple_mod.item.AmberEntity>) AmberRenderer::new);

        BlockEntityType<?> mixerType = ModRegistries.MIXER_BLOCK_ENTITY.get();
        Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(mixerType),
            (BlockEntityRendererProvider<MixerBlockEntityBase, MixerRenderer.State>) MixerRenderer::new);

        // ── Screen registration ───────────────────────────────────────────────
        MenuType<?> mixerMenu = ModRegistries.MIXER_MENU_TYPE.get();
        Registry.register(BuiltInClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(mixerMenu),
            (MenuScreens.ScreenConstructor<MixerMenu, MixerScreen>) MixerScreen::new);

        // ── Colours of the shakes (item) and of the liquid in the Mixer (block) ──
        Registry.register(BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE, ShakeTint.ID, ShakeTint.CODEC);
        Registry.register(BuiltInClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, ShakeRainbow.ID, ShakeRainbow.CODEC);
        BlockColorRegistry.register(MixerTint.SOURCES, de.maxi.ultimate_apple_mod.fabric.block.ModBlocks.MIXER);
        BlockColorRegistry.register(PuddleTint.SOURCES, de.maxi.ultimate_apple_mod.fabric.block.ModBlocks.PUDDLE);

        // ── Client events ─────────────────────────────────────────────────────
        FabricClientHandler.register();
    }

    /** Client registries are plain registries since 26.4: the renderer is keyed by the entity's id. */
    private static <E extends Entity & ItemSupplier> void thrown(EntityType<E> type) {
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(type),
            new EntityRendererProvider<E>() {
                // a new object per entity type: registries reject the same value twice (a method reference would be shared)
                @Override public net.minecraft.client.renderer.entity.EntityRenderer<E, ?> create(EntityRendererProvider.Context context) {
                    return new ThrownItemRenderer<E>(context);
                }
            });
    }
}
