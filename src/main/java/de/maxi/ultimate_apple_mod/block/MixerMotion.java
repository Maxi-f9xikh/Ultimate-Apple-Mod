package de.maxi.ultimate_apple_mod.block;

/**
 * How far the running Mixer is and how fast it turns: it speeds up at the start
 * and slows down at the end, however long the shake takes.
 */
public final class MixerMotion {
    private static final float TICKS_PER_TURN = 16;

    /** Ticks since the start. */
    public final float time;
    /** Ticks the whole shake takes, 0 while the Mixer stands still. */
    public final float total;

    public MixerMotion(float time, float total) {
        this.time = time;
        this.total = total;
    }

    private float speedUp()  { return Math.min(10, total * 0.2f); }
    private float slowDown() { return Math.min(24, total * 0.25f); }

    /** 0 at the start, 1 when the shake is ready. */
    public float part() {
        return total > 0 ? time / total : 0;
    }

    /** 0 = standing still, 1 = full speed. */
    public float speed() {
        if (total <= 0) return 0;
        return Math.max(0, Math.min(1, Math.min(time / speedUp(), (total - time) / slowDown())));
    }

    /** Turns since the start, the sum of {@link #speed()} over time. */
    public float turns() {
        if (total <= 0) return 0;
        float left = total - time;
        float ticks = time < speedUp() ? time * time / (2 * speedUp())
            : left > slowDown() ? time - speedUp() / 2
            : total - (speedUp() + slowDown()) / 2 - left * left / (2 * slowDown());
        return ticks / TICKS_PER_TURN;
    }
}
