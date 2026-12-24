package de.maxi.ultimate_apple_mod.client;

import de.maxi.ultimate_apple_mod.item.AmberEntity;
import de.maxi.ultimate_apple_mod.item.BlackHoleEntity;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.block.BananaPeelBlock;
import de.maxi.ultimate_apple_mod.block.MixerBlock;
import de.maxi.ultimate_apple_mod.block.MixerTileEntity;
import de.maxi.ultimate_apple_mod.block.PuddleTileEntity;
import de.maxi.ultimate_apple_mod.config.ModOption;
import de.maxi.ultimate_apple_mod.item.AppleBombEntity;
import de.maxi.ultimate_apple_mod.item.NuclearAppleEntity;
import de.maxi.ultimate_apple_mod.item.ShakeBombEntity;
import de.maxi.ultimate_apple_mod.item.ShakeColors;
import de.maxi.ultimate_apple_mod.item.TntAppleEntity;
import de.maxi.ultimate_apple_mod.network.NetworkHandler;
import de.maxi.ultimate_apple_mod.ultimate_apple_mod;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderSnowball;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.block.statemap.StateMap;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemAxe;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.ChatType;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.client.registry.IRenderFactory;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Everything that only exists on the client: models, colours, renderers, keys. */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = ultimate_apple_mod.MOD_ID, value = Side.CLIENT)
public class ClientEvents {
    public static final KeyBinding FIRE_DRAGON_BREATH_KEY = new KeyBinding("key.ultimate_apple_mod.fire_dragon_breath", -100, "key.categories.ultimate_apple_mod");
    public static final KeyBinding OPEN_SETTINGS_KEY = new KeyBinding("key.ultimate_apple_mod.open_settings", 0, "key.categories.ultimate_apple_mod");

    private boolean prevFireDown;

    public static void preInit() {
        RenderingRegistry.registerEntityRenderingHandler(AppleBombEntity.class, new Factory(0));
        RenderingRegistry.registerEntityRenderingHandler(TntAppleEntity.class, new Factory(1));
        RenderingRegistry.registerEntityRenderingHandler(NuclearAppleEntity.class, new Factory(2));
        RenderingRegistry.registerEntityRenderingHandler(ShakeBombEntity.class, new Factory(3));
        RenderingRegistry.registerEntityRenderingHandler(BlackHoleEntity.class, BlackHoleRenderer::new);
        RenderingRegistry.registerEntityRenderingHandler(AmberEntity.class, AmberRenderer::new);
        ClientRegistry.bindTileEntitySpecialRenderer(MixerTileEntity.class, new MixerRenderer());
    }

    public static void init() {
        ClientRegistry.registerKeyBinding(FIRE_DRAGON_BREATH_KEY);
        ClientRegistry.registerKeyBinding(OPEN_SETTINGS_KEY);
        Minecraft.getMinecraft().getItemColors().registerItemColorHandler(new net.minecraft.client.renderer.color.IItemColor() {
            @Override
            public int colorMultiplier(ItemStack stack, int tintIndex) {
                return ShakeColors.itemTint(stack, tintIndex);
            }
        }, ModRegistries.SHAKE_ITEM.get());
        Minecraft.getMinecraft().getBlockColors().registerBlockColorHandler(new net.minecraft.client.renderer.color.IBlockColor() {
            @Override
            public int colorMultiplier(net.minecraft.block.state.IBlockState state, net.minecraft.world.IBlockAccess world,
                                       net.minecraft.util.math.BlockPos pos, int tintIndex) {
                return liquidTint(world, pos, tintIndex);
            }
        }, ModRegistries.MIXER.get());
        Minecraft.getMinecraft().getBlockColors().registerBlockColorHandler(
            (state, world, pos, tintIndex) -> PuddleTileEntity.tint(world, pos, tintIndex), ModRegistries.PUDDLE.get());
        ModRegistries.SHAKE_ITEM.get().addPropertyOverride(new ResourceLocation(ultimate_apple_mod.MOD_ID, "rainbow"),
            (stack, world, entity) -> ShakeColors.rainbowLayers(stack));
    }

    /** Tint index 1 is the upper layer, 2 the lower one. */
    static int liquidTint(net.minecraft.world.IBlockAccess world, net.minecraft.util.math.BlockPos pos, int tintIndex) {
        if (tintIndex != 1 && tintIndex != 2) return -1;
        net.minecraft.tileentity.TileEntity te = world != null && pos != null ? world.getTileEntity(pos) : null;
        MixerTileEntity mixer = te instanceof MixerTileEntity ? (MixerTileEntity) te : null;
        int color = tintIndex == 1 ? (mixer != null ? mixer.getLiquidTop() : ShakeColors.DEFAULT_TOP)
            : (mixer != null ? mixer.getLiquidBottom() : ShakeColors.DEFAULT_BOTTOM);
        return 0xFF000000 | color;
    }

    private static class Factory implements IRenderFactory<Entity> {
        private final int kind;
        Factory(int kind) { this.kind = kind; }

        @Override
        public Render<? super Entity> createRenderFor(RenderManager manager) {
            Item item;
            switch (kind) {
                case 0:  item = ModRegistries.APPLE_BOMB.get(); break;
                case 1:  item = ModRegistries.TNT_APPLE.get(); break;
                case 2:  item = ModRegistries.NUCLEAR_APPLE.get(); break;
                default: item = ModRegistries.SHAKE_ITEM.get();
            }
            final Item shown = item;
            return new RenderSnowball<Entity>(manager, shown, Minecraft.getMinecraft().getRenderItem()) {
                @Override
                public ItemStack getStackToRender(Entity entity) {
                    return entity instanceof ShakeBombEntity ? ((ShakeBombEntity) entity).getItem() : new ItemStack(shown);
                }
            };
        }
    }

    @SubscribeEvent
    public static void onModels(ModelRegistryEvent event) {
        ModelLoader.setCustomStateMapper(ModRegistries.BANANA_PEEL.get(), new StateMap.Builder().ignore(BananaPeelBlock.FRESH).build());
        for (Item item : ForgeRegistries.ITEMS) {
            if (item.getRegistryName() != null && item.getRegistryName().getNamespace().equals(ultimate_apple_mod.MOD_ID)) {
                ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
            }
        }
    }

    @SubscribeEvent
    public static void onStitch(TextureStitchEvent.Pre event) {
        event.getMap().registerSprite(new ResourceLocation(AmberRenderer.STONE));
        event.getMap().registerSprite(new ResourceLocation(MixerRenderer.FOAM));
        event.getMap().registerSprite(new ResourceLocation(MixerRenderer.RAINBOW));
        event.getMap().registerSprite(new ResourceLocation(MixerRenderer.RAINBOW_UPPER));
    }

    @SubscribeEvent
    public static void onRenderWorldLast(RenderWorldLastEvent event) {
        AmberRenderer.drawBeams(event.getPartialTicks());
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        AppleTooltips.add(event.getItemStack(), event.getToolTip());
    }

    // ---- Setting "Short messages": hides what an apple just did. Hints why something does not work stay. ----

    private static final String MESSAGE_PREFIX = "message.ultimate_apple_mod.";
    private static final Set<String> SHORT_MESSAGES = new HashSet<>(Arrays.asList(
        "lifesteal_heal", "dragon_breath_remaining", "dragon_charges_added", "wither_curse_applied",
        "totem_apple_triggered", "rewind", "echo_set", "echo_return",
        "copper_apple.stage1", "copper_apple.stage2", "copper_apple.stage3", "new_shake"));

    @SubscribeEvent
    public static void onMessage(ClientChatReceivedEvent event) {
        if (ModOption.EFFECT_MESSAGES.isOn() || event.getType() != ChatType.GAME_INFO) return;
        if (!(event.getMessage() instanceof TextComponentTranslation)) return;
        String key = ((TextComponentTranslation) event.getMessage()).getKey();
        if (key.startsWith(MESSAGE_PREFIX) && SHORT_MESSAGES.contains(key.substring(MESSAGE_PREFIX.length()))) event.setCanceled(true);
    }

    // ---- Curse of Rotten: the player is drawn small ------------------------------

    @SubscribeEvent
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        if (event.getEntityPlayer().isPotionActive(ModRegistries.CURSE_OF_ROTTEN.get())) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(event.getX(), event.getY(), event.getZ());
            GlStateManager.scale(0.35f, 0.35f, 0.35f);
            GlStateManager.translate(-event.getX(), -event.getY(), -event.getZ());
        }
    }

    @SubscribeEvent
    public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        if (event.getEntityPlayer().isPotionActive(ModRegistries.CURSE_OF_ROTTEN.get())) GlStateManager.popMatrix();
    }

    // ---- Keys -----------------------------------------------------------------------

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP player = mc.player;
        if (player == null || mc.world == null) return;
        if (OPEN_SETTINGS_KEY.isPressed()) mc.displayGuiScreen(new ModConfigScreen(null));
        boolean fireDown = FIRE_DRAGON_BREATH_KEY.isKeyDown();
        if (fireDown && !prevFireDown && mc.currentScreen == null) {
            boolean aimingAtEntity = mc.objectMouseOver != null && mc.objectMouseOver.typeOfHit == RayTraceResult.Type.ENTITY;
            ItemStack main = player.getHeldItemMainhand();
            boolean melee = main.getItem() instanceof ItemSword || main.getItem() instanceof ItemAxe;
            if (!(aimingAtEntity && melee)) NetworkHandler.CHANNEL.sendToServer(new NetworkHandler.FireDragonBreathPacket());
        }
        prevFireDown = fireDown;
    }
}
