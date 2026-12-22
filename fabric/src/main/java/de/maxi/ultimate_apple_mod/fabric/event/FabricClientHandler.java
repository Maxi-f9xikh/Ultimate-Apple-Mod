package de.maxi.ultimate_apple_mod.fabric.event;

import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.client.AppleTooltips;
import de.maxi.ultimate_apple_mod.config.ModConfigScreen;
import de.maxi.ultimate_apple_mod.fabric.FabricModClient;
import de.maxi.ultimate_apple_mod.fabric.network.FabricFireDragonBreathPayload;
import de.maxi.ultimate_apple_mod.ultimate_apple_mod;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;


public class FabricClientHandler {

    private static boolean wasRottenActive    = false;
    /** Tracks the previous tick's key-down state for left-click edge detection. */
    private static boolean prevFireBreathDown = false;

    public static void register() {

        // ── Tooltip event ─────────────────────────────────────────────────────
        ItemTooltipCallback.EVENT.register((stack, context, flags, lines) -> AppleTooltips.add(stack, lines));

        // ── Client tick: keybind polling + CurseOfRotten pose fix ────────────
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (FabricModClient.OPEN_SETTINGS_KEY.consumeClick()) client.setScreenAndShow(new ModConfigScreen(null));
            if (client.player == null) return;
            Player player = client.player;

            // Dragon breath keybind — GLFW direct polling for mouse buttons.
                boolean isFireDown = false;
            boolean isBoundToMouse = false;
            for (int btn = 1; btn <= 8; btn++) {
                if (FabricModClient.FIRE_DRAGON_BREATH_KEY.matchesMouse(new MouseButtonEvent(0, 0, new MouseButtonInfo(btn, 0)))) {
                    isFireDown = de.maxi.ultimate_apple_mod.client.MouseState.isDown(btn);
                    isBoundToMouse = true;
                    break;
                }
            }
            if (!isBoundToMouse) {
                isFireDown = FabricModClient.FIRE_DRAGON_BREATH_KEY.isDown();
            }
            // The raw mouse state also reports clicks inside inventories and menus
            if (isFireDown && !prevFireBreathDown && client.gui.screen() == null) {
                boolean aimingAtEntity = client.hitResult instanceof net.minecraft.world.phys.EntityHitResult;
                var mainHand = player.getMainHandItem();
                boolean holdingMelee = mainHand.is(net.minecraft.tags.ItemTags.SWORDS)
                    || mainHand.is(net.minecraft.tags.ItemTags.AXES);
                if (!(aimingAtEntity && holdingMelee)) {
                    ClientPlayNetworking.send(new FabricFireDragonBreathPayload());
                }
            }
            prevFireBreathDown = isFireDown;

            // CurseOfRotten client-side dimension refresh + pose fix
            boolean isRottenActive = false;
            try { isRottenActive = player.hasEffect(ModRegistries.CURSE_OF_ROTTEN.get()); }
            catch (NullPointerException ignored) {}
            if (isRottenActive != wasRottenActive) {
                player.refreshDimensions();
                wasRottenActive = isRottenActive;
            }
            if (isRottenActive && player.getPose() == Pose.SWIMMING && !player.isInWater()) {
                player.setPose(Pose.STANDING);
            }
        });
    }
}
