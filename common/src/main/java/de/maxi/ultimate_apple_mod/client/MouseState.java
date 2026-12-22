package de.maxi.ultimate_apple_mod.client;

import org.lwjgl.sdl.SDLMouse;

/** Raw mouse button state (since 26.4 input goes through SDL, not GLFW). */
public final class MouseState {
    private MouseState() {}

    /** True while the given mouse button (1 = left, 2 = middle, 3 = right ...) is held down. */
    public static boolean isDown(int button) {
        return (SDLMouse.SDL_GetMouseState(null, null) & (1 << (button - 1))) != 0;
    }
}
