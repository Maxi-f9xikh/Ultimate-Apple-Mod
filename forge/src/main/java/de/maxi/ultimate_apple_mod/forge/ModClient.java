package de.maxi.ultimate_apple_mod.forge;

import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.block.MixerBlockEntityBase;
import de.maxi.ultimate_apple_mod.block.MixerScreen;
import de.maxi.ultimate_apple_mod.block.PuddleBlockEntity;
import de.maxi.ultimate_apple_mod.client.BlackHoleRenderer;
import de.maxi.ultimate_apple_mod.client.AmberRenderer;
import de.maxi.ultimate_apple_mod.client.MixerRenderer;
import de.maxi.ultimate_apple_mod.config.ModConfigScreen;
import de.maxi.ultimate_apple_mod.item.AppleBombEntity;
import de.maxi.ultimate_apple_mod.item.NuclearAppleEntity;
import de.maxi.ultimate_apple_mod.item.ShakeBombEntity;
import de.maxi.ultimate_apple_mod.item.ShakeColors;
import de.maxi.ultimate_apple_mod.item.TntAppleEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.client.event.ColorHandlerEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import de.maxi.ultimate_apple_mod.forge.block.ModBlocks;
import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

import static de.maxi.ultimate_apple_mod.ultimate_apple_mod.MOD_ID;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.entity.BlockEntityType;

@Mod.EventBusSubscriber(modid = MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ModClient {

    /**
     * Default: Left Mouse Button. Fires a dragon fireball if charges > 0.
     * Suppressed client-side when aiming at an entity with a melee weapon (normal attack takes priority).
     * Rebindable in Options → Controls → "Ultimate Apples (UAM)".
     */
    public static final KeyMapping FIRE_DRAGON_BREATH_KEY = new KeyMapping(
        "key.ultimate_apple_mod.fire_dragon_breath",
        InputConstants.Type.MOUSE,
        GLFW.GLFW_MOUSE_BUTTON_LEFT,   // = 0  (left click)
        "key.categories.ultimate_apple_mod"
    ) {
        /**
         * Forge tells only one binding about a click. KeyInputHandler reads the mouse itself,
         * so the click is left to "attack". Otherwise a player could not attack.
         */
        @Override
        public boolean isActiveAndMatches(InputConstants.Key pressed) {
            return false;
        }
    };

    /** Opens the settings screen. Not bound by default, so it never clashes with another key. */
    public static final KeyMapping OPEN_SETTINGS_KEY = new KeyMapping(
        "key.ultimate_apple_mod.open_settings",
        GLFW.GLFW_KEY_UNKNOWN,
        "key.categories.ultimate_apple_mod"
    );

    /** Colours of the two layers in a shake. */
    @SubscribeEvent
    public static void onRegisterItemColors(ColorHandlerEvent.Item event) {
        event.getItemColors().register(ShakeColors::itemTint, ultimate_apple_modForge.SHAKE_ITEM.get());
    }

    /** Colours of the liquid in the Mixer's jar. */
    @SubscribeEvent
    public static void onRegisterBlockColors(ColorHandlerEvent.Block event) {
        event.getBlockColors().register((state, level, pos, tintIndex) -> MixerBlockEntityBase.liquidTint(level, pos, tintIndex),
            ModBlocks.MIXER.get());
        event.getBlockColors().register((state, level, pos, tintIndex) -> PuddleBlockEntity.tint(level, pos, tintIndex),
            ModBlocks.PUDDLE.get());
    }

    @SubscribeEvent
    public static void onStitchTextures(TextureStitchEvent.Pre event) {
        if (!event.getMap().location().equals(InventoryMenu.BLOCK_ATLAS)) return;
        event.addSprite(MixerRenderer.FOAM);
        event.addSprite(MixerRenderer.RAINBOW);
        event.addSprite(MixerRenderer.RAINBOW_UPPER);
        event.addSprite(AmberRenderer.STONE);
    }

    private static void registerRenderers() {
        RenderingRegistry.registerEntityRenderingHandler(ultimate_apple_modForge.APPLE_BOMB_ENTITY.get(),
            manager -> new ThrownItemRenderer<>(manager, Minecraft.getInstance().getItemRenderer()));
        RenderingRegistry.registerEntityRenderingHandler(ultimate_apple_modForge.SHAKE_BOMB_ENTITY.get(),
            manager -> new ThrownItemRenderer<>(manager, Minecraft.getInstance().getItemRenderer()));
        RenderingRegistry.registerEntityRenderingHandler(ultimate_apple_modForge.TNT_APPLE_ENTITY.get(),
            manager -> new ThrownItemRenderer<>(manager, Minecraft.getInstance().getItemRenderer()));
        RenderingRegistry.registerEntityRenderingHandler(ultimate_apple_modForge.NUCLEAR_APPLE_ENTITY.get(),
            manager -> new ThrownItemRenderer<>(manager, Minecraft.getInstance().getItemRenderer()));
        RenderingRegistry.registerEntityRenderingHandler(ultimate_apple_modForge.BLACK_HOLE_ENTITY.get(), BlackHoleRenderer::new);
        RenderingRegistry.registerEntityRenderingHandler(ultimate_apple_modForge.AMBER_ENTITY.get(), AmberRenderer::new);
        ClientRegistry.bindTileEntityRenderer((BlockEntityType<MixerBlockEntityBase>) ModRegistries.MIXER_BLOCK_ENTITY.get(),
            MixerRenderer::new);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        // "Config" button in the mod list
        ModLoadingContext.get().registerExtensionPoint(ExtensionPoint.CONFIGGUIFACTORY,
            () -> (mc, parent) -> new ModConfigScreen(parent));
        registerRenderers();
        event.enqueueWork(() -> {
            ClientRegistry.registerKeyBinding(FIRE_DRAGON_BREATH_KEY);
            ClientRegistry.registerKeyBinding(OPEN_SETTINGS_KEY);
            MenuScreens.register(ultimate_apple_modForge.MIXER_MENU_TYPE.get(), MixerScreen::new);
            // Mixer uses custom transparent glass textures → needs cutout render type
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.MIXER.get(), RenderType.cutoutMipped());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.PUDDLE.get(), RenderType.cutout());
            // Shakes with a rainbow use another model
            ItemProperties.register(ultimate_apple_modForge.SHAKE_ITEM.get(), new ResourceLocation("ultimate_apple_mod", "rainbow"),
                (stack, level, entity) -> ShakeColors.rainbowLayers(stack));
        });
    }
}
