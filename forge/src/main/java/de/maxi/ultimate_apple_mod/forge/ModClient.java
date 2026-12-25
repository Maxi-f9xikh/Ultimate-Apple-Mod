package de.maxi.ultimate_apple_mod.forge;

import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.block.MixerBlockEntityBase;
import de.maxi.ultimate_apple_mod.block.MixerScreen;
import de.maxi.ultimate_apple_mod.block.PuddleBlockEntity;
import de.maxi.ultimate_apple_mod.client.BlackHoleRenderer;
import de.maxi.ultimate_apple_mod.client.AmberRenderer;
import de.maxi.ultimate_apple_mod.client.MixerRenderer;
import de.maxi.ultimate_apple_mod.client.MixerTint;
import de.maxi.ultimate_apple_mod.client.PuddleTint;
import de.maxi.ultimate_apple_mod.client.ShakeRainbow;
import de.maxi.ultimate_apple_mod.client.ShakeTint;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import de.maxi.ultimate_apple_mod.config.ModConfigScreen;
import de.maxi.ultimate_apple_mod.item.AppleBombEntity;
import de.maxi.ultimate_apple_mod.item.NuclearAppleEntity;
import de.maxi.ultimate_apple_mod.item.ShakeBombEntity;
import de.maxi.ultimate_apple_mod.item.TntAppleEntity;
import net.minecraft.resources.Identifier;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import de.maxi.ultimate_apple_mod.forge.block.ModBlocks;
import com.mojang.blaze3d.platform.InputConstants;

import static de.maxi.ultimate_apple_mod.ultimate_apple_mod.MOD_ID;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.bus.api.IEventBus;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

@EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
public class ModClient {

    private static final KeyMapping.Category KEY_CATEGORY =
        new KeyMapping.Category(Identifier.fromNamespaceAndPath(MOD_ID, "main"));

    /**
     * Default: Left Mouse Button. Fires a dragon fireball if charges > 0.
     * Suppressed client-side when aiming at an entity with a melee weapon (normal attack takes priority).
     * Rebindable in Options → Controls → "Ultimate Apples (UAM)".
     */
    public static final KeyMapping FIRE_DRAGON_BREATH_KEY = new KeyMapping(
        "key.ultimate_apple_mod.fire_dragon_breath",
        InputConstants.Type.MOUSE,
        InputConstants.MOUSE_BUTTON_LEFT,   // = 1  (left click)
        KEY_CATEGORY
    );

    /** Opens the settings screen. Not bound by default, so it never clashes with another key. */
    public static final KeyMapping OPEN_SETTINGS_KEY = new KeyMapping(
        "key.ultimate_apple_mod.open_settings",
        InputConstants.UNKNOWN.getValue(),
        KEY_CATEGORY
    );

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.registerCategory(KEY_CATEGORY);
        event.register(FIRE_DRAGON_BREATH_KEY);
        event.register(OPEN_SETTINGS_KEY);
    }

    /** Colours of the liquid in the Mixer's jar. */
    @SubscribeEvent
    public static void onRegisterBlockColors(RegisterColorHandlersEvent.BlockTintSources event) {
        event.register(MixerTint.SOURCES, ModBlocks.MIXER.get());
        event.register(PuddleTint.SOURCES, ModBlocks.PUDDLE.get());
    }

    // ── Client registries (plain registries since 26.4) ─────────────────────

    private static final DependentDeferredRegister.EntityRenderers ENTITY_RENDERERS =
        DependentDeferredRegister.createEntityRenderers(MOD_ID);
    private static final DependentDeferredRegister.BlockEntityRenderers BLOCK_ENTITY_RENDERERS =
        DependentDeferredRegister.createBlockEntityRenderers(MOD_ID);
    private static final DependentDeferredRegister.MenuScreen MENU_SCREENS =
        DependentDeferredRegister.createMenuScreens(MOD_ID);
    private static final DeferredRegister<MapCodec<? extends ItemTintSource>> ITEM_TINT_SOURCES =
        DeferredRegister.create(ClientRegistries.ITEM_TINT_SOURCE_TYPE, MOD_ID);
    private static final DeferredRegister<MapCodec<? extends RangeSelectItemModelProperty>> ITEM_MODEL_PROPERTIES =
        DeferredRegister.create(ClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, MOD_ID);

    /** Called from the mod constructor on the client only. */
    public static void registerClientRegistries(IEventBus modEventBus) {
        // Colours of the two layers in a shake
        ITEM_TINT_SOURCES.register(ShakeTint.ID.getPath(), () -> ShakeTint.CODEC);
        // Shakes with a rainbow use another model
        ITEM_MODEL_PROPERTIES.register(ShakeRainbow.ID.getPath(), () -> ShakeRainbow.CODEC);

        ENTITY_RENDERERS.registerRenderer(ultimate_apple_modForge.APPLE_BOMB_ENTITY, ThrownItemRenderer::new);
        ENTITY_RENDERERS.registerRenderer(ultimate_apple_modForge.SHAKE_BOMB_ENTITY, ThrownItemRenderer::new);
        ENTITY_RENDERERS.registerRenderer(ultimate_apple_modForge.TNT_APPLE_ENTITY, ThrownItemRenderer::new);
        ENTITY_RENDERERS.registerRenderer(ultimate_apple_modForge.NUCLEAR_APPLE_ENTITY, ThrownItemRenderer::new);
        ENTITY_RENDERERS.registerRenderer(ultimate_apple_modForge.BLACK_HOLE_ENTITY, BlackHoleRenderer::new);
        ENTITY_RENDERERS.registerRenderer(ultimate_apple_modForge.AMBER_ENTITY, AmberRenderer::new);
        BLOCK_ENTITY_RENDERERS.registerRenderer(ultimate_apple_modForge.MIXER_BLOCK_ENTITY,
            (BlockEntityRendererProvider<MixerBlockEntityBase, MixerRenderer.State>) context -> new MixerRenderer(context) {
                // NeoForge takes one block by default, but the jar is taller
                @Override
                public AABB getRenderBoundingBox(MixerBlockEntityBase mixer) {
                    return AABB.encapsulatingFullBlocks(mixer.getBlockPos(), mixer.getBlockPos().above());
                }
            });
        MENU_SCREENS.registerScreen(ultimate_apple_modForge.MIXER_MENU_TYPE, MixerScreen::new);

        ITEM_TINT_SOURCES.register(modEventBus);
        ITEM_MODEL_PROPERTIES.register(modEventBus);
        ENTITY_RENDERERS.register(modEventBus);
        BLOCK_ENTITY_RENDERERS.register(modEventBus);
        MENU_SCREENS.register(modEventBus);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        // "Config" button in the mod list
        ModLoadingContext.get().getActiveContainer().registerExtensionPoint(IConfigScreenFactory.class,
            (container, parent) -> new ModConfigScreen(parent));
    }
}
