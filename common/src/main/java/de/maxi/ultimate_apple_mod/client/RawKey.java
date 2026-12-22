package de.maxi.ultimate_apple_mod.client;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import org.lwjgl.sdl.SDLMouse;

import java.nio.FloatBuffer;

/**
 * Raw state of the dragon-breath key. 26.3 uses SDL instead of GLFW: mouse buttons are numbered
 * from 1 (left = 1) and the raw state is a bit mask (bit button-1).
 */
public final class RawKey {
    private RawKey() {}

    /**
     * For mouse-button bindings the raw mouse state is read directly (KeyMapping.isDown only follows
     * the single winner of a shared button, and left click is shared with vanilla attack);
     * keyboard bindings use isDown().
     */
    public static boolean isDown(KeyMapping key) {
        for (int btn = 1; btn <= 8; btn++) {
            if (key.matchesMouse(new MouseButtonEvent(0, 0, new MouseButtonInfo(btn, 0)))) {
                int mask = SDLMouse.SDL_GetMouseState((FloatBuffer) null, (FloatBuffer) null);
                return (mask & (1 << (btn - 1))) != 0;
            }
        }
        return key.isDown();
    }
}
