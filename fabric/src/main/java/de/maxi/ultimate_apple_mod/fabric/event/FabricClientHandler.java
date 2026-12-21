package de.maxi.ultimate_apple_mod.fabric.event;

import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.client.AppleTooltips;
import de.maxi.ultimate_apple_mod.config.ModConfigScreen;
import de.maxi.ultimate_apple_mod.fabric.FabricModClient;
import de.maxi.ultimate_apple_mod.network.FireDragonBreathPayload;
import de.maxi.ultimate_apple_mod.ultimate_apple_mod;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;


public class FabricClientHandler {

    private static boolean wasRottenActive    = false;
    /** Tracks the previous tick's key-down state for left-click edge detection. */
    private static boolean prevFireBreathDown = false;

    public static void register() {

        // ── Tooltip event ─────────────────────────────────────────────────────
        ItemTooltipCallback.EVENT.register((stack, flags, lines) -> AppleTooltips.add(stack, lines));

        // ── Client tick: keybind polling + CurseOfRotten pose fix ────────────
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (FabricModClient.OPEN_SETTINGS_KEY.consumeClick()) client.setScreen(new ModConfigScreen(null));
            if (client.player == null) return;
            Player player = client.player;

            // Dragon breath keybind — GLFW direct polling, bypassing KeyMapping.MAP.
            // Both consumeClick() and isDown() rely on KeyMapping.set()/click(), which
            // route through MAP.get(key) and update only the ONE keybind that wins the
            // MAP slot for that physical key.  Left-click is also claimed by vanilla
            // key.attack, so one of the two bindings is always starved.
            // GLFW.glfwGetMouseButton / InputConstants.isKeyDown read the raw hardware
            // state and are immune to this conflict.
            // For mouse-button bindings: read GLFW state directly to bypass
            // KeyMapping.MAP (both consumeClick and isDown only update the single
            // MAP-winner for a given physical button; left-click conflicts with vanilla
            // key.attack). matchesMouse(btn) checks the CURRENT user binding, so
            // rebinding to a different mouse button is also handled correctly.
            // Keyboard bindings have no MAP conflict → isDown() works fine there.
            long window = Minecraft.getInstance().getWindow().getWindow();
            boolean isFireDown = false;
            boolean isBoundToMouse = false;
            for (int btn = 0; btn <= 7; btn++) {
                if (FabricModClient.FIRE_DRAGON_BREATH_KEY.matchesMouse(btn)) {
                    isFireDown = GLFW.glfwGetMouseButton(window, btn) == GLFW.GLFW_PRESS;
                    isBoundToMouse = true;
                    break;
                }
            }
            if (!isBoundToMouse) {
                isFireDown = FabricModClient.FIRE_DRAGON_BREATH_KEY.isDown();
            }
            // The raw mouse state also reports clicks inside inventories and menus
            if (isFireDown && !prevFireBreathDown && client.screen == null) {
                // Rising edge: key was just pressed this tick
                boolean aimingAtEntity = client.hitResult instanceof net.minecraft.world.phys.EntityHitResult;
                net.minecraft.world.item.ItemStack mainHand = player.getMainHandItem();
                boolean holdingMelee = mainHand.getItem() instanceof net.minecraft.world.item.SwordItem
                    || mainHand.getItem() instanceof net.minecraft.world.item.AxeItem;
                if (!(aimingAtEntity && holdingMelee)) {
                    // Fabric 1.20.1 channel-based packet send (no CustomPacketPayload)
                    ClientPlayNetworking.send(FireDragonBreathPayload.CHANNEL, PacketByteBufs.empty());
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
