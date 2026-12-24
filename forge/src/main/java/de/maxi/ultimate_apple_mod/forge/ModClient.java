package de.maxi.ultimate_apple_mod.forge;

import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.block.MixerBlockEntityBase;
import de.maxi.ultimate_apple_mod.block.MixerScreen;
import de.maxi.ultimate_apple_mod.block.PuddleBlockEntity;
import de.maxi.ultimate_apple_mod.client.BlackHoleRenderer;
import de.maxi.ultimate_apple_mod.client.AmberRenderer;
import de.maxi.ultimate_apple_mod.client.MixerRenderer;
import de.maxi.ultimate_apple_mod.client.ShakeRainbow;
import de.maxi.ultimate_apple_mod.client.ShakeTint;
import net.neoforged.neoforge.client.event.RegisterRangeSelectItemModelPropertyEvent;
import de.maxi.ultimate_apple_mod.config.ModConfigScreen;
import de.maxi.ultimate_apple_mod.item.AppleBombEntity;
import de.maxi.ultimate_apple_mod.item.NuclearAppleEntity;
import de.maxi.ultimate_apple_mod.item.ShakeBombEntity;
import de.maxi.ultimate_apple_mod.item.TntAppleEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import de.maxi.ultimate_apple_mod.forge.block.ModBlocks;
import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

import static de.maxi.ultimate_apple_mod.ultimate_apple_mod.MOD_ID;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
public class ModClient {

    private static final KeyMapping.Category KEY_CATEGORY =
        new KeyMapping.Category(ResourceLocation.fromNamespaceAndPath(MOD_ID, "main"));

    /**
     * Default: Left Mouse Button. Fires a dragon fireball if charges > 0.
     * Suppressed client-side when aiming at an entity with a melee weapon (normal attack takes priority).
     * Rebindable in Options → Controls → "Ultimate Apples (UAM)".
     */
    public static final KeyMapping FIRE_DRAGON_BREATH_KEY = new KeyMapping(
        "key.ultimate_apple_mod.fire_dragon_breath",
        InputConstants.Type.MOUSE,
        GLFW.GLFW_MOUSE_BUTTON_LEFT,   // = 0  (left click)
        KEY_CATEGORY
    );

    /** Opens the settings screen. Not bound by default, so it never clashes with another key. */
    public static final KeyMapping OPEN_SETTINGS_KEY = new KeyMapping(
        "key.ultimate_apple_mod.open_settings",
        GLFW.GLFW_KEY_UNKNOWN,
        KEY_CATEGORY
    );

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.registerCategory(KEY_CATEGORY);
        event.register(FIRE_DRAGON_BREATH_KEY);
        event.register(OPEN_SETTINGS_KEY);
    }

    /** Colours of the two layers in a shake. */
    @SubscribeEvent
    public static void onRegisterItemColors(RegisterColorHandlersEvent.ItemTintSources event) {
        event.register(ShakeTint.ID, ShakeTint.CODEC);
    }

    /** Shakes with a rainbow use another model. */
    @SubscribeEvent
    public static void onRegisterItemModelProperties(RegisterRangeSelectItemModelPropertyEvent event) {
        event.register(ShakeRainbow.ID, ShakeRainbow.CODEC);
    }

    /** Colours of the liquid in the Mixer's jar. */
    @SubscribeEvent
    public static void onRegisterBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> MixerBlockEntityBase.liquidTint(level, pos, tintIndex),
            ModBlocks.MIXER.get());
        event.register((state, level, pos, tintIndex) -> PuddleBlockEntity.tint(level, pos, tintIndex),
            ModBlocks.PUDDLE.get());
    }

    @SubscribeEvent
    public static void onRegisterEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ultimate_apple_modForge.APPLE_BOMB_ENTITY.get(),
            ThrownItemRenderer::new);
        event.registerEntityRenderer(ultimate_apple_modForge.SHAKE_BOMB_ENTITY.get(),
            ThrownItemRenderer::new);
        event.registerEntityRenderer(ultimate_apple_modForge.TNT_APPLE_ENTITY.get(),
            ThrownItemRenderer::new);
        event.registerEntityRenderer(ultimate_apple_modForge.NUCLEAR_APPLE_ENTITY.get(),
            ThrownItemRenderer::new);
        event.registerEntityRenderer(ultimate_apple_modForge.BLACK_HOLE_ENTITY.get(), BlackHoleRenderer::new);
        event.registerEntityRenderer(ultimate_apple_modForge.AMBER_ENTITY.get(), AmberRenderer::new);
        event.registerBlockEntityRenderer((BlockEntityType<MixerBlockEntityBase>) ModRegistries.MIXER_BLOCK_ENTITY.get(),
            context -> new MixerRenderer(context) {
                // NeoForge takes one block by default, but the jar is taller
                @Override
                public AABB getRenderBoundingBox(MixerBlockEntityBase mixer) {
                    return AABB.encapsulatingFullBlocks(mixer.getBlockPos(), mixer.getBlockPos().above());
                }
            });
    }

    @SubscribeEvent
    public static void onRegisterMenuScreens(RegisterMenuScreensEvent event) {
        event.register(ultimate_apple_modForge.MIXER_MENU_TYPE.get(), MixerScreen::new);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        // "Config" button in the mod list
        ModLoadingContext.get().getActiveContainer().registerExtensionPoint(IConfigScreenFactory.class,
            (container, parent) -> new ModConfigScreen(parent));
        event.enqueueWork(() -> {
            // Mixer uses custom transparent glass textures → needs cutout render type
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.MIXER.get(), ChunkSectionLayer.CUTOUT_MIPPED);
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.PUDDLE.get(), ChunkSectionLayer.CUTOUT);
        });
    }
}
